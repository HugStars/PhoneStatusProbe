# PhoneStatusProbe（手机状态探测）

<p align="left">
  <img src="docs/icon.png" width="96" height="96" alt="手机状态探测 icon" />
</p>

手机状态探测（项目名 PhoneStatusProbe）是一个轻量的 Android 本地状态采集与上传 App，面向 HugStars 个人状态面板及类似的自托管场景。

它只做三件事：**按需采集本机状态、只上传开启的项目、把结果发送到你自己配置的接口**。
默认不依赖任何云端服务，不集成广告 / 统计 / 推送 SDK，不使用 Shizuku 或 Root。

## 特性

- **8 个可独立开关的采集项**：关闭后不采集、不包含在上传数据中
  - 手机电量、充电状态、电池温度
  - 网络状态（WiFi / 移动网络 / 5G / 运营商）
  - 位置信息（最近一次已知位置，低功耗）
  - 音量、铃声模式、震动、勿扰
  - 耳机名称与电量（系统暴露时）
  - 媒体播放（标题、歌手、专辑、播放 / 暂停）
  - 手表电量（读取本机小米运动健康 Provider）
  - 心率（读取本机 Health Connect 最新记录）
- **上传接口可配置**：完整 URL 可改，适配任意自建服务
- **定时上传间隔可配置**：1~1440 分钟，使用系统闹钟后台唤醒
- **立即上传**：手动触发一次采集与上传
- **统计与日志**：总次数、成功、失败、成功率、上次耗时 / 状态码、请求 JSON 与响应内容
- **权限中心**：按采集项提示并引导开启运行时权限、通知使用权、Health Connect、精确闹钟、后台定位、电池优化
- **最近任务隐藏开关**
- **桌面图标隐藏开关**：通过 `LauncherAlias` 启用/禁用桌面图标，带二次确认与恢复提示
- **现代 Compose UI**：自定义配色、玻璃感卡片、深色 / 浅色主题、矢量自适应图标
- **小体积、低占用**：无 XML 布局、无 PNG 图标、无 GMS、无第三方网络库、R8 + 资源压缩、仅 arm64

## 界面与图标

- 使用 Jetpack Compose + Material 3 自定义设计系统
- 自适应图标位于 `app/src/main/res/drawable/ic_launcher_*.xml`
- 图标预览：[`docs/icon.png`](docs/icon.png) / [`docs/icon.svg`](docs/icon.svg)（应用图标：深蓝渐变底 + 白色 H 字母 + 青色心电脉冲 + 状态点）

## 采集项与权限

| 采集项 | 采集内容 | 数据来源 | 所需权限 |
| --- | --- | --- | --- |
| 手机电量 | 电量、充电中、充电类型、温度 | Android BatteryManager | 无 |
| 网络状态 | 网络类型、WiFi / 蜂窝、5G/4G、运营商 | ConnectivityManager / TelephonyManager | `READ_PHONE_STATE`（识别蜂窝制式与运营商） |
| 位置信息 | 经纬度、精度、来源、时间 | LocationManager 最近已知位置 | 精确/粗略定位；后台定时需 `ACCESS_BACKGROUND_LOCATION` |
| 音量与勿扰 | 各音频流音量、静音、铃声模式、震动、勿扰 | AudioManager / Settings | 无 |
| 耳机状态 | 已连接耳机名称、电量（系统支持时） | BluetoothManager | `BLUETOOTH_CONNECT` |
| 媒体播放 | 歌名、歌手、专辑、播放/暂停、应用包名 | MediaSessionManager | 通知使用权（`NotificationListenerService`） |
| 手表电量 | 设备名、电量 | 本机小米运动健康 `content://com.mi.health.provider.device/status` | 无（需安装并登录小米运动健康） |
| 心率 | 最近 24 小时最新心率、时间 | Android Health Connect | Health Connect `READ_HEART_RATE` 授权 |

> 只有对应采集项开启时才会申请 / 使用相关权限；关闭的采集项不采集、也不会出现在上传 JSON 中。

