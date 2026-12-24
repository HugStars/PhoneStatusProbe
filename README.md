# PhoneStatusProbe（手机状态探测）

<p align="left">
  <img src="docs/icon.png" width="96" height="96" alt="手机状态探测图标" />
</p>

PhoneStatusProbe 是一个轻量的 Android 状态采集与上传应用：按需读取本机状态，只上传已开启的采集项，并发送到你自行配置的上传接口。

- 源码仓库：<https://github.com/HugStars/PhoneStatusProbe>
- 最新版下载：<https://worker.hugstars.top/file/phonestatus/latest>
- 指定版本示例：<https://worker.hugstars.top/file/PhoneStatusProbe-v1.0.0.apk>
- GitHub Releases：<https://github.com/HugStars/PhoneStatusProbe/releases>
- 更新检查接口：<https://worker.hugstars.top/api/phonestatus/update>

默认不依赖云端服务，不集成广告、统计或推送 SDK，不使用 Root，仅支持 Android 10+（arm64）。

## 功能

- **7 个可独立开关的采集项**：手机电量、网络状态、位置信息、音量与勿扰、耳机状态、媒体播放、手表电量；关闭的采集项不采集、不上传。
- **自定义上传与定时采集**：上传地址、来源标识、超时时间、1~1440 分钟间隔均可配置，使用系统闹钟后台唤醒。
- **手动上传与预览刷新**：支持立即采集上传；状态页可只刷新预览而不上传。
- **静默时段**：支持全局和单采集项规则，按周几、法定工作日、法定节假日及跨午夜时间段生效；内置 2025–2027 年放假调休日历（需按年更新）。
- **锁屏后仅上传一次**：息屏期间只执行一次定时上传，后续触发暂停并写入「锁屏暂停」唤醒记录；解锁后按上次上传时间重建闹钟，超过间隔时立即补传一次「解锁恢复」。
- **后台稳定性**：开机/应用更新/回到前台/解锁时自动检查并补建闹钟；支持精确闹钟、电池优化引导、自启动管理跳转。
- **权限中心**：按采集项引导授权精确位置、后台定位、电话状态、蓝牙连接、通知使用权、精确闹钟、忽略电池优化和自启动状态。
- **日志与运行信息**：上传日志、成功/失败统计、请求/响应详情；运行信息页展示内存、存储、下次唤醒和最近 30 条唤醒记录，每秒自动刷新资源占用。
- **版本更新检测**：设置 → 关于 → 刷新按钮检查更新，支持接口返回 JSON、GitHub Releases API 或纯文本版本号。
- **界面与快捷入口**：WashUI 风格 Compose UI，亮色/暗色/跟随系统主题；支持隐藏桌面图标、隐藏最近任务及快捷设置磁贴入口。
- **小体积**：无 XML 布局、无 PNG 图标、无 GMS、无第三方网络库，使用 R8 与资源压缩，仅 arm64。

## 采集项与权限

| 采集项 | 采集内容 | 权限 / 来源 |
| --- | --- | --- |
| 手机电量 | 电量、充电状态、插头类型、电池温度；充电中提供估算功率与电流/电压 | Android BatteryManager |
| 网络状态 | WiFi / 蜂窝 / 有线、5G/4G、运营商、计费状态 | ConnectivityManager、TelephonyManager；`READ_PHONE_STATE` |
| 位置信息 | 经纬度、精度、来源（GPS / 网络定位）、时间 | LocationManager；精确位置权限、后台定位权限 |
| 音量与勿扰 | 媒体/铃声/闹钟/通知音量、铃声模式、震动、勿扰 | AudioManager / Settings |
| 耳机状态 | 已连接蓝牙耳机名称与电量（系统支持时） | AudioManager、BluetoothDevice；`BLUETOOTH_CONNECT` |
| 媒体播放 | 标题、歌手、专辑、播放状态、音频/视频类型、包名 | MediaSessionManager、NotificationListenerService；通知使用权 |
| 手表电量 | 设备名、电量 | 本机小米运动健康 `content://com.mi.health.provider.device/status` |

> 采集项需权限齐全后才能在首页开启；权限不足时点击开关只触发授权引导。

## 上传数据

- 请求：`POST`，`Content-Type: application/json; charset=utf-8`
- 字段按开启的采集项动态出现；开启但当前无数据时可发送 `null` 便于服务端清理旧状态。
- 充电功率为电池侧估算值，非充电时不上报；媒体 `type` 由包名与元数据推断。

```json
{
  "source": "phone",
  "timestamp": 1767225600000,
  "phone": {
    "battery": 76,
    "charging": true,
    "plugged": "usb",
    "temperature": 32.5,
    "batteryStatus": 2,
    "network": {
      "type": "cellular",
      "wifi": false,
      "cellular": true,
      "vpn": false,
      "validated": true,
      "metered": true,
      "cellularType": "5G",
      "carrier": "示例运营商"
    },
    "location": {
      "latitude": 12.3456,
      "longitude": 78.9012,
      "accuracy": 30.0,
      "provider": "network",
      "time": 1767225599000
    },
    "audio": {
      "musicVolume": 40,
      "musicMax": 150,
      "ringVolume": 10,
      "ringMax": 15,
      "alarmVolume": 8,
      "alarmMax": 15,
      "notificationMuted": false,
      "ringerMode": "normal",
      "vibrateWhenRinging": true,
      "hapticFeedback": true,
      "dnd": false,
      "zenMode": 0
    }
  },
  "earphone": {
    "name": "示例蓝牙耳机",
    "connected": true,
    "battery": 65
  },
  "media": {
    "title": "示例歌曲",
    "artist": "示例歌手",
    "album": "示例专辑",
    "playing": true,
    "state": "playing",
    "type": "audio",
    "package": "com.example.music"
  },
  "watch": {
    "name": "示例智能手表",
    "battery": 80
  }
}
```

