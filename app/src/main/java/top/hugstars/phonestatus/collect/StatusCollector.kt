package top.hugstars.phonestatus.collect

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.location.Location
import android.location.LocationManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.Settings
import android.telephony.TelephonyManager
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.HealthConnectFeatures
import androidx.health.connect.client.feature.ExperimentalFeatureAvailabilityApi
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import org.json.JSONObject
import top.hugstars.phonestatus.config.AppConfig
import top.hugstars.phonestatus.config.CollectItem
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/**
 * 一次采集的结果
 * @property payload 将要上传的 JSON 数据
 * @property issues 采集过程中的权限或异常提示
 * @property previews 各采集项的界面摘要
 * @property hasUploadableData 是否包含至少一个可上传字段
 */
data class CollectSnapshot(
    val payload: JSONObject,
    val issues: List<String>,
    val previews: Map<CollectItem, String>,
    val hasUploadableData: Boolean
)

/**
 * 各采集项的统一采集器
 */
object StatusCollector {
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("MM-dd HH:mm")
    private const val HEART_RATE_LOOKBACK_DAYS = 29L
    private const val HEART_RATE_HISTORY_DAYS = 365L
    private const val MEDIA_FALLBACK_TEXT_LIMIT = 40

    /** 常见视频应用包名前缀，用于区分视频与音频播放 */
    private val VIDEO_PACKAGE_PREFIXES = listOf(
        "tv.danmaku.bili",
        "com.bilibili",
        "com.ss.android.ugc.aweme",
        "com.ss.android.ugc.live",
        "com.zhiliaoapp.musically",
        "com.smile.gifmaker",
        "com.kuaishou",
        "com.tencent.qqlive",
        "com.qiyi.video",
        "com.iqiyi",
        "com.youku.phone",
        "com.hunantv.imgo",
        "com.google.android.youtube",
        "com.netflix.mediaclient",
        "air.tv.douyu.android",
        "com.huya.huyu",
        "com.tencent.weishi",
        "com.miui.video",
        "com.sohu.sohuvideo",
        "com.cmcc.cmvideo",
        "com.wondertek.mobilevideo3"
    )

    /**
     * 仅采集配置中开启的项目
     * @param context 应用上下文
     * @param config 当前配置
     * @returns 采集快照
     */
    suspend fun collect(context: Context, config: AppConfig): CollectSnapshot {
        val payload = JSONObject().apply {
            put("source", config.source)
            put("timestamp", System.currentTimeMillis())
        }
        val issues = mutableListOf<String>()
        val previews = mutableMapOf<CollectItem, String>()
        val phone = JSONObject()

        runCatching { collectPhoneBattery(context, config, phone, previews) }
            .onFailure { issues += "手机电量：${reason(it)}" }
        runCatching { collectNetwork(context, config, phone, previews) }
            .onFailure { issues += "网络：${reason(it)}" }
        runCatching { collectLocation(context, config, phone, previews, issues) }
            .onFailure { issues += "位置：${reason(it)}" }
        runCatching { collectAudio(context, config, phone, previews) }
            .onFailure { issues += "音量与勿扰：${reason(it)}" }
        if (phone.length() > 0) payload.put("phone", phone)

        runCatching { collectEarphone(context, config, payload, previews, issues) }
            .onFailure { issues += "耳机：${reason(it)}" }
        runCatching { collectMedia(context, config, payload, previews, issues) }
            .onFailure { issues += "媒体：${reason(it)}" }
        runCatching { collectWatch(context, config, payload, previews, issues) }
            .onFailure { issues += "手表：${reason(it)}" }
        runCatching { collectHeartRate(context, config, payload, previews, issues) }
            .onFailure { issues += "心率：${reason(it)}" }
        config.enabledItems.forEach { item ->
            if (previews[item].isNullOrBlank()) previews[item] = "暂无数据"
        }

        return CollectSnapshot(
            payload = payload,
            issues = issues,
            previews = previews,
            hasUploadableData = payload.length() > 2
        )
    }

