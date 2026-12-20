package com.openlauncher.climate.core

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.net.Uri
import android.os.Binder
import android.os.Handler
import android.os.IBinder
import android.os.IInterface
import android.os.Looper
import android.os.Parcel
import android.os.RemoteException
import android.os.SystemClock
import android.util.Log
import com.hcn.autocan.hiworld.gm.air.AIR
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/**
 * The car's climate, as seen and controlled through the stock Hiworld/HCN AutoCan
 * app (`com.hcn.autocan`). Shared by the Open Launcher tile and the Climate app.
 *
 * Reading state: AutoCan's exported, permission-free `CanService` binder
 * (`IAirCtrlServices`) pushes the OEM `AIR` object on every climate frame the car
 * reports, including changes made with the car's own buttons. The connection is
 * kept for the whole life of the process so no change is missed, and the newest
 * state is shared between the two apps (see [ClimateStateProvider]).
 *
 * Controlling: when this process may drive the CAN box directly ([PsaCanBox],
 * system-signed Climate app on a Hiworld PSA unit) every function is available with
 * explicit values. Otherwise commands go through AutoCan's `airCtrl` interface,
 * which covers power, A/C, AUTO, DUAL, recirculation, defrost, fan and temperatures
 * but not vents, A/C MAX or AUTO intensity.
 *
 * Kotlin callers collect [state]; Java callers use [addListener] (main thread).
 */
object ClimateController {

    private const val TAG = "ClimateController"

    // ── AutoCan component / wire constants ──────────────────────────────────
    const val AUTOCAN_PKG = "com.hcn.autocan"
    private const val CAN_SERVICE_CLASS = "com.hcn.autocan.service.CanService"
    private const val CAN_ACTIVITY_CLASS = "com.hcn.autocan.activity.CanActivity"

    /** AutoCan's own climate page for the Hiworld Peugeot decoder (opened without its menu). */
    const val PSA_AIR_FRAGMENT = "com.hcn.autocan.hiworld.ford.Fragment_AirSetMondeo"

    /** The two apps built from this project (they share climate state). */
    const val CLIMATE_APP_PKG = "com.openlauncher.climate"
    const val LAUNCHER_PKG = "com.openlauncher.app"
    private const val STATE_AUTHORITY_SUFFIX = ".climatestate"

    private const val DESC_CTRL = "com.hcn.autocan.aidl.IAirCtrlServices"
    private const val DESC_CB = "com.hcn.autocan.aidl.IAirCallBack"
    private const val TX_AIR_CTRL = IBinder.FIRST_CALL_TRANSACTION + 0
    private const val TX_REGISTER_CB = IBinder.FIRST_CALL_TRANSACTION + 1
    private const val TX_UNREGISTER_CB = IBinder.FIRST_CALL_TRANSACTION + 2
    private const val TX_CALLBACK_EVENT = IBinder.FIRST_CALL_TRANSACTION + 0

    private const val ACTION_AIR_CONTROL = "action.hcn.air.control"
    private const val EXTRA_EVENT = "key.air.control.event"
    private const val EXTRA_VALUE = "key.air.control.value"

    // ── AutoCan airCtrl ids (CanService.dealAirCtrl). ✓ = handled by the PSA decoder
    const val CMD_POWER = 1             // ✓
    const val CMD_FAN_UP = 2            // ✓
    const val CMD_FAN_DOWN = 3          // ✓
    const val CMD_LEFT_TEMP_UP = 4      // ✓
    const val CMD_LEFT_TEMP_DOWN = 5    // ✓
    const val CMD_RIGHT_TEMP_UP = 6     // ✓
    const val CMD_RIGHT_TEMP_DOWN = 7   // ✓
    const val CMD_RECIRC = 8            // ✓
    const val CMD_FRONT_DEFROST = 9     // ✓
    const val CMD_REAR_DEFROST = 10     // ✓
    const val CMD_LEFT_SEAT_HEAT = 11   //   not on PSA
    const val CMD_RIGHT_SEAT_HEAT = 12  //   not on PSA
    const val CMD_AUTO = 13             // ✓
    const val CMD_DUAL = 14             // ✓
    const val CMD_WIND_MODE = 15        //   ignored by the PSA decoder
    const val CMD_AC = 16               // ✓

