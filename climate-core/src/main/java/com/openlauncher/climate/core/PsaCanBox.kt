package com.openlauncher.climate.core

import android.content.Context
import android.os.Process
import android.provider.Settings
import android.system.Os
import android.system.OsConstants
import android.util.Log
import androidx.annotation.VisibleForTesting
import java.io.File
import java.io.IOException

/**
 * Sends climate commands to the Hiworld CAN box exactly the way the stock AutoCan
 * app does for the Peugeot/Citroën decoder (HW_PeugeotDecoder, CAN models
 * 1510..1536, e.g. PSA_W22 = 1532):
 *
 *   payload  = { 0x02, 0x3B, function, value }
 *   frame    = 5A A5 + payload + ((sum(payload) & 0xFF) - 1)   (PacketManager.packHead_5AA5)
 *   written  to the CAN-box UART AutoCan itself uses (/dev/ttyS2 on MT8163)
 *
 * Unlike AutoCan's remote `airCtrl` interface this reaches every climate function,
 * including vent direction, A/C MAX and AUTO intensity, and it sets explicit values
 * instead of toggling.
 *
 * Writing the UART needs the same identity as AutoCan: this only activates when the
 * app runs as the system user (it is signed with the ROM's platform key, which on
 * this unit is the public AOSP test key) AND the unit is configured for the Hiworld
 * PSA protocol. The port's settings (baud, raw mode) are left exactly as AutoCan
 * configured them; nothing is ever read from it.
 */
object PsaCanBox {

    private const val TAG = "PsaCanBox"

    // Peugeot decoder function ids (payload byte 2) — HW_PeugeotDecoder.callBackOnTouch
    const val F_POWER = 1
    const val F_AC = 2
    const val F_AC_MAX = 3
    const val F_AUTO = 4
    const val F_FRONT_DEFROST = 5
    const val F_REAR_DEFROST = 6
    const val F_AUTO_RECIRC = 7
    const val F_VENT_WINDSHIELD = 8
    const val F_VENT_FACE = 9
    const val F_VENT_FEET = 10
    const val F_FAN = 11              // value 1 = up, 2 = down
    const val F_LEFT_TEMP = 12        // value 1 = up, 2 = down
    const val F_RIGHT_TEMP = 13       // value 1 = up, 2 = down
    const val F_AUTO_INTENSITY = 14   // value 0..2 (soft, normal, fast)
    const val F_DUAL = 15
    const val F_RECIRC = 16
    const val STEP_UP = 1
    const val STEP_DOWN = 2

    private const val CMD_AIR = 0x3B
    private const val HIWORLD_COMPANY = 3
    private const val AUTOCAN_PROCESS = "com.hcn.autocan"

    /** Destination of the framed bytes (the UART, or a test double). */
    fun interface FrameSink {
        @Throws(IOException::class)
        fun write(frame: ByteArray)
    }

    @Volatile private var testSink: FrameSink? = null
    @Volatile private var testAvailable: Boolean? = null
    @Volatile private var availability: Boolean? = null
    @Volatile private var portPath: String? = null

    /** Tests only: route frames to [sink] and force availability. */
    @VisibleForTesting
    @JvmStatic
    fun setTestSink(sink: FrameSink?, available: Boolean?) {
        testSink = sink
        testAvailable = available
    }

    // ── Framing (identical to AutoCan's PacketManager.packHead_5AA5) ────────

    @JvmStatic
    fun pack(payload: ByteArray): ByteArray {
        val frame = ByteArray(payload.size + 3)
        frame[0] = 0x5A
        frame[1] = 0xA5.toByte()
        System.arraycopy(payload, 0, frame, 2, payload.size)
        var checksum: Short = 0
        for (i in 2..payload.size + 1) {
            checksum = (frame[i] + checksum).toShort()
        }
        frame[payload.size + 2] = ((checksum.toInt() and 255) - 1).toByte()
        return frame
    }

    /** Full frame for "set [function] to [value]". */
    @JvmStatic
    fun command(function: Int, value: Int): ByteArray =
        pack(byteArrayOf(2, CMD_AIR.toByte(), function.toByte(), value.toByte()))