## 上传格式

- 方法：`POST`
- Content-Type：`application/json; charset=utf-8`
- 请求体字段**按开启的采集项动态出现**；关闭的项目不出现；开启但当前无设备/无数据的顶层项会发送 `null`（例如 `"media": null`、`"earphone": null`、`"watch": null`、`"heart_rate": null`），方便服务端清理旧状态。

完整示例：

```json
{
  "source": "phone",
  "timestamp": 1797922085000,
  "phone": {
    "battery": 84,
    "charging": true,
    "plugged": "usb",
    "temperature": 31.9,
    "batteryStatus": 2,
    "network": {
      "type": "cellular",
      "wifi": false,
      "cellular": true,
      "vpn": false,
      "validated": true,
      "metered": true,
      "cellularType": "5G",
      "carrier": "中国电信"
    },
    "location": {
      "latitude": 32.0767,
      "longitude": 118.7628,
      "accuracy": 35.0,
      "provider": "network",
      "time": 1797922080000
    },
    "audio": {
      "musicVolume": 38,
      "musicMax": 150,
      "ringVolume": 9,
      "ringMax": 15,
      "alarmVolume": 8,
      "alarmMax": 15,
      "notificationVolume": 0,
      "notificationMax": 15,
      "notificationMuted": true,
      "ringerMode": "vibrate",
      "vibrateWhenRinging": true,
      "hapticFeedback": false,
      "dnd": false,
      "zenMode": 0
    }
  },
  "earphone": {
    "name": "Redmi Buds 3 青春版",
    "connected": true,
    "battery": 10
  },
  "media": {
    "title": "可有故人踏雪归",
    "artist": "曲墨",
    "album": "",
    "playing": true,
    "state": "playing",
    "package": "com.netease.cloudmusic"
  },
  "watch": {
    "name": "REDMI Watch 5 eSIM",
    "battery": 71
  },
  "heart_rate": {
    "bpm": 80,
    "time": 1797921600000
  }
}
```

说明：

- `phone` 下各子字段仅在对应采集项开启且采集成功时出现；如果四项手机类采集全部关闭，则不会上传 `phone` 字段。
- 与 HugStars Worker 的 `/api/status_callback` 配合时，`source=phone`、`earphone`、`media`、`phone`、`watch`、`heart_rate` 与 `/api/my_status` 的键设计保持一致；服务端需将 `phone` / `watch` / `heart_rate` 写入 `HS_PhoneStatus` / `HS_WatchStatus` / `HS_HeartRate`。

## 后台运行说明

- 自动采集通过 `AlarmManager` 调度，间隔可设为 1~1440 分钟；默认关闭自动采集，配置好上传地址后手动开启。
- 有精确闹钟权限时使用 `setExactAndAllowWhileIdle`；未授权时退回 `setAndAllowWhileIdle`，在系统深度省电（Doze）下可能被延后。
- 开机或应用升级后会通过 `BOOT_COMPLETED` / `MY_PACKAGE_REPLACED` 恢复调度。
- 不使用常驻前台服务，不常驻通知；进程可在后台被回收，到点由闹钟唤醒完成一次采集上传。
- 建议在权限中心开启「精确闹钟」和「忽略电池优化」，并在系统设置允许自启动（部分国产 ROM 需要）。

## 隐藏桌面图标

设置 → 运行方式 → 「隐藏桌面图标」：

- 关闭 `LauncherAlias` 后桌面启动器中的图标会消失
- 恢复入口：系统设置 → 应用 → 手机状态探测 → 打开（`MainActivity` 保留了 `CATEGORY_INFO`）
- 如果同时开启了「在最近任务中隐藏」，仍然可以通过系统设置里的应用详情页进入并恢复
- 也可以通过 adb 恢复：

```bash
adb shell pm enable top.hugstars.phonestatus/.LauncherAlias
```

## 构建

环境要求：

- JDK 17
- Android SDK（platform 35、build-tools 35+）
- Gradle Wrapper 8.6（仓库已包含）

