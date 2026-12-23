package top.hugstars.phonestatus.config

import java.time.DayOfWeek
import java.time.LocalDate

/**
 * 内置中国法定节假日与调休上班日历（2025–2027）
 * 数据来源：国务院办公厅公布的年度部分节假日安排
 */
object ChineseWorkCalendar {
    /** 当前内置数据覆盖的年份范围文案 */
    const val SUPPORTED_YEARS = "2025–2027"

    private fun dateRange(
        startYear: Int,
        startMonth: Int,
        startDay: Int,
        endYear: Int,
        endMonth: Int,
        endDay: Int
    ): List<LocalDate> {
        val start = LocalDate.of(startYear, startMonth, startDay)
        val end = LocalDate.of(endYear, endMonth, endDay)
        return generateSequence(start) { it.plusDays(1) }
            .takeWhile { !it.isAfter(end) }
            .toList()
    }

    private val holidays: Set<LocalDate> = buildSet {
        // 2025
        add(LocalDate.of(2025, 1, 1))
        addAll(dateRange(2025, 1, 28, 2025, 2, 4))
        addAll(dateRange(2025, 4, 4, 2025, 4, 6))
        addAll(dateRange(2025, 5, 1, 2025, 5, 5))
        addAll(dateRange(2025, 5, 31, 2025, 6, 2))
        addAll(dateRange(2025, 10, 1, 2025, 10, 8))
        // 2026
        addAll(dateRange(2026, 1, 1, 2026, 1, 3))
        addAll(dateRange(2026, 2, 15, 2026, 2, 23))
        addAll(dateRange(2026, 4, 4, 2026, 4, 6))
        addAll(dateRange(2026, 5, 1, 2026, 5, 5))
        addAll(dateRange(2026, 6, 19, 2026, 6, 21))
        addAll(dateRange(2026, 9, 25, 2026, 9, 27))
        addAll(dateRange(2026, 10, 1, 2026, 10, 7))
        // 2027
        addAll(dateRange(2027, 1, 1, 2027, 1, 3))
        addAll(dateRange(2027, 2, 5, 2027, 2, 13))
        addAll(dateRange(2027, 4, 3, 2027, 4, 5))
        addAll(dateRange(2027, 5, 1, 2027, 5, 5))
        add(LocalDate.of(2027, 6, 9))
        add(LocalDate.of(2027, 9, 15))
        addAll(dateRange(2027, 10, 1, 2027, 10, 7))
    }

    private val makeupWorkdays: Set<LocalDate> = setOf(
        // 2025
        LocalDate.of(2025, 1, 26),
        LocalDate.of(2025, 2, 8),
        LocalDate.of(2025, 4, 27),
        LocalDate.of(2025, 9, 28),
        LocalDate.of(2025, 10, 11),
        // 2026
        LocalDate.of(2026, 1, 4),
        LocalDate.of(2026, 2, 14),
        LocalDate.of(2026, 2, 28),
        LocalDate.of(2026, 5, 9),
        LocalDate.of(2026, 9, 20),
        LocalDate.of(2026, 10, 10),
        // 2027
        LocalDate.of(2027, 1, 31),
        LocalDate.of(2027, 2, 14),
        LocalDate.of(2027, 5, 8),
        LocalDate.of(2027, 9, 26),
        LocalDate.of(2027, 10, 9)
    )

    /**
     * 判断指定日期是否为法定工作日（含调休上班的周末，不含法定放假日）
     * @param date 日期
     * @returns 是否工作日
     */
    fun isWorkday(date: LocalDate): Boolean = when {
        date in makeupWorkdays -> true
        date in holidays -> false
        else -> date.dayOfWeek != DayOfWeek.SATURDAY && date.dayOfWeek != DayOfWeek.SUNDAY
    }

    /**
     * 判断指定日期是否为法定休息日（周末或法定节假日，扣除调休上班日）
     * @param date 日期
     * @returns 是否休息日
     */
    fun isRestDay(date: LocalDate): Boolean = !isWorkday(date)
}