    /**
     * 提取简短的异常原因，用于预览提示
     * @param error 异常
     * @returns 异常描述
     */
    private fun reason(error: Throwable): String {
        val message = error.message?.trim().orEmpty()
        return (message.ifBlank { error.javaClass.simpleName }).take(80)
    }

    /**
     * 采集手机电量、充电与温度
     */
    private fun collectPhoneBattery(
        context: Context,
        config: AppConfig,
        phone: JSONObject,
        previews: MutableMap<CollectItem, String>
    ) {
        if (CollectItem.PHONE_BATTERY !in config.enabledItems) return
        val info = readBattery(context)
        phone.put("battery", info.level)
        phone.put("charging", info.charging)
        phone.put("plugged", info.plugged)
        if (info.temperature != null) phone.put("temperature", info.temperature)
        if (info.status != null) phone.put("batteryStatus", info.status)
        val stateText = when {
            info.charging -> "充电中"
            info.status == BatteryManager.BATTERY_STATUS_FULL -> "已充满"
            else -> "未充电"
        }
        val tempText = info.temperature?.let { String.format(java.util.Locale.US, " · %.1f°C", it) } ?: ""
        previews[CollectItem.PHONE_BATTERY] = "${info.level}% · $stateText$tempText"
    }

    /**
     * 读取电池粘性广播，失败时退回 BatteryManager
     */
    private fun readBattery(context: Context): BatteryInfo {
        val manager = context.getSystemService(BatteryManager::class.java)
        var level = manager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
        var status: Int? = null
        var plugged = 0
        var temperature: Double? = null
        runCatching {
            val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(null, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                context.registerReceiver(null, filter)
            }
            if (intent != null) {
                val rawLevel = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                if (rawLevel >= 0 && scale > 0) level = (rawLevel * 100 / scale)
                val rawStatus = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                if (rawStatus >= 0) status = rawStatus
                plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
                val rawTemp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
                if (rawTemp != Int.MIN_VALUE) temperature = rawTemp / 10.0
            }
        }
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            (status == null && manager?.isCharging == true)
        val pluggedName = when (plugged) {
            BatteryManager.BATTERY_PLUGGED_AC -> "ac"
            BatteryManager.BATTERY_PLUGGED_USB -> "usb"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "wireless"
            else -> "none"
        }
        return BatteryInfo(
            level = level.coerceIn(0, 100),
            charging = charging,
            plugged = pluggedName,
            temperature = temperature,
            status = status
        )
    }

    private data class BatteryInfo(
        val level: Int,
        val charging: Boolean,
        val plugged: String,
        val temperature: Double?,
        val status: Int?
    )

    /**
     * 采集网络状态与蜂窝类型
     */
    private fun collectNetwork(
        context: Context,
        config: AppConfig,
        phone: JSONObject,
        previews: MutableMap<CollectItem, String>
    ) {
        if (CollectItem.NETWORK !in config.enabledItems) return
        val connectivity = context.getSystemService(ConnectivityManager::class.java)
        val network = connectivity?.activeNetwork
        val caps = if (network != null) connectivity.getNetworkCapabilities(network) else null
        val hasWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val hasCell = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
        val hasEthernet = caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true
        val hasVpn = caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        val validated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
        val notMetered = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) == true

        var cellularType: String? = null
        var carrier: String? = null
        if (hasCell && Permissions.hasPhoneState(context)) {
            val telephony = context.getSystemService(TelephonyManager::class.java)
            cellularType = runCatching { mapNetworkType(telephony?.dataNetworkType ?: 0) }.getOrNull()
            carrier = runCatching { telephony?.networkOperatorName }.getOrNull()?.takeIf { it.isNotBlank() }
        }

