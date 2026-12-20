package com.openlauncher.app.service

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Binder
import android.os.IBinder
import android.os.IInterface
import android.os.Parcel
import android.os.RemoteException
import android.util.Log
import com.hcn.autocan.hiworld.gm.air.AIR
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Talks to the stock AutoCan climate service (`com.hcn.autocan`) on Hiworld / HCN
 * MediaTek head units. AutoCan exposes an EXPORTED, permission-free service
 * `com.hcn.autocan.service.CanService` whose binder implements the OEM AIDL
 * interface `com.hcn.autocan.aidl.IAirCtrlServices`:
 *
 *   void airCtrl(int ctrl_id, int action)          // action: 0 = press, 1 = release
 *   void registerCallBack(IAirCallBack cb)         // pushes AIR state objects
 *   void unRegisterCallBack(IAirCallBack cb)
 *
 * and IAirCallBack:  void CallBackEvent(in AIR air)
 *
 * The OEM binder is hand-written (not AIDL-versioned), so we reproduce the exact
 * interface descriptors and transaction codes here and transact manually. This
 * needs no root and no system signature — CanService has no android:permission.
 *
 * AutoCan ALSO accepts a plain broadcast `action.hcn.air.control`
 * (extras key.air.control.value = ctrl_id, key.air.control.event = 0/1), which we
 * use as a fallback when the service isn't bound yet.
 */
object ClimateController {

    private const val TAG = "ClimateController"

    // ── AutoCan component / wire constants ──────────────────────────────────
    const val AUTOCAN_PKG = "com.hcn.autocan"
    private const val CAN_SERVICE_CLASS = "com.hcn.autocan.service.CanService"

    private const val DESC_CTRL = "com.hcn.autocan.aidl.IAirCtrlServices"
    private const val DESC_CB   = "com.hcn.autocan.aidl.IAirCallBack"

    // IAirCtrlServices transaction codes (declaration order in the OEM stub)
    private const val TX_AIR_CTRL     = IBinder.FIRST_CALL_TRANSACTION + 0   // airCtrl(int,int)
    private const val TX_REGISTER_CB  = IBinder.FIRST_CALL_TRANSACTION + 1   // registerCallBack
    private const val TX_UNREGISTER_CB = IBinder.FIRST_CALL_TRANSACTION + 2  // unRegisterCallBack
    // IAirCallBack transaction code
    private const val TX_CALLBACK_EVENT = IBinder.FIRST_CALL_TRANSACTION + 0 // CallBackEvent(AIR)

    // Broadcast fallback (CanService registers this receiver at boot)
    private const val ACTION_AIR_CONTROL = "action.hcn.air.control"
    private const val EXTRA_EVENT = "key.air.control.event"
    private const val EXTRA_VALUE = "key.air.control.value"

    // ── Command ids (decoded from CanService.dealAirCtrl switch) ────────────
    const val CMD_POWER        = 1   // air system on/off
    const val CMD_FAN_UP       = 2
    const val CMD_FAN_DOWN     = 3
    const val CMD_LEFT_TEMP_UP  = 4
    const val CMD_LEFT_TEMP_DOWN = 5
    const val CMD_RIGHT_TEMP_UP  = 6
    const val CMD_RIGHT_TEMP_DOWN = 7
    const val CMD_RECIRC       = 8   // air_set_cycle_btn (inner/outer)
    const val CMD_FRONT_DEFROST = 9  // air_set_fornt_heat (windshield)
    const val CMD_REAR_DEFROST  = 10 // air_set_back_heat
    const val CMD_LEFT_SEAT_HEAT  = 11
    const val CMD_RIGHT_SEAT_HEAT = 12
    const val CMD_AUTO         = 13
    const val CMD_DUAL         = 14
    const val CMD_WIND_MODE    = 15  // air distribution (face/feet/windshield)
    const val CMD_AC           = 16  // A/C compressor

    // ── Observable state ────────────────────────────────────────────────────
    private val _state = MutableStateFlow(ClimateState())
    val state: StateFlow<ClimateState> = _state.asStateFlow()

    private var appCtx: Context? = null
    private var remote: IBinder? = null
    private var bound = false
    private var refCount = 0

