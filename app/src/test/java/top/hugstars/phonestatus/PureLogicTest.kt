package top.hugstars.phonestatus

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import top.hugstars.phonestatus.config.AppConfig
import top.hugstars.phonestatus.config.CollectItem
import top.hugstars.phonestatus.config.ThemeMode
import top.hugstars.phonestatus.data.formatByteCount
import top.hugstars.phonestatus.data.formatProcessUptime
import top.hugstars.phonestatus.collect.BatteryPowerEstimator
import top.hugstars.phonestatus.config.QuietDayMode
import top.hugstars.phonestatus.config.QuietRule
import top.hugstars.phonestatus.net.StatusUploader
import top.hugstars.phonestatus.net.UpdateChecker
import java.util.Calendar

/**
 * 纯逻辑单元测试
 */
class PureLogicTest {
    @Test
    fun endpointValidationWorks() {
        assertTrue(StatusUploader.isValidEndpoint("https://status.example.com/api/status_callback"))
        assertTrue(StatusUploader.isValidEndpoint("http://192.168.1.10:8787/api/status_callback"))
        assertFalse(StatusUploader.isValidEndpoint(""))
        assertFalse(StatusUploader.isValidEndpoint("ftp://example.com/upload"))
        assertFalse(StatusUploader.isValidEndpoint("not a url"))
    }

    @Test
    fun configNormalizesLimits() {
        val config = AppConfig(
            intervalMinutes = 99999,
            timeoutSeconds = 0,
            endpointUrl = "  https://example.com/api  ",
            source = "  ",
            enabledItems = setOf(CollectItem.HEART_RATE)
        ).normalized()
        assertTrue(config.intervalMinutes == 1440)
        assertTrue(config.timeoutSeconds == 1)
        assertTrue(config.endpointUrl == "https://example.com/api")
        assertTrue(config.source == "phone")
        assertFalse(config.isRunning)
    }

    @Test
    fun versionComparisonWorks() {
        assertEquals(0, UpdateChecker.compareVersions("1.0.0", "1.0.0"))
        assertEquals(0, UpdateChecker.compareVersions("v1.0.0-debug", "1.0.0"))
        assertTrue(UpdateChecker.compareVersions("1.2.0", "1.1.9") > 0)
        assertTrue(UpdateChecker.compareVersions("1.0.0", "1.0.1") < 0)
        assertTrue(UpdateChecker.compareVersions("1.10.0", "1.9.9") > 0)
        assertEquals("1.2.3", UpdateChecker.normalizeVersion("v1.2.3-beta+1"))
        assertEquals("", UpdateChecker.normalizeVersion("abc"))
    }

    @Test
    fun quietRuleTimeWindowsWork() {
        fun localTime(dayOfWeek: Int, hour: Int, minute: Int = 0): Long {
            val calendar = Calendar.getInstance()
            calendar.set(Calendar.DAY_OF_WEEK, dayOfWeek)
            calendar.set(Calendar.HOUR_OF_DAY, hour)
            calendar.set(Calendar.MINUTE, minute)
            calendar.set(Calendar.SECOND, 0)
            calendar.set(Calendar.MILLISECOND, 0)
            return calendar.timeInMillis
        }
        val overnight = QuietRule(
            enabled = true,
            startMinute = 22 * 60,
            endMinute = 8 * 60,
            daysMask = QuietRule.WORKDAYS
        )
        assertTrue(overnight.isActiveAt(localTime(Calendar.TUESDAY, 23)))
        assertTrue(overnight.isActiveAt(localTime(Calendar.TUESDAY, 7)))
        assertFalse(overnight.isActiveAt(localTime(Calendar.MONDAY, 7)))
        assertTrue(overnight.isActiveAt(localTime(Calendar.FRIDAY, 23)))
        assertTrue(overnight.isActiveAt(localTime(Calendar.SATURDAY, 7)))
        assertFalse(overnight.isActiveAt(localTime(Calendar.SATURDAY, 23)))
        assertFalse(overnight.isActiveAt(localTime(Calendar.SUNDAY, 7)))
        assertFalse(overnight.isActiveAt(localTime(Calendar.MONDAY, 8)))

        val daytime = QuietRule(
            enabled = true,
            startMinute = 9 * 60,
            endMinute = 17 * 60,
            daysMask = QuietRule.WEEKEND
        )
        assertTrue(daytime.isActiveAt(localTime(Calendar.SATURDAY, 9)))
        assertTrue(daytime.isActiveAt(localTime(Calendar.SUNDAY, 16, 59)))
        assertFalse(daytime.isActiveAt(localTime(Calendar.SUNDAY, 17)))
        assertFalse(daytime.isActiveAt(localTime(Calendar.FRIDAY, 10)))
        assertFalse(daytime.copy(enabled = false).isActiveAt(localTime(Calendar.SATURDAY, 10)))
        assertFalse(daytime.copy(endMinute = 9 * 60).isActiveAt(localTime(Calendar.SATURDAY, 10)))
    }

