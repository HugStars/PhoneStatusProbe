package top.hugstars.phonestatus

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import top.hugstars.phonestatus.config.AppConfig
import top.hugstars.phonestatus.config.CollectItem
import top.hugstars.phonestatus.net.StatusUploader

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
    fun runningRequiresEndpointAndItems() {
        val base = AppConfig(autoCollectEnabled = true, endpointUrl = "https://example.com/api")
        assertTrue(base.isRunning)
        assertFalse(base.copy(endpointUrl = "").isRunning)
        assertFalse(base.copy(enabledItems = emptySet()).isRunning)
        assertFalse(base.copy(autoCollectEnabled = false).isRunning)
    }
}
