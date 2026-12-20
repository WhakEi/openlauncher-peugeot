package com.openlauncher.app.service

import com.hcn.autocan.hiworld.gm.air.AIR

/**
 * Clean, Compose-friendly snapshot of the car's climate state, mapped from the
 * OEM [AIR] parcelable that AutoCan streams through IAirCallBack.CallBackEvent.
 *
 * All fields are read defensively via the Java getters; AutoCan populates only
 * what the active CAN profile (here: PSA_W22) actually reports, so unsupported
 * values simply stay at their defaults.
 */
data class ClimateState(
    val connected: Boolean = false,       // bound to CanService and receiving callbacks
    val autoCanPresent: Boolean = true,   // false → AutoCan not installed/bindable
    val powerOn: Boolean = true,          // climate system powered
    val acOn: Boolean = false,            // A/C compressor engaged
    val auto: Boolean = false,            // AUTO mode
    val dual: Boolean = false,            // dual-zone split
    val recirc: Boolean = false,          // recirculation (inner cycle)
    val fan: Int = 0,
    val fanMax: Int = 7,
    val leftTemp: String = "--",          // driver-side set temp (e.g. "22", "LO", "HI")
    val rightTemp: String = "--",         // passenger-side set temp
    val hasDualZone: Boolean = false,     // passenger temp is independently reported
    val frontDefrost: Boolean = false,
    val rearDefrost: Boolean = false,
    val leftSeatHeat: Int = 0,            // 0 = off, 1..n = level
    val rightSeatHeat: Int = 0,
    val windMode: Int = 0                 // air-distribution mode index
) {
    fun mergeFrom(air: AIR): ClimateState {
        val fanMaxRaw = safe { air.getWindLevMax() }
        val left = tempOf(safe { air.getLeftTempNum() }, safe { air.getLeftTempLevel() })
        val right = tempOf(safe { air.getRightTempNum() }, safe { air.getRightTempLevel() })
        return copy(
            powerOn = safeInt { air.getPowerFlag() } != 0,
            acOn = safeInt { air.getACFlag() } == 1,
            auto = safeInt { air.getAutoMode() } == 1 ||
                   safeInt { air.getBigAutoFlag() } == 1 ||
                   safeInt { air.getSmallAutoFlag() } == 1,
            dual = safeInt { air.getDual() } == 1,
            recirc = safeInt { air.getInnerCycle() } == 1 || safeInt { air.getCycleMode() } == 1,
            fan = safeInt { air.getWind_level() }.coerceAtLeast(0),
            fanMax = if (fanMaxRaw != null && fanMaxRaw > 0) fanMaxRaw else 7,
            leftTemp = left,
            rightTemp = right,
            hasDualZone = right != "--" && right.isNotBlank() && right != left,
            frontDefrost = safeInt { air.getFrontDisFog() } == 1 || safeInt { air.getGlassFrontFlag() } == 1,
            rearDefrost = safeInt { air.getRearDisFog() } == 1,
            leftSeatHeat = safeInt { air.getLeftChairHeat() },
            rightSeatHeat = safeInt { air.getRightChairHeat() },
            windMode = safeInt { air.getWindMode() }
        )
    }

    private fun tempOf(num: String?, level: Int?): String {
        if (!num.isNullOrBlank()) return num.trim()
        if (level != null && level > 0) return level.toString()
        return "--"
    }

    private inline fun safeInt(block: () -> Int): Int = try { block() } catch (e: Throwable) { 0 }
    private inline fun <T> safe(block: () -> T): T? = try { block() } catch (e: Throwable) { null }
}