    @Test
    fun statutoryQuietModesWork() {
        fun localTime(year: Int, month: Int, day: Int, hour: Int, minute: Int = 0): Long {
            return Calendar.getInstance().apply {
                set(year, month - 1, day, hour, minute, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }
        val workdayRule = QuietRule(
            enabled = true,
            startMinute = 9 * 60,
            endMinute = 18 * 60,
            dayMode = QuietDayMode.STATUTORY_WORKDAY
        )
        assertFalse(workdayRule.isActiveAt(localTime(2026, 10, 1, 10)))
        assertTrue(workdayRule.isActiveAt(localTime(2026, 9, 20, 10)))
        assertTrue(workdayRule.isActiveAt(localTime(2027, 1, 31, 10)))
        assertFalse(workdayRule.isActiveAt(localTime(2027, 6, 9, 10)))
        val holidayRule = QuietRule(
            enabled = true,
            startMinute = 9 * 60,
            endMinute = 18 * 60,
            dayMode = QuietDayMode.STATUTORY_HOLIDAY
        )
        assertTrue(holidayRule.isActiveAt(localTime(2026, 10, 1, 10)))
        assertFalse(holidayRule.isActiveAt(localTime(2026, 9, 20, 10)))
        assertTrue(holidayRule.isActiveAt(localTime(2026, 4, 5, 10)))
        val overnightHoliday = QuietRule(
            enabled = true,
            startMinute = 22 * 60,
            endMinute = 8 * 60,
            dayMode = QuietDayMode.STATUTORY_HOLIDAY
        )
        assertTrue(overnightHoliday.isActiveAt(localTime(2026, 10, 2, 7)))
        assertFalse(overnightHoliday.isActiveAt(localTime(2026, 9, 21, 7)))
    }

    @Test
    fun chargingPowerEstimationWorks() {
        assertEquals(3000.0, BatteryPowerEstimator.normalizeCurrentMa(3_000_000), 0.0001)
        assertEquals(1500.0, BatteryPowerEstimator.normalizeCurrentMa(1500), 0.0001)
        assertEquals(13.2, BatteryPowerEstimator.estimatePowerW(3_000_000, 4400)!!, 0.01)
        assertEquals(6.6, BatteryPowerEstimator.estimatePowerW(1500, 4400)!!, 0.01)
        assertEquals(null, BatteryPowerEstimator.estimatePowerW(0, 4400))
        assertEquals(null, BatteryPowerEstimator.estimatePowerW(3_000_000, 0))
    }

    @Test
    fun runningRequiresEndpointAndItems() {
        val base = AppConfig(autoCollectEnabled = true, endpointUrl = "https://example.com/api")
        assertTrue(base.isRunning)
        assertFalse(base.copy(endpointUrl = "").isRunning)
        assertFalse(base.copy(enabledItems = emptySet()).isRunning)
        assertFalse(base.copy(autoCollectEnabled = false).isRunning)
    }

    @Test
    fun themeModeParsesAndDefaultsToSystem() {
        assertTrue(ThemeMode.fromKey(null) == ThemeMode.SYSTEM)
        assertTrue(ThemeMode.fromKey("light") == ThemeMode.LIGHT)
        assertTrue(ThemeMode.fromKey("dark") == ThemeMode.DARK)
        assertTrue(ThemeMode.fromKey("unknown") == ThemeMode.SYSTEM)
    }

    @Test
    fun runtimeFormattingWorks() {
        assertEquals("0 B", formatByteCount(0L))
        assertEquals("512 B", formatByteCount(512L))
        assertEquals("1.5 KB", formatByteCount(1536L))
        assertEquals("2.0 MB", formatByteCount(2L * 1024L * 1024L))
        assertEquals("1.00 GB", formatByteCount(1024L * 1024L * 1024L))
        assertEquals("45 秒", formatProcessUptime(45_000L))
        assertEquals("2 分 5 秒", formatProcessUptime(125_000L))
        assertEquals("1 小时 2 分", formatProcessUptime((3600L + 120L) * 1000L))
    }
}
