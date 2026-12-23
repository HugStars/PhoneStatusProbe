package top.hugstars.phonestatus.config

import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** 静默规则的日期判断模式 */
enum class QuietDayMode(val key: String, val label: String) {
    /** 按周掩码（周一至周日自由选择） */
    WEEK("week", "按周几"),

    /** 按内置法定工作日 / 调休日历 */
    STATUTORY_WORKDAY("workday", "法定工作日"),

    /** 按内置法定休息日 / 调休日历 */
    STATUTORY_HOLIDAY("holiday", "法定节假日");

    companion object {
        /**
         * 从持久化键解析日期模式
         * @param key 持久化键
         * @returns 日期模式，未知值回退为按周几
         */
        fun fromKey(key: String?): QuietDayMode =
            values().firstOrNull { it.key == key } ?: WEEK
    }
}

/**
 * 单条采集静默规则
 * @property enabled 是否启用
 * @property startMinute 开始分钟（当天 0..1439）
 * @property endMinute 结束分钟（当天 0..1439，早于开始分钟表示跨午夜）
 * @property daysMask 周掩码，bit0=周一 … bit6=周日（仅按周几模式使用）
 * @property dayMode 日期判断模式：按周几 / 法定工作日 / 法定节假日
 */
data class QuietRule(
    val enabled: Boolean = false,
    val startMinute: Int = 22 * 60,
    val endMinute: Int = 8 * 60,
    val daysMask: Int = ALL_DAYS,
    val dayMode: QuietDayMode = QuietDayMode.WEEK
) {
    /**
     * 判断指定时间是否处于静默区间内（支持跨午夜）
     * @param timestamp 毫秒时间戳
     * @returns 是否处于静默时段
     */
    fun isActiveAt(timestamp: Long): Boolean {
        if (!enabled || startMinute == endMinute) return false
        val dateTime = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault())
        val date = dateTime.toLocalDate()
        val minute = dateTime.hour * 60 + dateTime.minute
        return when {
            startMinute < endMinute ->
                minute >= startMinute && minute < endMinute && dayMatches(date)
            minute >= startMinute -> dayMatches(date)
            minute < endMinute -> dayMatches(date.minusDays(1))
            else -> false
        }
    }

    /**
     * 判断日期是否符合当前日期模式
     * @param date 日期
     * @returns 是否命中
     */
    private fun dayMatches(date: LocalDate): Boolean = when (dayMode) {
        QuietDayMode.WEEK -> daysMask and (1 shl (date.dayOfWeek.value - 1)) != 0
        QuietDayMode.STATUTORY_WORKDAY -> ChineseWorkCalendar.isWorkday(date)
        QuietDayMode.STATUTORY_HOLIDAY -> ChineseWorkCalendar.isRestDay(date)
    }

    /**
     * 规范化时间与周掩码
     * @returns 规范化后的规则
     */
    fun normalized(): QuietRule = copy(
        startMinute = startMinute.coerceIn(0, 1439),
        endMinute = endMinute.coerceIn(0, 1439),
        daysMask = daysMask and ALL_DAYS
    )

    companion object {
        /** 每天 */
        const val ALL_DAYS = 0b1111111

        /** 周一至周五 */
        const val WORKDAYS = 0b0011111

        /** 周六、周日 */
        const val WEEKEND = 0b1100000
    }
}

/**
 * 全局与分项静默规则集合
 * @property global 对所有采集项生效的规则
 * @property items 单个采集项的附加规则
 */
data class QuietConfig(
    val global: QuietRule = QuietRule(),
    val items: Map<CollectItem, QuietRule> = emptyMap()
) {
    /**
     * 判断采集项在指定时间是否应停止采集（全局或单项任一生效）
     * @param item 采集项
     * @param timestamp 毫秒时间戳
     * @returns 是否应跳过采集
     */
    fun isItemBlocked(item: CollectItem, timestamp: Long): Boolean =
        global.isActiveAt(timestamp) || items[item]?.isActiveAt(timestamp) == true

    /**
     * 获取采集项生效的单项规则（未配置返回默认关闭规则）
     * @param item 采集项
     * @returns 单项规则
     */
    fun ruleFor(item: CollectItem): QuietRule = items[item] ?: QuietRule()

    /**
     * 替换某个采集项的单项规则
     * @param item 采集项
     * @param rule 新规则
     * @returns 更新后的配置
     */
    fun withItemRule(item: CollectItem, rule: QuietRule): QuietConfig =
        copy(items = items + (item to rule))

    /** 是否存在任何启用的规则 */
    val hasEnabledRule: Boolean
        get() = global.enabled || items.values.any { it.enabled }

    /**
     * 规范化全部规则
     * @returns 规范化后的配置
     */
    fun normalized(): QuietConfig = QuietConfig(
        global = global.normalized(),
        items = items.mapValues { it.value.normalized() }
    )

    /**
     * 序列化为 JSON
     * @returns JSON 文本
     */
    fun toJson(): String = JSONObject().apply {
        put("global", global.toJson())
        val itemObject = JSONObject()
        items.forEach { (item, rule) -> itemObject.put(item.key, rule.toJson()) }
        put("items", itemObject)
    }.toString()

    companion object {
        /**
         * 从 JSON 反序列化，解析失败返回默认配置
         * @param raw JSON 文本
         * @returns 静默配置
         */
        fun fromJson(raw: String?): QuietConfig {
            if (raw.isNullOrBlank()) return QuietConfig()
            return runCatching {
                val root = JSONObject(raw)
                val global = root.optJSONObject("global")?.let { ruleFromJson(it) }
                    ?: QuietRule()
                val itemObject = root.optJSONObject("items")
                val items = mutableMapOf<CollectItem, QuietRule>()
                if (itemObject != null) {
                    CollectItem.values().forEach { item ->
                        itemObject.optJSONObject(item.key)?.let { rule ->
                            items[item] = ruleFromJson(rule)
                        }
                    }
                }
                QuietConfig(global = global, items = items).normalized()
            }.getOrDefault(QuietConfig())
        }

        private fun ruleFromJson(obj: JSONObject): QuietRule = QuietRule(
            enabled = obj.optBoolean("enabled", false),
            startMinute = obj.optInt("startMinute", 22 * 60),
            endMinute = obj.optInt("endMinute", 8 * 60),
            daysMask = obj.optInt("daysMask", QuietRule.ALL_DAYS),
            dayMode = QuietDayMode.fromKey(obj.optString("dayMode", QuietDayMode.WEEK.key))
        )
    }
}

/**
 * 将规则转为 JSON 对象
 * @returns JSON 对象
 */
private fun QuietRule.toJson(): JSONObject = JSONObject().apply {
    put("enabled", enabled)
    put("startMinute", startMinute)
    put("endMinute", endMinute)
    put("daysMask", daysMask)
    put("dayMode", dayMode.key)
}
