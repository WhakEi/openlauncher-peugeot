package com.openlauncher.climate.core

import android.os.Bundle
import com.hcn.autocan.hiworld.gm.air.AIR

/**
 * Snapshot of the car's climate system as reported by the stock AutoCan app.
 *
 * Field semantics follow the Hiworld PSA decoder (CAN profile PSA_W22), which
 * fills the OEM [AIR] object from the CAN box's A/C frame:
 *  - temperatures arrive as strings: "22.5℃", "71.0F", "LOW", "HI" or "_._"
 *  - fan level 0..[fanMax] (8 on PSA)
 *  - [cycleMode]: 1 = recirculation, 2 = fresh air, 3 = automatic
 *  - [windMode] is a vent bitmask: 1 = feet, 2 = face, 4 = windshield
 *
 * AutoCan only pushes state while the climate system is switched ON, so a
 * state received from it always implies power on; OFF is inferred by
 * [ClimateController] (see its power handling).
 */
data class ClimateState(
    /** Bound to AutoCan's CanService. */
    val connected: Boolean = false,
    /** False when AutoCan isn't installed / can't be bound on this unit. */
    val autoCanPresent: Boolean = true,
    /** True once a fresh state arrived from the car since start-up (else: last known). */
    val live: Boolean = false,
    /** Every climate function is controllable (direct CAN-box path, see PsaCanBox). */
    val fullControl: Boolean = false,
    /** Wall-clock time the values last came from the car (0 = never). */
    val updatedAt: Long = 0L,

    val powerOn: Boolean = false,
    val acOn: Boolean = false,
    val acMax: Boolean = false,
    val auto: Boolean = false,
    val autoIntensity: Int = 0,
    val dual: Boolean = false,
    val cycleMode: Int = 0,
    val fan: Int = 0,
    val fanMax: Int = DEFAULT_FAN_MAX,
    val leftTempRaw: String = "",
    val rightTempRaw: String = "",
    val frontDefrost: Boolean = false,
    val rearDefrost: Boolean = false,
    val windMode: Int = 0,
    val leftSeatHeat: Int = 0,
    val rightSeatHeat: Int = 0,
) {
    val recirc: Boolean get() = cycleMode == CYCLE_RECIRC

    /** Driver set-point for display: "22.5°", "LO", "HI" or "--". */
    val leftTemp: String get() = formatTemp(leftTempRaw)
    /** Passenger set-point for display. */
    val rightTemp: String get() = formatTemp(rightTempRaw)
    /** Driver set-point as a number (°C or °F as reported); LO/HI map to the range ends. */
    val leftTempValue: Float? get() = parseTemp(leftTempRaw)
    val rightTempValue: Float? get() = parseTemp(rightTempRaw)
    val usesFahrenheit: Boolean get() = leftTempRaw.trim().endsWith("F")

    /** The car reports a separate passenger set-point. */
    val hasDualZone: Boolean get() = rightTempRaw.isNotBlank()

    val ventFeet: Boolean get() = windMode and VENT_FEET != 0
    val ventFace: Boolean get() = windMode and VENT_FACE != 0
    val ventWindshield: Boolean get() = windMode and VENT_WINDSHIELD != 0

    /** Builds the next state from an AIR object pushed by AutoCan. */
    fun mergeFrom(air: AIR): ClimateState {
        val maxRaw = safeInt { air.getWindLevMax() }
        val cycleRaw = safeInt { air.getCycleMode() }
        return copy(
            live = true,
            updatedAt = System.currentTimeMillis(),
            // The PSA decoder only refreshes (and so only pushes) when this flag
            // is 1; an OFF transition arrives as silence and is inferred by
            // ClimateController instead.
            powerOn = safeInt { air.getPowerFlag() } == 1,
            acOn = safeInt { air.getACFlag() } == 1,
            acMax = safeInt { air.getACMax() } != 0,
            auto = safeInt { air.getAutoMode() } == 1 ||
                safeInt { air.getBigAutoFlag() } == 1 ||
                safeInt { air.getSmallAutoFlag() } == 1,
            autoIntensity = safeInt { air.getWindIntensity() },
            dual = safeInt { air.getDual() } == 1,
            cycleMode = if (cycleRaw != 0) cycleRaw
                else if (safeInt { air.getInnerCycle() } == 1) CYCLE_RECIRC else 0,
            fan = safeInt { air.getWind_level() }.coerceAtLeast(0),
            fanMax = if (maxRaw > 0) maxRaw else DEFAULT_FAN_MAX,
            leftTempRaw = safeStr { air.getLeftTempNum() },
            rightTempRaw = safeStr { air.getRightTempNum() },
            frontDefrost = safeInt { air.getFrontDisFog() } == 1 ||
                safeInt { air.getGlassFrontFlag() } == 1,
            rearDefrost = safeInt { air.getRearDisFog() } == 1,
            windMode = safeInt { air.getWindMode() },
            leftSeatHeat = safeInt { air.getLeftChairHeat() },
            rightSeatHeat = safeInt { air.getRightChairHeat() },
        )
    }

    /** For sharing the newest state between the launcher and the Climate app. */
    fun toBundle(): Bundle = Bundle().apply {
        putBoolean("connected", connected)
        putBoolean("live", live)
        putLong("updatedAt", updatedAt)
        putBoolean("powerOn", powerOn)
        putBoolean("acOn", acOn)
        putBoolean("acMax", acMax)
        putBoolean("auto", auto)
        putInt("autoIntensity", autoIntensity)
        putBoolean("dual", dual)
        putInt("cycleMode", cycleMode)
        putInt("fan", fan)
        putInt("fanMax", fanMax)
        putString("leftTempRaw", leftTempRaw)
        putString("rightTempRaw", rightTempRaw)
        putBoolean("frontDefrost", frontDefrost)
        putBoolean("rearDefrost", rearDefrost)
        putInt("windMode", windMode)
    }

    /** Car values from a peer's bundle; keeps this process's own connection flags. */
    fun withCarValuesFrom(b: Bundle, live: Boolean): ClimateState = copy(
        live = live,
        updatedAt = b.getLong("updatedAt"),
        powerOn = b.getBoolean("powerOn"),
        acOn = b.getBoolean("acOn"),
        acMax = b.getBoolean("acMax"),
        auto = b.getBoolean("auto"),
        autoIntensity = b.getInt("autoIntensity"),
        dual = b.getBoolean("dual"),
        cycleMode = b.getInt("cycleMode"),
        fan = b.getInt("fan"),
        fanMax = b.getInt("fanMax", DEFAULT_FAN_MAX),
        leftTempRaw = b.getString("leftTempRaw") ?: "",
        rightTempRaw = b.getString("rightTempRaw") ?: "",
        frontDefrost = b.getBoolean("frontDefrost"),
        rearDefrost = b.getBoolean("rearDefrost"),
        windMode = b.getInt("windMode"),
    )

    companion object {
        const val DEFAULT_FAN_MAX = 8
        /** AUTO intensity levels as the car reports them. */
        const val AUTO_SOFT = 1
        const val AUTO_NORMAL = 2
        const val AUTO_FAST = 3
        const val CYCLE_RECIRC = 1
        const val CYCLE_FRESH = 2
        const val CYCLE_AUTO = 3
        const val VENT_FEET = 1
        const val VENT_FACE = 2
        const val VENT_WINDSHIELD = 4

        @JvmStatic
        fun formatTemp(raw: String?): String {
            val s = raw?.trim().orEmpty()
            if (s.isEmpty() || s == "_._") return "--"
            val upper = s.uppercase()
            if (upper.startsWith("LO")) return "LO"
            if (upper.startsWith("HI")) return "HI"
            val number = numericPart(s) ?: return s
            return "$number°"
        }

        @JvmStatic
        fun parseTemp(raw: String?): Float? {
            val s = raw?.trim().orEmpty()
            if (s.isEmpty() || s == "_._") return null
            val upper = s.uppercase()
            val fahrenheit = upper.endsWith("F")
            if (upper.startsWith("LO")) return if (fahrenheit) 60f else 15f
            if (upper.startsWith("HI")) return if (fahrenheit) 85f else 30f
            return numericPart(s)?.toFloatOrNull()
        }

        private fun numericPart(s: String): String? =
            Regex("""-?\d+(\.\d+)?""").find(s)?.value

        private inline fun safeInt(block: () -> Int): Int =
            try { block() } catch (e: Throwable) { 0 }

        private inline fun safeStr(block: () -> String?): String =
            try { block()?.trim().orEmpty() } catch (e: Throwable) { "" }
    }
}