    private val callback = AirCallback { air ->
        if (air != null) {
            runCatching { _state.update { it.mergeFrom(air) } }
                .onFailure { Log.w(TAG, "map AIR failed: ${it.message}") }
        }
    }

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            remote = service
            _state.update { it.copy(connected = true) }
            registerCallback()
            Log.i(TAG, "CanService connected: $service")
        }
        override fun onServiceDisconnected(name: ComponentName?) {
            remote = null
            _state.update { it.copy(connected = false) }
            Log.i(TAG, "CanService disconnected")
        }
    }

    /** Called when a climate UI appears. Ref-counted; binds once. */
    @Synchronized
    fun acquire(context: Context) {
        appCtx = context.applicationContext
        refCount++
        if (!bound) bind()
    }

    /** Called when a climate UI goes away. Unbinds when the last one leaves. */
    @Synchronized
    fun release() {
        refCount--
        if (refCount <= 0) {
            refCount = 0
            unbind()
        }
    }

    private fun bind() {
        val ctx = appCtx ?: return
        try {
            val intent = Intent().apply {
                component = ComponentName(AUTOCAN_PKG, CAN_SERVICE_CLASS)
            }
            bound = ctx.bindService(intent, connection, Context.BIND_AUTO_CREATE)
            if (!bound) {
                Log.w(TAG, "bindService returned false — AutoCan not present? Falling back to broadcasts.")
                _state.update { it.copy(connected = false, autoCanPresent = false) }
            } else {
                _state.update { it.copy(autoCanPresent = true) }
            }
        } catch (e: Exception) {
            Log.w(TAG, "bind failed: ${e.message}")
            _state.update { it.copy(connected = false, autoCanPresent = false) }
        }
    }

    private fun unbind() {
        val ctx = appCtx
        if (bound && ctx != null) {
            runCatching { unregisterCallback() }
            runCatching { ctx.unbindService(connection) }
        }
        bound = false
        remote = null
        _state.update { it.copy(connected = false) }
    }

    // ── Public control API ──────────────────────────────────────────────────

    /** Fire an AC command as a press+release, like tapping the stock button once. */
    fun press(cmdId: Int) {
        if (!airCtrl(cmdId, 0) || !airCtrl(cmdId, 1)) {
            // Binder path unavailable — use the broadcast receiver instead.
            broadcast(cmdId, 0)
            broadcast(cmdId, 1)
        }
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
            Log.w(TAG, "airCtrl transact failed: ${e.message}")
            false
        } finally {
            reply.recycle()
            data.recycle()
        }
    }

    private fun registerCallback() {
        val b = remote ?: return
        val data = Parcel.obtain()
        val reply = Parcel.obtain()
        try {
            data.writeInterfaceToken(DESC_CTRL)
            data.writeStrongBinder(callback)
            b.transact(TX_REGISTER_CB, data, reply, 0)
            reply.readException()
        } catch (e: RemoteException) {
            Log.w(TAG, "registerCallback failed: ${e.message}")
        } finally {
            reply.recycle()
            data.recycle()
        }
    }

    private fun unregisterCallback() {
        val b = remote ?: return
        val data = Parcel.obtain()
        val reply = Parcel.obtain()
        try {
            data.writeInterfaceToken(DESC_CTRL)
            data.writeStrongBinder(callback)
            b.transact(TX_UNREGISTER_CB, data, reply, 0)
            reply.readException()
        } catch (e: RemoteException) {
            Log.w(TAG, "unregisterCallback failed: ${e.message}")
        } finally {
            reply.recycle()
            data.recycle()
        }
    }

    private fun broadcast(cmdId: Int, event: Int) {
        val ctx = appCtx ?: return
        runCatching {
            ctx.sendBroadcast(
                Intent(ACTION_AIR_CONTROL).apply {
                    setPackage(AUTOCAN_PKG)
                    putExtra(EXTRA_VALUE, cmdId)
                    putExtra(EXTRA_EVENT, event)
                }
            )
        }.onFailure { Log.w(TAG, "broadcast failed: ${it.message}") }
    }

    /** Our Binder that AutoCan calls back with AIR state. Mirrors the OEM IAirCallBack.Stub. */
    private class AirCallback(private val onEvent: (AIR?) -> Unit) : Binder(), IInterface {
        init { attachInterface(this, DESC_CB) }
        override fun asBinder(): IBinder = this
        override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
            return when (code) {
                TX_CALLBACK_EVENT -> {
                    data.enforceInterface(DESC_CB)
                    val air = if (data.readInt() != 0) AIR.CREATOR.createFromParcel(data) else null
                    onEvent(air)
                    reply?.writeNoException()
                    true
                }
                else -> super.onTransact(code, data, reply, flags)
            }
        }
    }
}