配置 `local.properties`（该文件已被 `.gitignore` 忽略）：

```properties
sdk.dir=D\:\\Android\\SDK

# 可选：release 签名配置；不配置时 assembleRelease 产出未签名包
RELEASE_STORE_FILE=signing/phonestatus.jks
RELEASE_STORE_PASSWORD=你的密码
RELEASE_KEY_ALIAS=phonestatus
RELEASE_KEY_PASSWORD=你的密码
```

构建：

```bash
./gradlew :app:assembleRelease
```

产物位于：

```text
app/build/outputs/apk/release/app-release.apk
```

本仓库本地构建了一份可直接安装的副本：`dist/PhoneStatusProbe-v1.0.0.apk`。

## 项目结构

```text
app/src/main/java/top/hugstars/phonestatus/
├── PhoneStatusApp.kt              # Application + AppGraph 单例容器
├── MainActivity.kt              # 单 Activity + Compose 入口 + 权限跳转
├── StatusViewModel.kt           # 配置、预览、上传、日志状态
├── StatusUploadManager.kt       # 采集 -> 上传 -> 日志协调
├── config/
│   ├── AppConfig.kt             # 采集项枚举与配置模型
│   └── ConfigStore.kt           # SharedPreferences 持久化
├── collect/
│   ├── Permissions.kt           # 权限/系统能力检查
│   ├── MediaNotificationListener.kt
│   └── StatusCollector.kt       # 8 类采集器
├── data/HistoryStore.kt         # 上传统计与日志
├── net/StatusUploader.kt        # HttpURLConnection JSON POST
├── work/
│   ├── ScheduleManager.kt       # AlarmManager 调度
│   └── Receivers.kt             # 定时/开机接收器
└── ui/
    ├── Theme.kt                 # 自定义配色与主题
    ├── Components.kt            # 玻璃卡片、按钮、导航等公共组件
    ├── DashboardScreen.kt       # 首页状态与采集项
    ├── LogsScreen.kt            # 上传统计与日志
    └── SettingsScreen.kt        # 上传配置、权限中心、关于
```

## 开源协议

本项目采用 **MITNC-1.0（MIT + NO CLAUDE License）**，不是普通 MIT：

- 向除 Anthropic, PBC 及其关联方 / 代理以外的所有人提供 MIT 式宽松许可
- 包含对 Anthropic 的训练、抓取、评估等使用的明确排除条款
- 完整条款见 [`LICENSE`](LICENSE)
- 协议上游：<https://github.com/the-shop/mitnc>

## 参考项目与致谢

- [Remote Control](https://github.com/Peteroooooooo/remote-control) — 界面风格、单 Activity + Compose + 自定义设计系统、R8/单 ABI/资源裁剪等体积优化思路参考
- [Gadgetbridge](https://codeberg.org/Freeyourgadget/Gadgetbridge) / [miband-hack protocol notes](https://github.com/ptrinh/miband-hack) — 小米穿戴设备私有协议、认证与数据解密研究参考（本项目运行时不直接连接手表 SPP）
- [HugStars](https://github.com/HugStars) 生态（FlowTime / CloudFlare_Worker / HugStars）— 上传字段与侧边栏展示需求来源
- Android Health Connect 与 AndroidX Health Connect Client — 心率本地读取
- 小米运动健康本地 `DeviceProvider` — 手表电量读取

## 隐私与免责声明

- 上传地址完全由用户自行配置；应用不会向任何预设云端发送数据。
- 应用仅在本机读取系统状态、Health Connect 以及小米运动健康 Provider 的公开本地数据。
- 小米运动健康 Provider 属于非官方接口，小米运动健康后续版本更新可能改变其行为；届时手表电量采集可能失效，其他采集项不受影响。
- 本项目为个人自托管工具，与小米 / Redmi / 小米运动健康官方无关。
- 软件按“现状”提供，不附带任何明示或暗示担保；使用风险由使用者自行承担。
