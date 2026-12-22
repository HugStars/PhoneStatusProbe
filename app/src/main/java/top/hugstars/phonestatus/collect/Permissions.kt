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
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.HeartRateRecord

/**
 * 当前权限与系统能力快照
 */
data class PermissionState(
    val foregroundLocation: Boolean = false,
    val backgroundLocation: Boolean = false,
    val phoneState: Boolean = false,
    val bluetoothConnect: Boolean = false,
    val mediaAccess: Boolean = false,
    val healthConnectAvailable: Boolean = false,
    val healthConnectPermission: Boolean = false,
    val exactAlarm: Boolean = false,
    val ignoreBatteryOptimization: Boolean = false
)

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
     * 检查 Health Connect 是否可用以及心率读取权限
     * @param context 应用上下文
     * @returns 可用性与权限状态
     */
    suspend fun hasHealthConnectPermission(context: Context): Pair<Boolean, Boolean> {
        val available = runCatching {
            HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE
        }.getOrDefault(false)
        if (!available) return false to false
        val permission = HealthPermission.getReadPermission(HeartRateRecord::class)
        val granted = runCatching {
            HealthConnectClient.getOrCreate(context)
                .permissionController
                .getGrantedPermissions()
                .contains(permission)
        }.getOrDefault(false)
        return true to granted
    }

    /**
     * 汇总当前所有权限与系统状态
     * @param context 应用上下文
     * @returns 权限快照
     */
    suspend fun snapshot(context: Context): PermissionState {
        val (hcAvailable, hcGranted) = hasHealthConnectPermission(context)
        return PermissionState(
            foregroundLocation = hasForegroundLocation(context),
            backgroundLocation = hasBackgroundLocation(context),
            phoneState = hasPhoneState(context),
            bluetoothConnect = hasBluetoothConnect(context),
            mediaAccess = hasNotificationAccess(context),
            healthConnectAvailable = hcAvailable,
            healthConnectPermission = hcGranted,
            exactAlarm = canScheduleExactAlarms(context),
            ignoreBatteryOptimization = isIgnoringBatteryOptimizations(context)
        )
    }
}
