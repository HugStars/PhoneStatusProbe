package top.hugstars.phonestatus.collect

import android.Manifest
import android.app.AlarmManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.HealthConnectFeatures
import androidx.health.connect.client.feature.ExperimentalFeatureAvailabilityApi
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.RestingHeartRateRecord

/**
 * 当前权限与系统能力快照
 * @property healthConnectBackgroundSupported 是否支持 Health Connect 后台读取权限
 * @property healthConnectBackgroundGranted 是否已授予后台读取权限
 * @property healthConnectHistorySupported 是否支持读取 30 天以前历史数据权限
 */
data class PermissionState(
    val foregroundLocation: Boolean = false,
    val backgroundLocation: Boolean = false,
    val phoneState: Boolean = false,
    val bluetoothConnect: Boolean = false,
    val mediaAccess: Boolean = false,
    val healthConnectAvailable: Boolean = false,
    val healthConnectPermission: Boolean = false,
    val healthConnectBackgroundSupported: Boolean = false,
    val healthConnectBackgroundGranted: Boolean = false,
    val healthConnectHistorySupported: Boolean = false,
    val exactAlarm: Boolean = false,
    val ignoreBatteryOptimization: Boolean = false
)

/**
 * Health Connect 心率权限细项状态
 * @property available Health Connect 是否可用
 * @property heartRateGranted 是否已授予心率读取权限
 * @property backgroundSupported 是否支持后台读取权限
 * @property backgroundGranted 是否已授予后台读取权限
 * @property historySupported 是否支持历史数据权限
 */
data class HealthConnectPermissionState(
    val available: Boolean = false,
    val heartRateGranted: Boolean = false,
    val backgroundSupported: Boolean = false,
    val backgroundGranted: Boolean = false,
    val historySupported: Boolean = false
) {
    /** 是否已具备前台与后台采集心率的完整权限 */
    val ready: Boolean
        get() = available && heartRateGranted && (!backgroundSupported || backgroundGranted)
}

/**
 * 权限与系统设置检查工具
 */
object Permissions {
    /**
     * 检查普通运行时权限
     * @param context 应用上下文
     * @param permission 权限名
     * @returns 是否已授予
     */
    fun isGranted(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    /**
     * 是否已授予精确定位权限
     * @param context 应用上下文
     * @returns 是否有任意定位权限
     */
    fun hasForegroundLocation(context: Context): Boolean =
        isGranted(context, Manifest.permission.ACCESS_FINE_LOCATION) ||
            isGranted(context, Manifest.permission.ACCESS_COARSE_LOCATION)

    /**
     * 是否已授予后台定位权限
     * @param context 应用上下文
     * @returns 是否允许后台定位
     */
    fun hasBackgroundLocation(context: Context): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            isGranted(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION)

    /**
     * 是否已授予读取电话状态权限
     * @param context 应用上下文
     * @returns 是否已授予
     */
    fun hasPhoneState(context: Context): Boolean =
        isGranted(context, Manifest.permission.READ_PHONE_STATE)

    /**
     * 是否已授予蓝牙连接权限
     * @param context 应用上下文
     * @returns 是否已授予
     */
    fun hasBluetoothConnect(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return isGranted(context, Manifest.permission.BLUETOOTH_CONNECT)
    }

    /**
     * 是否已开启通知使用权（媒体播放采集依赖）
     * @param context 应用上下文
     * @returns 是否已开启
     */
    fun hasNotificationAccess(context: Context): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ) ?: return false
        return enabled.split(':').any { flat ->
            ComponentName.unflattenFromString(flat)?.packageName == context.packageName
        }
    }

    /**
     * 是否允许精确闹钟调度
     * @param context 应用上下文
     * @returns 是否允许
     */
    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val manager = context.getSystemService(AlarmManager::class.java) ?: return false
        return manager.canScheduleExactAlarms()
    }

    /**
     * 是否已忽略电池优化
     * @param context 应用上下文
     * @returns 是否在白名单中
     */
    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val manager = context.getSystemService(PowerManager::class.java) ?: return false
        return manager.isIgnoringBatteryOptimizations(context.packageName)
    }

    /**
     * 检查 Health Connect 是否可用、心率读取及后台读取权限
     * @param context 应用上下文
     * @returns Health Connect 权限细项状态
     */
    @OptIn(ExperimentalFeatureAvailabilityApi::class)
    suspend fun healthConnectState(context: Context): HealthConnectPermissionState {
        val available = runCatching {
            HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE
        }.getOrDefault(false)
        if (!available) return HealthConnectPermissionState()
        val client = runCatching { HealthConnectClient.getOrCreate(context) }.getOrNull()
            ?: return HealthConnectPermissionState(available = true)
        val granted = runCatching {
            client.permissionController.getGrantedPermissions()
        }.getOrDefault(emptySet())
        val features = runCatching { client.features }.getOrNull()
        val backgroundSupported = features?.getFeatureStatus(
            HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_IN_BACKGROUND
        ) == HealthConnectFeatures.FEATURE_STATUS_AVAILABLE
        val historySupported = features?.getFeatureStatus(
            HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_HISTORY
        ) == HealthConnectFeatures.FEATURE_STATUS_AVAILABLE
        return HealthConnectPermissionState(
            available = true,
            heartRateGranted = granted.contains(
                HealthPermission.getReadPermission(HeartRateRecord::class)
            ) || granted.contains(
                HealthPermission.getReadPermission(RestingHeartRateRecord::class)
            ),
            backgroundSupported = backgroundSupported,
            backgroundGranted = granted.contains(
                HealthPermission.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND
            ),
            historySupported = historySupported
        )
    }

    /**
     * 汇总当前所有权限与系统状态
     * @param context 应用上下文
     * @returns 权限快照
     */
    suspend fun snapshot(context: Context): PermissionState {
        val health = healthConnectState(context)
        return PermissionState(
            foregroundLocation = hasForegroundLocation(context),
            backgroundLocation = hasBackgroundLocation(context),
            phoneState = hasPhoneState(context),
            bluetoothConnect = hasBluetoothConnect(context),
            mediaAccess = hasNotificationAccess(context),
            healthConnectAvailable = health.available,
            healthConnectPermission = health.ready,
            healthConnectBackgroundSupported = health.backgroundSupported,
            healthConnectBackgroundGranted = health.backgroundGranted,
            healthConnectHistorySupported = health.historySupported,
            exactAlarm = canScheduleExactAlarms(context),
            ignoreBatteryOptimization = isIgnoringBatteryOptimizations(context)
        )
    }
}
