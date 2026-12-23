package top.hugstars.phonestatus.collect

import android.Manifest
import android.app.AlarmManager
import android.app.AppOpsManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import androidx.core.content.ContextCompat
import rikka.shizuku.Shizuku

/**
 * 当前权限与系统能力快照
 * @property shizukuRunning Shizuku 服务是否正在运行
 * @property shizukuPermission 是否已获得 Shizuku 授权
 * @property autoStartEnabled 是否允许自启动（MIUI 私有 AppOps）
 * @property autoStartSupported 当前系统是否支持检测自启动状态
 */
data class PermissionState(
    val preciseLocation: Boolean = false,
    val backgroundLocation: Boolean = false,
    val phoneState: Boolean = false,
    val bluetoothConnect: Boolean = false,
    val mediaAccess: Boolean = false,
    val shizukuRunning: Boolean = false,
    val shizukuPermission: Boolean = false,
    val exactAlarm: Boolean = false,
    val ignoreBatteryOptimization: Boolean = false,
    val autoStartEnabled: Boolean = false,
    val autoStartSupported: Boolean = false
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
     * 是否已授予精确位置权限（GPS 需要）
     * @param context 应用上下文
     * @returns 是否已授予精确定位权限
     */
    fun hasPreciseLocation(context: Context): Boolean =
        isGranted(context, Manifest.permission.ACCESS_FINE_LOCATION)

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
     * 读取 MIUI / 澎湃系统自启动权限状态
     * @param context 应用上下文
     * @returns true 允许、false 拒绝、null 当前系统不支持或读取失败
     */
    fun autoStartState(context: Context): Boolean? {
        val manufacturer = Build.MANUFACTURER ?: ""
        val brand = Build.BRAND ?: ""
        val isMiui = manufacturer.equals("Xiaomi", ignoreCase = true) ||
            brand.equals("Xiaomi", ignoreCase = true) ||
            brand.equals("Redmi", ignoreCase = true)
        if (!isMiui) return null
        val appOps = context.getSystemService(AppOpsManager::class.java) ?: return null
        return runCatching {
            val method = AppOpsManager::class.java.getMethod(
                "checkOpNoThrow",
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                String::class.java
            )
            val mode = method.invoke(
                appOps,
                OP_AUTO_START,
                Process.myUid(),
                context.packageName
            ) as Int
            when (mode) {
                AppOpsManager.MODE_ALLOWED -> true
                AppOpsManager.MODE_ERRORED -> null
                else -> false
            }
        }.getOrNull()
    }

    /**
     * Shizuku 服务是否正在运行
     * @returns 服务是否可用
     */
    fun isShizukuRunning(): Boolean =
        runCatching { Shizuku.pingBinder() }.getOrDefault(false)

    /**
     * Shizuku 服务是否正在运行且已授权
     * @returns 是否可用
     */
    fun isShizukuReady(): Boolean {
        if (!isShizukuRunning()) return false
        return runCatching {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
    }

    /**
     * 汇总当前所有权限与系统状态
     * @param context 应用上下文
     * @returns 权限快照
     */
    suspend fun snapshot(context: Context): PermissionState {
        val shizukuRunning = isShizukuRunning()
        val shizukuPermission = shizukuRunning && runCatching {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        val autoStart = autoStartState(context)
        return PermissionState(
            preciseLocation = hasPreciseLocation(context),
            backgroundLocation = hasBackgroundLocation(context),
            phoneState = hasPhoneState(context),
            bluetoothConnect = hasBluetoothConnect(context),
            mediaAccess = hasNotificationAccess(context),
            shizukuRunning = shizukuRunning,
            shizukuPermission = shizukuPermission,
            exactAlarm = canScheduleExactAlarms(context),
            ignoreBatteryOptimization = isIgnoringBatteryOptimizations(context),
            autoStartEnabled = autoStart == true,
            autoStartSupported = autoStart != null
        )
    }

    private const val OP_AUTO_START = 10008
}
