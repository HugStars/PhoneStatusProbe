package top.hugstars.phonestatus.collect

import kotlin.math.abs
import kotlin.math.round

/**
 * 电池充电电流与功率估算
 */
object BatteryPowerEstimator {
    /**
     * 将 BatteryManager 原始电流值规范为毫安
     * @param raw 原始 CURRENT_NOW 值（多数设备为 µA，部分机型直接返回 mA）
     * @returns 电流绝对值（mA）
     */
    fun normalizeCurrentMa(raw: Int): Double {
        val magnitude = abs(raw.toLong()).toDouble()
        return if (magnitude > 20_000.0) magnitude / 1000.0 else magnitude
    }

    /**
     * 估算充电功率
     * @param raw 原始 CURRENT_NOW 值
     * @param voltageMv 电池电压（mV）
     * @returns 估算功率（W），无法计算返回 null
     */
    fun estimatePowerW(raw: Int, voltageMv: Int): Double? {
        if (voltageMv <= 0) return null
        val currentMa = normalizeCurrentMa(raw)
        if (currentMa <= 0.0) return null
        val watts = currentMa * voltageMv / 1_000_000.0
        if (watts <= 0.0 || watts > 500.0) return null
        return round(watts * 10.0) / 10.0
    }
}