        val type = when {
            hasWifi -> "wifi"
            hasCell -> "cellular"
            hasEthernet -> "ethernet"
            else -> "none"
        }
        phone.put("network", JSONObject().apply {
            put("type", type)
            put("wifi", hasWifi)
            put("cellular", hasCell)
            put("vpn", hasVpn)
            put("validated", validated)
            put("metered", !notMetered)
            if (cellularType != null) put("cellularType", cellularType)
            if (carrier != null) put("carrier", carrier)
        })
        val typeLabel = when {
            hasWifi -> "WiFi"
            hasCell -> cellularType ?: "移动网络"
            hasEthernet -> "有线网络"
            else -> "无网络"
        }
        previews[CollectItem.NETWORK] = if (hasCell && carrier != null) "$typeLabel · $carrier" else typeLabel
    }

    private fun mapNetworkType(type: Int): String? = when (type) {
        TelephonyManager.NETWORK_TYPE_NR -> "5G"
        TelephonyManager.NETWORK_TYPE_LTE -> "4G"
        TelephonyManager.NETWORK_TYPE_IWLAN -> "VoWiFi"
        TelephonyManager.NETWORK_TYPE_HSPAP,
        TelephonyManager.NETWORK_TYPE_HSDPA,
        TelephonyManager.NETWORK_TYPE_HSUPA,
        TelephonyManager.NETWORK_TYPE_HSPA,
        TelephonyManager.NETWORK_TYPE_UMTS -> "3G"
        TelephonyManager.NETWORK_TYPE_EDGE,
        TelephonyManager.NETWORK_TYPE_GPRS -> "2G"
        else -> null
    }

    /**
     * 采集最近一次已知位置
     */
    private fun collectLocation(
        context: Context,
        config: AppConfig,
        phone: JSONObject,
        previews: MutableMap<CollectItem, String>,
        issues: MutableList<String>
    ) {
        if (CollectItem.LOCATION !in config.enabledItems) return
        if (!Permissions.hasForegroundLocation(context)) {
            issues += "位置：未授予定位权限"
            previews[CollectItem.LOCATION] = "未授予定位权限"
            return
        }
        val best = readLastLocation(context)
        phone.put("location", best?.let { loc ->
            JSONObject().apply {
                put("latitude", loc.latitude)
                put("longitude", loc.longitude)
                put("accuracy", loc.accuracy.toDouble())
                put("provider", loc.provider ?: "unknown")
                put("time", loc.time)
            }
        } ?: JSONObject.NULL)
        previews[CollectItem.LOCATION] = if (best == null) {
            "暂无已知位置"
        } else {
            String.format(
                java.util.Locale.US,
                "%.4f, %.4f · ±%.0fm",
                best.latitude,
                best.longitude,
                best.accuracy
            )
        }
    }

    private fun readLastLocation(context: Context): Location? {
        val manager = context.getSystemService(LocationManager::class.java) ?: return null
        val providers = linkedSetOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        runCatching { providers += manager.getProviders(true) }
        return providers.mapNotNull { provider ->
            runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }
    }

    /**
     * 采集音量、铃声模式与勿扰状态
     */
    private fun collectAudio(
        context: Context,
        config: AppConfig,
        phone: JSONObject,
        previews: MutableMap<CollectItem, String>
    ) {
        if (CollectItem.AUDIO !in config.enabledItems) return
        val audio = context.getSystemService(AudioManager::class.java)
        val music = audio?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
        val musicMax = audio?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 0
        val ring = audio?.getStreamVolume(AudioManager.STREAM_RING) ?: 0
        val ringMax = audio?.getStreamMaxVolume(AudioManager.STREAM_RING) ?: 0
        val alarm = audio?.getStreamVolume(AudioManager.STREAM_ALARM) ?: 0
        val alarmMax = audio?.getStreamMaxVolume(AudioManager.STREAM_ALARM) ?: 0
        val notification = audio?.getStreamVolume(AudioManager.STREAM_NOTIFICATION) ?: 0
        val notificationMax = audio?.getStreamMaxVolume(AudioManager.STREAM_NOTIFICATION) ?: 0
        val notificationMuted = audio?.isStreamMute(AudioManager.STREAM_NOTIFICATION) ?: false
        val ringerMode = when (audio?.ringerMode) {
            AudioManager.RINGER_MODE_SILENT -> "silent"
            AudioManager.RINGER_MODE_VIBRATE -> "vibrate"
            else -> "normal"
        }
        val zenMode = runCatching {
            Settings.Global.getInt(context.contentResolver, "zen_mode", 0)
        }.getOrDefault(0)
        val vibrateWhenRinging = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.VIBRATE_WHEN_RINGING, 0) == 1
        }.getOrDefault(false)
        val hapticFeedback = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, 0) == 1
        }.getOrDefault(false)

        phone.put("audio", JSONObject().apply {
            put("musicVolume", music)
            put("musicMax", musicMax)
            put("ringVolume", ring)
            put("ringMax", ringMax)
            put("alarmVolume", alarm)
            put("alarmMax", alarmMax)
            put("notificationVolume", notification)
            put("notificationMax", notificationMax)
            put("notificationMuted", notificationMuted)
            put("ringerMode", ringerMode)
            put("vibrateWhenRinging", vibrateWhenRinging)
            put("hapticFeedback", hapticFeedback)
            put("dnd", zenMode != 0)
            put("zenMode", zenMode)
        })
        val ringerLabel = when (ringerMode) {
            "silent" -> "静音"
            "vibrate" -> "震动"
            else -> "响铃"
        }
        previews[CollectItem.AUDIO] =
            "媒体 $music/$musicMax · $ringerLabel · 勿扰${if (zenMode != 0) "开" else "关"}"
    }

    /**
     * 采集已连接耳机的名称与电量（电量取决于系统是否暴露）
     */
    private fun collectEarphone(
        context: Context,
        config: AppConfig,
        payload: JSONObject,
        previews: MutableMap<CollectItem, String>,
        issues: MutableList<String>
    ) {
        if (CollectItem.EARPHONE !in config.enabledItems) return
        if (!Permissions.hasBluetoothConnect(context)) {
            issues += "耳机：未授予蓝牙连接权限"
            previews[CollectItem.EARPHONE] = "缺少蓝牙权限"
            return
        }
        val outcome = readEarphone(context)
        if (!outcome.ok) {
            issues += "耳机：${outcome.error ?: "读取失败"}"
            previews[CollectItem.EARPHONE] = outcome.error ?: "读取失败"
            return
        }
        val value = outcome.value
        if (value == null) {
            payload.put("earphone", JSONObject.NULL)
            previews[CollectItem.EARPHONE] = "未连接耳机"
            return
        }
        payload.put("earphone", value)
        val battery = value.optInt("battery", -1)
        previews[CollectItem.EARPHONE] = when {
            battery in 0..100 -> "${value.optString("name")} · $battery%"
            else -> "${value.optString("name")} · 电量未知"
        }
    }

    private data class JsonOutcome(val ok: Boolean, val value: JSONObject? = null, val error: String? = null)

    @SuppressLint("MissingPermission", "PrivateApi")
    private fun readEarphone(context: Context): JsonOutcome {
        val manager = context.getSystemService(BluetoothManager::class.java)
        val adapter = manager.adapter ?: return JsonOutcome(false, error = "蓝牙不可用")
        if (!adapter.isEnabled) return JsonOutcome(true, null)
        val devices = linkedSetOf<BluetoothDevice>()
        runCatching { manager.getConnectedDevices(BluetoothProfile.A2DP) }
            .onSuccess { devices += it }
        runCatching { manager.getConnectedDevices(BluetoothProfile.HEADSET) }
            .onSuccess { devices += it }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { manager.getConnectedDevices(BluetoothProfile.LE_AUDIO) }
                .onSuccess { devices += it }
        }
        if (devices.isEmpty()) {
            val audioOutputs = readBluetoothAudioOutputs(context)
            if (audioOutputs.isNotEmpty()) {
                val output = audioOutputs.first()
                val address = runCatching { output.address }.getOrNull()
                val productName = runCatching { output.productName?.toString() }.getOrNull()
                    ?.trim()
                    .orEmpty()
                val bonded = runCatching { adapter.bondedDevices.orEmpty() }.getOrDefault(emptyList())
                val matched = bonded.firstOrNull { device ->
                    address != null && runCatching { device.address.equals(address, true) }
                        .getOrDefault(false)
                } ?: bonded.firstOrNull { device ->
                    productName.isNotBlank() && deviceName(device) == productName
                }
                val name = matched?.let { deviceName(it) }
                    ?: productName.ifBlank { "蓝牙耳机" }
                val battery = matched?.let { readBluetoothBattery(it) }
                return JsonOutcome(true, JSONObject().apply {
                    put("name", name)
                    put("connected", true)
                    if (battery != null) put("battery", battery)
                })
            }
        }
        val device = devices.firstOrNull() ?: return JsonOutcome(true, null)
        val name = deviceName(device).ifBlank { "未知耳机" }
        val battery = readBluetoothBattery(device)
        return JsonOutcome(
            true,
            JSONObject().apply {
                put("name", name)
                put("connected", true)
                if (battery != null) put("battery", battery)
            }
        )
    }

    /**
     * 读取系统当前激活的蓝牙音频输出设备（A2DP / SCO / LE Audio）
     * @param context 应用上下文
     * @returns 蓝牙音频输出设备列表，优先返回媒体音频设备
     */
    private fun readBluetoothAudioOutputs(context: Context): List<AudioDeviceInfo> {
        val audio = context.getSystemService(AudioManager::class.java) ?: return emptyList()
        val types = setOf(
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
            AudioDeviceInfo.TYPE_BLE_HEADSET,
            AudioDeviceInfo.TYPE_BLE_SPEAKER,
            AudioDeviceInfo.TYPE_BLE_BROADCAST,
            AudioDeviceInfo.TYPE_HEARING_AID
        )
        val outputs = runCatching {
            audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList()
        }.getOrDefault(emptyList())
        return outputs.filter { it.isSink && it.type in types }.sortedBy { device ->
            when (device.type) {
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                AudioDeviceInfo.TYPE_BLE_HEADSET,
                AudioDeviceInfo.TYPE_BLE_SPEAKER -> 0
                else -> 1
            }
        }
    }

    /**
     * 读取蓝牙设备显示名称
     * @param device 蓝牙设备
     * @returns 名称，读取失败返回空串
     */
    @SuppressLint("MissingPermission")
    private fun deviceName(device: BluetoothDevice): String {
        val alias = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) device.alias else null
        }.getOrNull()
        if (!alias.isNullOrBlank()) return alias
        return runCatching { device.name }.getOrNull()?.takeIf { it.isNotBlank() }.orEmpty()
    }

    @SuppressLint("PrivateApi")
    private fun readBluetoothBattery(device: BluetoothDevice): Int? {
        val methodNames = listOf("getBatteryLevel", "getBatteryLevelSync")
        for (name in methodNames) {
            val value = runCatching {
                val method = BluetoothDevice::class.java.getDeclaredMethod(name)
                method.isAccessible = true
                method.invoke(device) as? Int
            }.getOrNull()
            if (value != null && value in 0..100) return value
        }
        return null
    }

    /**
     * 采集当前活跃媒体会话
     */
    private fun collectMedia(
        context: Context,
        config: AppConfig,
        payload: JSONObject,
        previews: MutableMap<CollectItem, String>,
        issues: MutableList<String>
    ) {
        if (CollectItem.MEDIA !in config.enabledItems) return
        if (!Permissions.hasNotificationAccess(context)) {
            issues += "媒体：未开启通知使用权"
            previews[CollectItem.MEDIA] = "未开启通知使用权"
            return
        }
        val outcome = readMedia(context)
        if (!outcome.ok) {
            issues += "媒体：${outcome.error ?: "读取失败"}"
            previews[CollectItem.MEDIA] = outcome.error ?: "读取失败"
            return
        }
        val value = outcome.value
        if (value == null) {
            payload.put("media", JSONObject.NULL)
            previews[CollectItem.MEDIA] = "暂无播放信息"
            return
        }
        payload.put("media", value)
        val artist = value.optString("artist")
        val state = if (value.optBoolean("playing")) "播放中" else "已暂停"
        val typeLabel = if (value.optString("type") == "video") "视频" else "音频"
        previews[CollectItem.MEDIA] = buildString {
            append(value.optString("title"))
            if (artist.isNotBlank()) append(" - ").append(artist)
            append(" · ").append(typeLabel).append(" · ").append(state)
        }
    }

    private fun readMedia(context: Context): JsonOutcome {
        val manager = context.getSystemService(MediaSessionManager::class.java)
            ?: return JsonOutcome(false, error = "媒体会话服务不可用")
        val component = ComponentName(context, MediaNotificationListener::class.java)
        val controllers = try {
            manager.getActiveSessions(component)
        } catch (e: SecurityException) {
            return JsonOutcome(false, error = "通知使用权不可用")
        } catch (e: Exception) {
            return JsonOutcome(false, error = e.message ?: "读取失败")
        }
        val candidates = controllers.mapNotNull { parseMedia(controller = it) }
        if (candidates.isEmpty()) return JsonOutcome(true, null)
        val best = candidates.sortedWith(
            compareBy<MediaCandidate> { if (it.playing) 0 else 1 }
                .thenBy { if (it.state == PlaybackState.STATE_STOPPED) 1 else 0 }
        ).first()
        return JsonOutcome(true, best.json)
    }

    private data class MediaCandidate(val playing: Boolean, val state: Int, val json: JSONObject)

    private fun parseMedia(controller: MediaController): MediaCandidate? {
        val metadata = controller.metadata ?: return null
        val rawTitle = metadata.getString(MediaMetadata.METADATA_KEY_TITLE)?.trim().orEmpty()
        val artist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: ""
        val album = metadata.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: ""
        val displayTitle = metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?.trim()
            .orEmpty()
        val notification = MediaNotificationCache.get(controller.packageName)
        val notificationTitle = notification?.title?.trim().orEmpty()
        val title = resolveMediaTitle(
            rawTitle = rawTitle,
            displayTitle = displayTitle,
            notificationTitle = notificationTitle
        )
        if (title.isEmpty()) return null
        val resolvedArtist = artist.trim().ifBlank {
            notification?.text?.takeIf { it.length <= MEDIA_FALLBACK_TEXT_LIMIT }?.trim().orEmpty()
        }
        val mediaType = classifyMediaType(controller.packageName, metadata)
        val state = controller.playbackState?.state ?: PlaybackState.STATE_NONE
        val playing = state == PlaybackState.STATE_PLAYING
        val stateName = when (state) {
            PlaybackState.STATE_PLAYING -> "playing"
            PlaybackState.STATE_PAUSED -> "paused"
            PlaybackState.STATE_BUFFERING -> "buffering"
            PlaybackState.STATE_STOPPED -> "stopped"
            else -> "none"
        }
        val json = JSONObject().apply {
            put("title", title)
            put("artist", resolvedArtist)
            put("album", album)
            put("playing", playing)
            put("state", stateName)
            put("type", mediaType)
            put("package", controller.packageName)
        }
        return MediaCandidate(playing, state, json)
    }

    /**
     * 选择最可信的媒体标题：优先 DisplayTitle 与通知标题，回退到 MediaSession 原始标题
     * @param rawTitle MediaSession 标题
     * @param displayTitle MediaSession 展示标题
     * @param notificationTitle 媒体通知标题
     * @returns 最终标题
     */
    private fun resolveMediaTitle(
        rawTitle: String,
        displayTitle: String,
        notificationTitle: String
    ): String {
        if (displayTitle.isNotBlank() && displayTitle != rawTitle) return displayTitle
        if (notificationTitle.isNotBlank() && notificationTitle != rawTitle) {
            return notificationTitle
        }
        if (displayTitle.isNotBlank()) return displayTitle
        if (rawTitle.isNotBlank()) return rawTitle
        return notificationTitle
    }

    /**
     * 根据包名与元数据推断音频或视频
     * @param packageName 应用包名
     * @param metadata 媒体元数据
     * @returns audio 或 video
     */
    private fun classifyMediaType(packageName: String, metadata: MediaMetadata): String {
        val pkg = packageName.lowercase()
        if (VIDEO_PACKAGE_PREFIXES.any { pkg.startsWith(it) }) return "video"
        val keys = metadata.keySet()
        if (keys.any { it.contains("video", ignoreCase = true) }) return "video"
        return "audio"
    }

    /**
     * 从小米运动健康本地 ContentProvider 读取手表电量
     */
    private fun collectWatch(
        context: Context,
        config: AppConfig,
        payload: JSONObject,
        previews: MutableMap<CollectItem, String>,
        issues: MutableList<String>
    ) {
        if (CollectItem.WATCH !in config.enabledItems) return
        val outcome = readWatch(context)
        if (!outcome.ok) {
            issues += "手表：${outcome.error ?: "读取失败"}"
            previews[CollectItem.WATCH] = outcome.error ?: "读取失败"
            return
        }
        val value = outcome.value
        if (value == null) {
            payload.put("watch", JSONObject.NULL)
            previews[CollectItem.WATCH] = "未读取到手表信息"
            return
        }
        payload.put("watch", value)
        previews[CollectItem.WATCH] = "${value.optString("name")} · ${value.optInt("battery")}%"
    }

    private fun readWatch(context: Context): JsonOutcome {
        val uri = Uri.parse("content://com.mi.health.provider.device/status")
        val cursor = try {
            context.contentResolver.query(
                uri,
                arrayOf("device_name", "device_battery"),
                null,
                null,
                null
            )
        } catch (e: Exception) {
            return JsonOutcome(false, error = e.message ?: "读取失败")
        }
        cursor?.use {
            if (!it.moveToFirst()) return JsonOutcome(true, null)
            val nameIndex = it.getColumnIndex("device_name")
            val batteryIndex = it.getColumnIndex("device_battery")
            val name = if (nameIndex >= 0) it.getString(nameIndex) ?: "手表" else "手表"
            val battery = if (batteryIndex >= 0) it.getInt(batteryIndex) else -1
            if (battery !in 0..100) return JsonOutcome(true, null)
            return JsonOutcome(true, JSONObject().apply {
                put("name", name)
                put("battery", battery)
            })
        }
        return JsonOutcome(true, null)
    }

    /**
     * 从 Health Connect 读取近 30 天最新心率，兼容后台定时采集
     */
    @OptIn(ExperimentalFeatureAvailabilityApi::class)
    private suspend fun collectHeartRate(
        context: Context,
        config: AppConfig,
        payload: JSONObject,
        previews: MutableMap<CollectItem, String>,
        issues: MutableList<String>
    ) {
        if (CollectItem.HEART_RATE !in config.enabledItems) return
        val available = runCatching {
            HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE
        }.getOrDefault(false)
        if (!available) {
            issues += "心率：Health Connect 不可用"
            previews[CollectItem.HEART_RATE] = "Health Connect 不可用"
            payload.put("heart_rate", JSONObject.NULL)
            return
        }
        val client = runCatching { HealthConnectClient.getOrCreate(context) }.getOrNull()
        if (client == null) {
            issues += "心率：Health Connect 初始化失败"
            previews[CollectItem.HEART_RATE] = "Health Connect 不可用"
            payload.put("heart_rate", JSONObject.NULL)
            return
        }
        val permissions = runCatching {
            client.permissionController.getGrantedPermissions()
        }.getOrElse { error ->
            issues += "心率：读取权限状态失败（${reason(error)}）"
            previews[CollectItem.HEART_RATE] = "读取权限失败"
            payload.put("heart_rate", JSONObject.NULL)
            return
        }
        val readPermission = HealthPermission.getReadPermission(HeartRateRecord::class)
        val restingPermission = HealthPermission.getReadPermission(RestingHeartRateRecord::class)
        val readGranted = permissions.contains(readPermission)
        val restingGranted = permissions.contains(restingPermission)
        if (!readGranted && !restingGranted) {
            issues += "心率：未授权 Health Connect 读取权限"
            previews[CollectItem.HEART_RATE] = "未授权读取心率"
            payload.put("heart_rate", JSONObject.NULL)
            return
        }
        val backgroundSupported = runCatching {
            client.features.getFeatureStatus(
                HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_IN_BACKGROUND
            ) == HealthConnectFeatures.FEATURE_STATUS_AVAILABLE
        }.getOrDefault(false)
        val backgroundGranted = !backgroundSupported ||
            permissions.contains(HealthPermission.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND)
        if (!backgroundGranted) {
            issues += "心率：缺少后台读取权限，请在权限中心重新授权"
        }

        val historyGranted = permissions.contains(
            HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY
        )
        val lookbackDays = if (historyGranted) HEART_RATE_HISTORY_DAYS else HEART_RATE_LOOKBACK_DAYS
        val end = Instant.now()
        val start = end.minus(lookbackDays, ChronoUnit.DAYS)
        var latestTime: Instant? = null
        var latestBpm: Long? = null
        var readError: Throwable? = null
        if (readGranted) {
            runCatching {
                client.readRecords(
                    ReadRecordsRequest(
                        recordType = HeartRateRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(start, end),
                        ascendingOrder = false,
                        pageSize = 20
                    )
                )
            }.onSuccess { response ->
                val latest = response.records.flatMap { it.samples }.maxByOrNull { it.time }
                if (latest != null) {
                    latestTime = latest.time
                    latestBpm = latest.beatsPerMinute
                }
            }.onFailure { readError = it }
        }
        if (latestTime == null && restingGranted) {
            runCatching {
                client.readRecords(
                    ReadRecordsRequest(
                        recordType = RestingHeartRateRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(start, end),
                        ascendingOrder = false,
                        pageSize = 20
                    )
                )
            }.onSuccess { response ->
                val latest = response.records.maxByOrNull { it.time }
                if (latest != null) {
                    latestTime = latest.time
                    latestBpm = latest.beatsPerMinute
                }
            }.onFailure { if (readError == null) readError = it }
        }
        val time = latestTime
        val bpm = latestBpm
        val error = readError
        if (time == null || bpm == null) {
            payload.put("heart_rate", JSONObject.NULL)
            if (error != null) {
                issues += "心率：读取 Health Connect 失败（${reason(error)}）"
                previews[CollectItem.HEART_RATE] = if (!backgroundGranted) "缺少后台权限" else "读取失败"
            } else {
                issues += "心率：暂无 Health Connect 记录，请检查小米运动健康是否开启同步"
                previews[CollectItem.HEART_RATE] = "暂无心率记录"
            }
            return
        }
        val timeMs = time.toEpochMilli()
        payload.put("heart_rate", JSONObject().apply {
            put("bpm", bpm)
            put("time", timeMs)
        })
        val ageMs = (System.currentTimeMillis() - timeMs).coerceAtLeast(0L)
        val timeText = if (ageMs > 24L * 60L * 60L * 1000L) {
            dateTimeFormatter.withZone(ZoneId.systemDefault()).format(time)
        } else {
            timeFormatter.withZone(ZoneId.systemDefault()).format(time)
        }
        previews[CollectItem.HEART_RATE] = "$bpm bpm · $timeText"
    }
}
