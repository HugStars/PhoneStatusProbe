package top.hugstars.phonestatus

import android.app.Activity
import android.app.PendingIntent
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast

/**
 * 控制中心快捷设置磁贴：点击直接打开应用，桌面图标隐藏时也可作为入口
 */
class QuickEntryTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            label = getString(R.string.app_name)
            state = Tile.STATE_INACTIVE
            icon = Icon.createWithResource(
                this@QuickEntryTileService,
                R.drawable.ic_status_notification
            )
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pendingIntent = PendingIntent.getActivity(
                this,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pendingIntent)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}

/**
 * 请求系统把「手机状态探测」添加为快捷设置磁贴
 */
object QuickTileHelper {
    /**
     * 弹出系统添加磁贴确认框；低版本提示手动添加路径
     * @param activity 宿主 Activity
     */
    fun requestAddTile(activity: Activity) {
        val app = activity.applicationContext
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Toast.makeText(
                app,
                "请在控制中心编辑中添加「${app.getString(R.string.app_name)}」磁贴",
                Toast.LENGTH_LONG
            ).show()
            return
        }
        val manager = app.getSystemService(StatusBarManager::class.java)
        if (manager == null) {
            Toast.makeText(
                app,
                "当前系统不支持自动添加，请在控制中心编辑中手动添加",
                Toast.LENGTH_LONG
            ).show()
            return
        }
        val component = ComponentName(app, QuickEntryTileService::class.java)
        val icon = Icon.createWithResource(app, R.drawable.ic_status_notification)
        manager.requestAddTileService(
            component,
            app.getString(R.string.app_name),
            icon,
            app.mainExecutor
        ) { result ->
            val message = when (result) {
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> "已添加快捷设置磁贴"
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> "快捷设置磁贴已存在"
                else -> "未添加快捷设置磁贴，可从控制中心编辑中手动添加"
            }
            Toast.makeText(app, message, Toast.LENGTH_SHORT).show()
        }
    }
}