- 充电中 `phone` 额外包含 `chargingPowerW`、`chargingCurrentMa`、`chargingVoltageMv`。
- 与 HugStars Worker `/api/status_callback` 配合时，可用 `/api/my_status` 统一读取状态；Worker 不直接暴露定位等敏感字段。

## 版本更新检测

更新检查地址已配置在 `config/UpdateConfig.kt`：

```kotlin
object UpdateConfig {
    const val UPDATE_CHECK_URL = "https://worker.hugstars.top/api/phonestatus/update"
    const val UPDATE_DOWNLOAD_URL = "" // 留空时使用接口返回的下载地址
}
```

- App 以 `GET` 请求更新接口（10 秒超时），按数字版本号比较；发现新版本后在系统浏览器打开下载地址。
- 固定下载地址 `UPDATE_DOWNLOAD_URL` 非空时优先于接口返回的地址。
- 接口响应支持自定义 JSON、`data` / `release` / `latest` 包裹、GitHub Releases API 与纯文本版本号；常用字段为 `version`、`downloadUrl`、`notes`。

## 后台运行说明

- 自动采集通过 `AlarmManager` 调度；有精确闹钟权限时使用 `setExactAndAllowWhileIdle`，否则退回 `setAndAllowWhileIdle`，Doze 下可能延后。
- 开机、应用更新、回到前台或解锁时都会检查闹钟是否缺失/过期并自动补建；不需要常驻前台服务。
- 建议在权限中心开启「精确闹钟」和「忽略电池优化」，并为 MIUI 等系统允许自启动。
- 定时上传在锁屏/Doze 下首次超时会等待 1.5 秒重试一次，执行期间持有最长 60 秒的短时唤醒锁。
- 静默时段全局规则与单项规则叠加：定时采集跳过静默项；全部启用项静默时跳过本次上传且不写上传日志；手动上传不受限制。
- 撤销权限后返回 App 会自动关闭对应采集项；重新开启前需重新授权。
- 媒体标题被蓝牙歌词替换时，会回退使用通知标题或 MediaSession DisplayTitle。

## 构建

环境：JDK 17、Android SDK（platform 35、build-tools 35+）、Gradle Wrapper 8.6（仓库自带）。

创建 `local.properties`（已忽略）：

```properties
sdk.dir=D\:\\Android\\SDK

# 可选：release 签名
RELEASE_STORE_FILE=signing/phonestatus.jks
RELEASE_STORE_PASSWORD=你的密码
RELEASE_KEY_ALIAS=phonestatus
RELEASE_KEY_PASSWORD=你的密码
```

构建：

```bash
./gradlew :app:assembleRelease
```

产物：`app/build/outputs/apk/release/app-release.apk`。

## 项目结构

```text
app/src/main/java/top/hugstars/phonestatus/
├── PhoneStatusApp.kt           # Application 与 AppGraph 单例
├── MainActivity.kt             # 单 Activity Compose 入口、权限引导
├── StatusViewModel.kt          # 配置、预览、上传与日志状态
├── StatusUploadManager.kt      # 采集 → 上传 → 记录日志
├── QuickEntryTileService.kt    # 快捷设置磁贴
├── LauncherIconManager.kt      # 桌面图标别名启停
├── config/                     # 配置模型、静默规则、工作日历、更新配置
├── collect/                    # 7 类采集器、权限检查、电量估算
├── data/                       # 上传日志、运行信息、唤醒记录持久化
├── net/                        # HTTP 上传、版本更新检测
├── work/                       # AlarmManager 调度、锁屏门控、广播接收器
└── ui/                         # WashUI 主题、组件与各页面
```

许可证全文位于 `app/src/main/assets/licenses/`；应用图标源文件位于 `docs/`。

## 开源协议

本项目采用 **MITNC-1.0（MIT + NO CLAUDE License）**，不是普通 MIT。完整条款见 [`LICENSE`](LICENSE)，也可在 App 内「设置 → 关于 → 开源许可证」查看全文及第三方组件许可（AndroidX / Jetpack Compose、Kotlin、Material Icons）。

## 隐私与免责声明

- 上传地址完全由用户配置，应用不会向预设云端发送数据。
- 应用仅在本机读取系统状态及小米运动健康本地 `DeviceProvider` 数据；`DeviceProvider` 为非官方接口，后续版本可能失效，不影响其他采集项。
- 本项目为个人自托管工具，与小米 / Redmi / 小米运动健康官方无关。
- 软件按「现状」提供，不附带任何明示或暗示担保，使用风险由使用者自行承担。