    /** Gap between repeated steps so the CAN box registers each one. */
    private const val STEP_GAP_MS = 220L
    /** After a power press through AutoCan with no reply for this long, assume OFF. */
    private const val POWER_OFF_INFERENCE_MS = 1600L

    // ── State ───────────────────────────────────────────────────────────────
    fun interface Listener {
        fun onClimateState(state: ClimateState)
    }

    private val _state = MutableStateFlow(ClimateState())
    val state: StateFlow<ClimateState> = _state.asStateFlow()

    @JvmStatic
    fun current(): ClimateState = _state.value

    private val listeners = CopyOnWriteArrayList<Listener>()
    private val main = Handler(Looper.getMainLooper())
    private val io = Executors.newSingleThreadScheduledExecutor { r ->
        Thread(r, "climate-io").apply { isDaemon = true }
    }

    private var appCtx: Context? = null
    @Volatile private var remote: IBinder? = null
    private var bound = false
    @Volatile private var lastPushAt = 0L
    @Volatile private var fanTarget = -1
    @Volatile private var fanTargetUntil = 0L
    @Volatile private var fullControl = false

    private val callback = AirCallback { air ->
        if (air == null) return@AirCallback
        lastPushAt = SystemClock.elapsedRealtime()
        runCatching { publish(_state.value.mergeFrom(air)) }
            .onFailure { Log.w(TAG, "map AIR failed: ${it.message}") }
    }

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            remote = service
            publish(_state.value.copy(connected = true, autoCanPresent = true))
            io.execute { registerCallback() }
            Log.i(TAG, "CanService connected")
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            // AutoCan's process went away; Android reconnects us when it restarts.
            remote = null
            publish(_state.value.copy(connected = false))
            Log.i(TAG, "CanService disconnected")
        }

        override fun onBindingDied(name: ComponentName?) {
            Log.i(TAG, "CanService binding died, rebinding")
            rebind()
        }
    }

    // ── Lifecycle ───────────────────────────────────────────────────────────

    /**
     * Starts listening to the car (idempotent). The connection then stays open for
     * the life of the process, so changes made with the car's own buttons are
     * always received, also while no climate screen is visible.
     */
    @JvmStatic
    @Synchronized
    fun acquire(context: Context) {
        if (appCtx != null) {
            if (!bound) bind()
            return
        }
        val ctx = context.applicationContext
        appCtx = ctx
        restore(ctx)
        bind()
        io.execute {
            fullControl = PsaCanBox.isAvailable(ctx)
            publish(_state.value.copy(fullControl = fullControl))
            adoptNewestFromPeers(ctx)
        }
    }

    /** Tests only: forget the process-wide connection and state. */
    @androidx.annotation.VisibleForTesting
    @JvmStatic
    @Synchronized
    fun resetForTest() {
        appCtx = null
        bound = false
        remote = null
        fullControl = false
        fanTarget = -1
        fanTargetUntil = 0L
        lastPushAt = 0L
        listeners.clear()
        _state.value = ClimateState()
    }

    /** Kept for API compatibility; the connection deliberately stays open. */
    @JvmStatic
    fun release() = Unit

    /** Prepares state for a process that hasn't acquired yet (e.g. a provider call). */
    @JvmStatic
    @Synchronized
    fun ensureRestored(context: Context) {
        if (appCtx == null) restore(context.applicationContext)
    }

    @JvmStatic
    fun addListener(listener: Listener) {
        listeners += listener
        val snapshot = _state.value
        main.post { listener.onClimateState(snapshot) }
    }

    @JvmStatic
    fun removeListener(listener: Listener) {
        listeners -= listener
    }

    private fun bind() {
        val ctx = appCtx ?: return
        bound = try {
            ctx.bindService(
                Intent().setComponent(ComponentName(AUTOCAN_PKG, CAN_SERVICE_CLASS)),
                connection,
                Context.BIND_AUTO_CREATE
            )
        } catch (e: Exception) {
            Log.w(TAG, "bind failed: ${e.message}")
            false
        }
        if (!bound) {
            Log.w(TAG, "AutoCan CanService not bindable — commands via broadcast only")
            publish(_state.value.copy(connected = false, autoCanPresent = isAutoCanInstalled(ctx)))
        }
    }

    @Synchronized
    private fun rebind() {
        val ctx = appCtx ?: return
        runCatching { ctx.unbindService(connection) }
        bound = false
        remote = null
        bind()
    }

    // ── Commands: explicit values (preferred) ───────────────────────────────

    /** True when every function (vents, A/C MAX, AUTO intensity…) can be set. */
    @JvmStatic
    fun hasFullControl(): Boolean = fullControl

    @JvmStatic
    fun setPower(on: Boolean) =
        setSwitch(PsaCanBox.F_POWER, CMD_POWER, _state.value.powerOn, on) { copy(powerOn = on) }

    @JvmStatic
    fun setAc(on: Boolean) =
        setSwitch(PsaCanBox.F_AC, CMD_AC, _state.value.acOn, on) { copy(acOn = on) }

    @JvmStatic
    fun setAuto(on: Boolean) =
        setSwitch(PsaCanBox.F_AUTO, CMD_AUTO, _state.value.auto, on) { copy(auto = on) }

    @JvmStatic
    fun setDual(on: Boolean) =
        setSwitch(PsaCanBox.F_DUAL, CMD_DUAL, _state.value.dual, on) { copy(dual = on) }

    @JvmStatic
    fun setFrontDefrost(on: Boolean) =
        setSwitch(PsaCanBox.F_FRONT_DEFROST, CMD_FRONT_DEFROST, _state.value.frontDefrost, on) {
            copy(frontDefrost = on)
        }

    @JvmStatic
    fun setRearDefrost(on: Boolean) =
        setSwitch(PsaCanBox.F_REAR_DEFROST, CMD_REAR_DEFROST, _state.value.rearDefrost, on) {
            copy(rearDefrost = on)
        }

    /** Full control only. */
    @JvmStatic
    fun setAcMax(on: Boolean) =
        setSwitch(PsaCanBox.F_AC_MAX, null, _state.value.acMax, on) { copy(acMax = on) }

    /** Recirculation on, or fresh air when off (AutoCan's own byte sequence). */
    @JvmStatic
    fun setRecirc(on: Boolean): Boolean {
        if (fullControl) {
            sendRaw(
                PsaCanBox.command(PsaCanBox.F_AUTO_RECIRC, 0),
                PsaCanBox.command(PsaCanBox.F_RECIRC, if (on) 1 else 0)
            )
            publishLocal {
                copy(cycleMode = if (on) ClimateState.CYCLE_RECIRC else ClimateState.CYCLE_FRESH)
            }
            return true
        }
        setToggle(CMD_RECIRC, _state.value.recirc, on)
        return true
    }

    /**
     * Opens or closes one vent ([ClimateState.VENT_WINDSHIELD], [ClimateState.VENT_FACE]
     * or [ClimateState.VENT_FEET]). Full control only.
     */
    @JvmStatic
    fun setVent(vent: Int, open: Boolean): Boolean {
        val function = when (vent) {
            ClimateState.VENT_WINDSHIELD -> PsaCanBox.F_VENT_WINDSHIELD
            ClimateState.VENT_FACE -> PsaCanBox.F_VENT_FACE
            ClimateState.VENT_FEET -> PsaCanBox.F_VENT_FEET
            else -> return false
        }
        if (!fullControl) return false
        sendRaw(PsaCanBox.command(function, if (open) 1 else 0))
        publishLocal { copy(windMode = if (open) windMode or vent else windMode and vent.inv()) }
        return true
    }

    /** AUTO comfort level 1 (soft) .. 3 (fast). Full control only. */
    @JvmStatic
    fun setAutoIntensity(level: Int): Boolean {
        if (!fullControl) return false
        val l = level.coerceIn(ClimateState.AUTO_SOFT, ClimateState.AUTO_FAST)
        sendRaw(PsaCanBox.command(PsaCanBox.F_AUTO_INTENSITY, l - 1))
        publishLocal { copy(autoIntensity = l) }
        return true
    }

    @JvmStatic
    fun stepFan(delta: Int) =
        step(PsaCanBox.F_FAN, CMD_FAN_UP, CMD_FAN_DOWN, delta)

    @JvmStatic
    fun stepLeftTemp(delta: Int) =
        step(PsaCanBox.F_LEFT_TEMP, CMD_LEFT_TEMP_UP, CMD_LEFT_TEMP_DOWN, delta)

    @JvmStatic
    fun stepRightTemp(delta: Int) =
        step(PsaCanBox.F_RIGHT_TEMP, CMD_RIGHT_TEMP_UP, CMD_RIGHT_TEMP_DOWN, delta)

    /** Sets the fan to [target] (0..fanMax) with the right number of steps. */
    @JvmStatic
    fun setFanLevel(target: Int) {
        val s = _state.value
        val now = SystemClock.elapsedRealtime()
        val from = if (fanTarget >= 0 && now < fanTargetUntil) fanTarget else s.fan
        val to = target.coerceIn(0, s.fanMax)
        val delta = to - from
        if (delta == 0) return
        fanTarget = to
        fanTargetUntil = now + abs(delta) * STEP_GAP_MS + 1200L
        stepFan(delta)
    }

    private fun setSwitch(
        function: Int,
        ipcCmd: Int?,
        current: Boolean,
        wanted: Boolean,
        optimistic: ClimateState.() -> ClimateState
    ): Boolean {
        if (fullControl) {
            sendRaw(PsaCanBox.command(function, if (wanted) 1 else 0))
            publishLocal(optimistic)
            return true
        }
        if (ipcCmd == null) return false
        setToggle(ipcCmd, current, wanted)
        return true
    }

    private fun step(function: Int, ipcUp: Int, ipcDown: Int, delta: Int) {
        if (delta == 0) return
        val up = delta > 0
        for (i in 0 until abs(delta)) {
            io.schedule({
                if (fullControl) {
                    PsaCanBox.send(
                        PsaCanBox.command(function, if (up) PsaCanBox.STEP_UP else PsaCanBox.STEP_DOWN)
                    )
                } else {
                    pressNow(if (up) ipcUp else ipcDown)
                }
            }, i * STEP_GAP_MS, TimeUnit.MILLISECONDS)
        }
    }

    private fun sendRaw(vararg frames: ByteArray) {
        io.execute {
            if (!PsaCanBox.send(*frames)) Log.w(TAG, "direct CAN-box command failed")
        }
    }

    /** Our own explicit command: show its result now; the car's report confirms it. */
    private fun publishLocal(change: ClimateState.() -> ClimateState) {
        publish(_state.value.change().copy(updatedAt = System.currentTimeMillis()))
    }

    // ── Commands: AutoCan airCtrl presses (compatibility / fallback) ────────

    /** One tap of a stock A/C button (press + release), off the UI thread. */
    @JvmStatic
    fun press(cmdId: Int) {
        if (cmdId == CMD_POWER) schedulePowerInference()
        io.execute { pressNow(cmdId) }
    }

    /** Sends |[delta]| taps of [upCmd] (delta > 0) or [downCmd] (delta < 0). */
    @JvmStatic
    fun stepBy(upCmd: Int, downCmd: Int, delta: Int) {
        if (delta == 0) return
        val cmd = if (delta > 0) upCmd else downCmd
        for (i in 0 until abs(delta)) {
            io.schedule({ pressNow(cmd) }, i * STEP_GAP_MS, TimeUnit.MILLISECONDS)
        }
    }

    /** Toggles a stock button only if its state isn't already [wanted]. */
    @JvmStatic
    fun setToggle(cmdId: Int, current: Boolean, wanted: Boolean) {
        if (!_state.value.live || current != wanted) press(cmdId)
    }

    private fun pressNow(cmdId: Int) {
        if (!airCtrl(cmdId, 0) || !airCtrl(cmdId, 1)) {
            broadcast(cmdId, 0)
            broadcast(cmdId, 1)
        }
    }

    /** PSA reports nothing when the system turns off: infer OFF from silence. */
    private fun schedulePowerInference() {
        if (!_state.value.powerOn) return
        val pressedAt = SystemClock.elapsedRealtime()
        main.postDelayed({
            if (lastPushAt < pressedAt) publishLocal { copy(powerOn = false) }
        }, POWER_OFF_INFERENCE_MS)
    }

    // ── Navigation helpers ──────────────────────────────────────────────────

    /** Opens the full-screen Climate app; falls back to the stock climate page. */
    @JvmStatic
    fun openClimateApp(context: Context): Boolean {
        val launch = context.packageManager.getLaunchIntentForPackage(CLIMATE_APP_PKG)
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return runCatching { context.startActivity(launch); true }.getOrDefault(false)
        }
        return openStockClimatePanel(context)
    }

    /** Opens AutoCan's own climate page directly, the way AutoCan does internally. */
    @JvmStatic
    @JvmOverloads
    fun openStockClimatePanel(context: Context, fragment: String = PSA_AIR_FRAGMENT): Boolean {
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setComponent(ComponentName(AUTOCAN_PKG, CAN_ACTIVITY_CLASS))
            .putExtra("ToFragment", fragment)
            .addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        return runCatching { context.startActivity(intent); true }
            .onFailure { Log.w(TAG, "stock climate page unavailable: ${it.message}") }
            .getOrDefault(false)
    }

    @JvmStatic
    fun isAutoCanInstalled(context: Context): Boolean = runCatching {
        context.packageManager.getPackageInfo(AUTOCAN_PKG, 0); true
    }.getOrDefault(false)

    // ── State publication, sharing & persistence ────────────────────────────

    private fun publish(newState: ClimateState) {
        val withControl = newState.copy(fullControl = fullControl)
        _state.value = withControl
        main.post { for (l in listeners) l.onClimateState(withControl) }
        if (withControl.live) persist(withControl)
    }

    /**
     * The launcher is always running and listening, so when the Climate app starts
     * (or the launcher restarts) take the other app's state if it is newer.
     */
    private fun adoptNewestFromPeers(ctx: Context) {
        val own = ctx.packageName + STATE_AUTHORITY_SUFFIX
        for (pkg in listOf(LAUNCHER_PKG, CLIMATE_APP_PKG)) {
            val authority = pkg + STATE_AUTHORITY_SUFFIX
            if (authority == own) continue
            val bundle = try {
                ctx.contentResolver.call(Uri.parse("content://$authority"), "get", null, null)
            } catch (e: Exception) {
                null
            } ?: continue
            val mine = _state.value
            if (bundle.getLong("updatedAt") > mine.updatedAt) {
                val peerLive = bundle.getBoolean("connected") && bundle.getBoolean("live")
                publish(mine.withCarValuesFrom(bundle, live = peerLive || mine.live))
                Log.i(TAG, "adopted newer climate state from $pkg")
            }
        }
    }

    private const val PREFS = "climate_core_last_state"

    private fun persist(s: ClimateState) {
        val ctx = appCtx ?: return
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong("updatedAt", s.updatedAt)
            .putBoolean("powerOn", s.powerOn)
            .putBoolean("acOn", s.acOn)
            .putBoolean("acMax", s.acMax)
            .putBoolean("auto", s.auto)
            .putInt("autoIntensity", s.autoIntensity)
            .putBoolean("dual", s.dual)
            .putInt("cycleMode", s.cycleMode)
            .putInt("fan", s.fan)
            .putInt("fanMax", s.fanMax)
            .putString("leftTempRaw", s.leftTempRaw)
            .putString("rightTempRaw", s.rightTempRaw)
            .putBoolean("frontDefrost", s.frontDefrost)
            .putBoolean("rearDefrost", s.rearDefrost)
            .putInt("windMode", s.windMode)
            .apply()
    }

    /** Shows the last known values (live = false) until the car reports again. */
    private fun restore(ctx: Context) {
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!p.contains("fan")) return
        publish(_state.value.copy(
            live = false,
            updatedAt = p.getLong("updatedAt", 0L),
            powerOn = p.getBoolean("powerOn", false),
            acOn = p.getBoolean("acOn", false),
            acMax = p.getBoolean("acMax", false),
            auto = p.getBoolean("auto", false),
            autoIntensity = p.getInt("autoIntensity", 0),
            dual = p.getBoolean("dual", false),
            cycleMode = p.getInt("cycleMode", 0),
            fan = p.getInt("fan", 0),
            fanMax = p.getInt("fanMax", ClimateState.DEFAULT_FAN_MAX),
            leftTempRaw = p.getString("leftTempRaw", "") ?: "",
            rightTempRaw = p.getString("rightTempRaw", "") ?: "",
            frontDefrost = p.getBoolean("frontDefrost", false),
            rearDefrost = p.getBoolean("rearDefrost", false),
            windMode = p.getInt("windMode", 0),
        ))
    }

    // ── Binder plumbing (manual transact, OEM-compatible) ───────────────────

    private fun airCtrl(ctrlId: Int, action: Int): Boolean {
        val b = remote ?: return false
        if (!b.isBinderAlive) return false
        val data = Parcel.obtain()
        val reply = Parcel.obtain()
        return try {
            data.writeInterfaceToken(DESC_CTRL)
            data.writeInt(ctrlId)
            data.writeInt(action)
            b.transact(TX_AIR_CTRL, data, reply, 0)
            reply.readException()
            true
        } catch (e: RemoteException) {
            Log.w(TAG, "airCtrl failed: ${e.message}")
            false
        } catch (e: RuntimeException) {
            Log.w(TAG, "airCtrl rejected: ${e.message}")
            false
        } finally {
            reply.recycle()
            data.recycle()
        }
    }

    private fun registerCallback() = transactCallback(TX_REGISTER_CB)

    private fun transactCallback(code: Int) {
        val b = remote ?: return
        val data = Parcel.obtain()
        val reply = Parcel.obtain()
        try {
            data.writeInterfaceToken(DESC_CTRL)
            data.writeStrongBinder(callback)
            b.transact(code, data, reply, 0)
            reply.readException()
        } catch (e: Exception) {
            Log.w(TAG, "callback transaction $code failed: ${e.message}")
        } finally {
            reply.recycle()
            data.recycle()
        }
    }

    private fun broadcast(cmdId: Int, event: Int) {
        val ctx = appCtx ?: return
        runCatching {
            ctx.sendBroadcast(
                Intent(ACTION_AIR_CONTROL)
                    .setPackage(AUTOCAN_PKG)
                    .putExtra(EXTRA_VALUE, cmdId)
                    .putExtra(EXTRA_EVENT, event)
            )
        }.onFailure { Log.w(TAG, "broadcast failed: ${it.message}") }
    }

    /** Our binder that AutoCan calls back with AIR state (mirrors the OEM stub). */
    private class AirCallback(private val onEvent: (AIR?) -> Unit) : Binder(), IInterface {
        init {
            attachInterface(this, DESC_CB)
        }

        override fun asBinder(): IBinder = this

        override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
            if (code != TX_CALLBACK_EVENT) return super.onTransact(code, data, reply, flags)
            data.enforceInterface(DESC_CB)
            val air = if (data.readInt() != 0) AIR.CREATOR.createFromParcel(data) else null
            onEvent(air)
            reply?.writeNoException()
            return true
        }
    }
}