    // ── Availability ────────────────────────────────────────────────────────

    /** True when this process may and can drive the CAN box directly. Cached. */
    @JvmStatic
    fun isAvailable(context: Context): Boolean {
        testAvailable?.let { return it }
        availability?.let { return it }
        val ok = try {
            Process.myUid() == Process.SYSTEM_UID &&
                isHiworldPeugeot(context) &&
                resolvePort() != null
        } catch (e: Throwable) {
            Log.w(TAG, "availability check failed: ${e.message}")
            false
        }
        availability = ok
        Log.i(TAG, "full CAN-box control available=$ok port=$portPath")
        return ok
    }

    /** Settings AutoCan itself reads: Hiworld protocol + a Peugeot-decoder model. */
    @JvmStatic
    fun isHiworldPeugeot(context: Context): Boolean {
        val cr = context.contentResolver
        val company = Settings.System.getString(cr, "hcnhw/can_type_settings")
            ?.split(":")?.firstOrNull()?.trim()?.toIntOrNull()
        val model = Settings.System.getInt(cr, "hcnhw/car_model_settings", 0)
        return company == HIWORLD_COMPANY && model in 1510..1536 && model != 1534
    }

    // ── Sending ─────────────────────────────────────────────────────────────

    /** Writes each frame in order. Blocking: call off the main thread. */
    @JvmStatic
    @Synchronized
    fun send(vararg frames: ByteArray): Boolean {
        testSink?.let { sink ->
            frames.forEach { sink.write(it) }
            return true
        }
        val path = portPath ?: resolvePort() ?: return false
        return try {
            val fd = Os.open(path, OsConstants.O_WRONLY or OsConstants.O_NOCTTY, 0)
            try {
                frames.forEachIndexed { i, frame ->
                    if (i > 0) Thread.sleep(30)
                    var off = 0
                    while (off < frame.size) off += Os.write(fd, frame, off, frame.size - off)
                }
            } finally {
                Os.close(fd)
            }
            true
        } catch (e: Exception) {
            Log.w(TAG, "CAN-box write to $path failed: ${e.message}")
            false
        }
    }

    // ── Port discovery ──────────────────────────────────────────────────────

    /** The CAN-box tty: the one AutoCan has open, else AutoCan's own platform table. */
    private fun resolvePort(): String? {
        portPath?.let { return it }
        val path = (autoCanOpenTty() ?: platformTty())?.takeIf { File(it).canWrite() }
        portPath = path
        return path
    }

    /** Same uid as AutoCan, so its open file descriptors are readable in /proc. */
    private fun autoCanOpenTty(): String? = try {
        File("/proc").listFiles { f -> f.name.all(Char::isDigit) }
            ?.firstOrNull { pid ->
                runCatching { File(pid, "cmdline").readText().substringBefore('\u0000') }
                    .getOrNull() == AUTOCAN_PROCESS
            }
            ?.let { pid -> File(pid, "fd").listFiles() }
            ?.mapNotNull { fd -> runCatching { Os.readlink(fd.path) }.getOrNull() }
            ?.firstOrNull { it.matches(Regex("/dev/tty(S|MT)\\d+")) }
    } catch (e: Throwable) {
        null
    }

    /** CanService's mapping from `ro.build.product` to the CAN-box port. */
    private fun platformTty(): String? {
        val product = systemProperty("ro.build.product")
        return when {
            product == "8227L_demo" -> "/dev/ttyMT2"
            product == "evb3561sv_w_65_m0" || product.startsWith("tb8321p2") -> "/dev/ttyMT1"
            product == "car_mt2712" -> "/dev/ttyS3"
            product.startsWith("tb8163p3") || product.startsWith("ac8257_demo") -> "/dev/ttyS2"
            else -> null
        }
    }

    private fun systemProperty(key: String): String = try {
        Class.forName("android.os.SystemProperties")
            .getMethod("get", String::class.java, String::class.java)
            .invoke(null, key, "") as String
    } catch (e: Throwable) {
        ""
    }
}
