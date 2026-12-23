# PhoneStatusProbe（手机状态探测）

<p align="left">
  <img src="docs/icon.png" width="96" height="96" alt="手机状态探测 icon" />
</p>

手机状态探测（项目名 PhoneStatusProbe）是一个轻量的 Android 本地状态采集与上传 App，面向 HugStars 个人状态面板及类似的自托管场景。

- 开源地址：<https://github.com/HugStars/PhoneStatusProbe>

它只做三件事：**按需采集本机状态、只上传开启的项目、把结果发送到你自己配置的接口**。
默认不依赖任何云端服务，不集成广告 / 统计 / 推送 SDK，不使用 Root；心率采集通过 Shizuku 读取本机小米运动健康本地心率。

## 特性

- **8 个可独立开关的采集项**：关闭后不采集、不包含在上传数据中
  - 手机电量、充电状态、充电功率估算（充电中）、电池温度
  - 网络状态（WiFi / 移动网络 / 5G / 运营商）
  - 位置信息（GPS 优先，GPS 未开启、过旧或失败时回退网络 / WiFi 定位）
  - 音量、铃声模式、震动、勿扰
  - 耳机名称与电量（系统暴露时）
  - 媒体播放（标题、歌手、专辑、播放 / 暂停、音频 / 视频类型；媒体标题被蓝牙歌词替换时回退使用通知标题或 DisplayTitle）
  - 手表电量（读取本机小米运动健康 Provider）
  - 心率（通过 Shizuku 以 shell 身份读取本机小米运动健康最新心率）
- **上传接口可配置**：完整 URL 可改，适配任意自建服务
- **定时上传间隔可配置**：1~1440 分钟，使用系统闹钟后台唤醒
- **手动上传**：手动触发一次采集并上传
- **刷新预览**：位于状态页标题栏，重新读取当前本地状态，只更新采集项预览，不上传
- **锁屏后仅上传一次**：可选开关；息屏后只执行一次定时上传，后续定时触发等待亮屏后恢复，手动上传不受影响，适合夜间睡觉场景
- **自启动状态与引导**：设置 → 运行方式 → 自启动改为开关行，MIUI / 澎湃通过隐藏 AppOps（`OP_AUTO_START = 10008`）读取状态；点击开关打开 MIUI 自启动管理页（失败回退应用详情页），返回后自动刷新状态；其他系统无法检测时提示并回退应用设置页
- **静默时段**：设置 → 运行方式 → 静默时段，可配置全局规则或单个采集项的关闭采集时段，时间使用 WashUI 风格时 / 分下拉选择器（自绘圆角弹出面板，不使用系统下拉组件），支持按周几、法定工作日、法定节假日与跨午夜时间段（内置 2025–2027 年国务院放假调休日历，需每年更新数据）；自动定时采集跳过静默项，全部启用项都在静默时跳过本次上传，手动上传不受静默限制，预览中静默项显示「静默时段」
- **统计与日志**：总次数 / 成功 / 失败统计支持点击筛选历史记录；点击日志从底部滑出详情弹框（请求 JSON 与响应内容），遮罩覆盖状态栏与底部导航，滚动到底不联动弹框，触发类型区分手动上传、后台采集、锁屏采集（旧日志保留定时采集）；历史记录与唤醒记录按时间倒序时间线展示，时间列优先，使用成功 / 失败圆形图标
- **版本更新检测**：设置 → 关于 卡片右上角提供刷新图标按钮检查更新，发现新版本可打开系统浏览器下载；检测地址与可选固定下载地址在 `config/UpdateConfig.kt` 中预留（`UPDATE_CHECK_URL` / `UPDATE_DOWNLOAD_URL`，当前为空，待配置），检测接口支持自定义 JSON、`data` 包裹、GitHub Releases API 与纯文本版本号
- **关于与开源许可**：关于页展示作者（HugStars）、开源地址（长 URL 按 `word-break: break-all` 任意字符换行）、采集项与隐私说明；点击「开源许可证」进入新页面查看 MITNC-1.0、Apache-2.0、MIT 全文与第三方组件列表
- **运行信息页**：显示当前进程内存 PSS、Java 堆、Native 堆、Java 堆已用 / 上限、数据占用、进程运行时长，以及累计 / 今日唤醒次数、下次定时唤醒与最近 30 条唤醒记录（时间线懒加载，定时唤醒 / 开机恢复 / 更新恢复）；进入页面时自动采样一次，之后可手动刷新或触发一次内存回收
- **权限中心**：按采集项提示并引导开启运行时权限、通知使用权、Shizuku 授权、精确闹钟、后台定位、电池优化；首页缺失权限提示点击后会跳到设置页并定位到对应权限行
- **最近任务隐藏开关**
- **桌面图标隐藏开关**：通过 `LauncherAlias` 启用/禁用桌面图标，带二次确认；隐藏后通过控制中心「手机状态探测」快捷设置磁贴进入（开启隐藏时会引导添加磁贴）
- **固定竖屏**：Activity 声明 `android:screenOrientation="portrait"`，即使系统未开启方向锁定也不支持横屏
- **主题切换**：亮色 / 暗色 / 跟随系统三态，可在设置页选择，也可点击首页标题栏图标快速循环切换；配置持久化
- **WashUI 风格 Compose UI**：参考 [WashUI](https://ui.hugstars.top/) 设计语言——灰白画布、24dp 圆角卡片、黑白高亮胶囊按钮、胶囊开关、胶囊标签、3dp 输入框焦点环、固定毛玻璃标题栏与半透明磨砂底部导航（无阴影、带滑动选中动画）
- **小体积、低占用**：无 XML 布局、无 PNG 图标、无 GMS、无第三方网络库、R8 + 资源压缩、仅 arm64

## 界面与图标

- 使用 Jetpack Compose，按 [WashUI](https://ui.hugstars.top/)（`wash-ui` tokens）复刻视觉令牌与组件样式：
  - 亮色：画布 `#EEEEEE`、表面 `#F9F9F9`、文字 `#1A1A1A`、强调色 `#05CFA4`
  - 暗色：画布 `#141414`、表面 `#1E1E1E`、文字 `#F2F2F2`、强调色 `#05CFA4`
  - 卡片 24dp 圆角，按钮 / 标签为胶囊形，控件圆角 8dp，输入框聚焦时 1px 文字色描边 + 3px 焦点环
  - 开关为 WashUI 44×27 胶囊轨道 + 弹性缩放滑块，选中态使用黑白高亮（不是彩色），点击无矩形水波纹
  - 页面标题栏固定在顶部并延伸到状态栏区域，背景为真实背景模糊的毛玻璃（Android 12L+ 通过 RenderNode 模糊滚动内容；低版本退回半透明玻璃），无下边框
  - 底部导航为真实背景模糊的半透明磨砂胶囊（无阴影），选中项黑白高亮带弹性滑动动画；主题模式页签同样使用滑动指示器
  - 底部四个页签：状态 / 日志 / 运行 / 设置
- 主题在 `设置 → 外观 → 主题模式` 中三选一（跟随系统 / 亮色 / 暗色）；状态页标题栏右侧按钮为「循环切换主题」和「刷新预览」
- 自适应图标位于 `app/src/main/res/drawable/ic_launcher_*.xml`
- 图标预览：[`docs/icon.png`](docs/icon.png) / [`docs/icon.svg`](docs/icon.svg)（应用图标：纯白底 + 与成功色一致的青绿色细线心电脉冲，居中留白）

## 采集项与权限

| 采集项 | 采集内容 | 数据来源 | 所需权限 |
| --- | --- | --- | --- |
| 手机电量 | 电量、充电中、充电类型、温度；充电中额外提供估算功率（`chargingPowerW`）、电流（`chargingCurrentMa`）与电压（`chargingVoltageMv`） | Android BatteryManager（`CURRENT_NOW`）+ 电池粘性广播电压；功率为估算值 | 无 |
| 网络状态 | 网络类型、WiFi / 蜂窝、5G/4G、运营商 | ConnectivityManager / TelephonyManager | `READ_PHONE_STATE`（识别蜂窝制式与运营商） |
| 位置信息 | 经纬度、精度、来源（`gps` / `network`）、时间 | LocationManager：优先 GPS 最近位置，过旧或缺失时尝试获取一次 GPS 定位；GPS 未开启或失败时回退网络最近位置与新网络定位 | 精确位置权限（`ACCESS_FINE_LOCATION`）；后台定时需 `ACCESS_BACKGROUND_LOCATION` |
| 音量与勿扰 | 各音频流音量、静音、铃声模式、震动、勿扰 | AudioManager / Settings | 无 |
| 耳机状态 | 已连接耳机名称、电量（系统支持时） | AudioManager 当前蓝牙音频输出 + BluetoothDevice 电量接口 | `BLUETOOTH_CONNECT` |
| 媒体播放 | 标题、歌手、专辑、播放 / 暂停、应用包名、`audio` / `video` 类型 | MediaSessionManager + NotificationListenerService | 通知使用权（`NotificationListenerService`） |
| 手表电量 | 设备名、电量 | 本机小米运动健康 `content://com.mi.health.provider.device/status` | 无（需安装并登录小米运动健康） |
| 心率 | 最新心率、测量时间 | 本机小米运动健康 `content://com.mi.health.provider.main/heartrate/recent`（经 Shizuku 用户服务读取） | Shizuku 服务运行并授予本应用权限；需要安装并登录小米运动健康且同步过手表心率 |

> 只有对应采集项开启时才会申请 / 使用相关权限；关闭的采集项不采集、也不会出现在上传 JSON 中。采集项必须权限齐全后才能开启，权限不足时点击开关只会触发授权引导。

## 上传格式

- 方法：`POST`
- Content-Type：`application/json; charset=utf-8`
- 请求体字段**按开启的采集项动态出现**；关闭的项目不出现；开启但当前无设备/无数据的顶层项会发送 `null`（例如 `"media": null`、`"earphone": null`、`"watch": null`、`"heart_rate": null`），方便服务端清理旧状态。

完整示例：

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
      "notificationVolume": 5,
      "notificationMax": 15,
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
  },
  "heart_rate": {
    "bpm": 72,
    "time": 1767225540000
  }
}
```

说明：

- `phone` 下各子字段仅在对应采集项开启且采集成功时出现；如果四项手机类采集全部关闭，则不会上传 `phone` 字段。
- 与 HugStars Worker 的 `/api/status_callback` 配合时，Worker 会将 `phone` 写入 `HS_PhoneStatus`、`watch` 写入 `HS_WatchStatus`、`heart_rate` 写入 `HS_HeartRate`，并保留媒体的 `type` 字段，由 `/api/my_status` 统一返回。

## 版本更新检测

检测接口地址与可选固定下载地址预留在源码 `app/src/main/java/top/hugstars/phonestatus/config/UpdateConfig.kt` 中：

```kotlin
object UpdateConfig {
    const val UPDATE_CHECK_URL = ""       // 更新检测接口地址，配置后生效
    const val UPDATE_DOWNLOAD_URL = ""    // 固定下载地址，留空时使用检测接口返回的地址
}
```

- **更新检测地址**：App 以 `GET` 请求该地址（超时 10 秒），读取最新版本号并比较；未配置时点击「检查更新」会提示「更新检测地址尚未配置」。
- **下载地址（可选）**：填写后优先使用该地址；留空时使用检测接口返回的下载地址。发现新版本后点击「浏览器下载」会通过系统浏览器打开下载地址。
- 检测入口位于 设置 → 关于 卡片顶部右侧（「手机状态探测」右侧的刷新图标按钮）；检查结果直接显示在关于卡片顶部，不提供地址输入框。

检测接口响应支持以下格式（任选其一）：

```json
{
  "version": "1.1.0",
  "url": "https://example.com/PhoneStatusProbe-v1.1.0.apk",
  "notes": "更新说明"
}
```

- 外层可包一层 `data` / `release` / `latest`，例如 `{"code":0,"data":{"version":"1.1.0","url":"https://...","notes":"..."}}`
- 兼容 GitHub Releases API：`tag_name` 作为版本号，优先选择 `assets` 中的 `.apk` 文件（`browser_download_url`），否则使用 `html_url`；`body` 作为更新说明
- 也可直接返回纯文本版本号（如 `1.1.0`），此时下载地址需在设置中单独填写
- 版本字段兼容 `version` / `version_name` / `latest_version` / `tag_name` / `tag`，下载字段兼容 `download_url` / `download` / `apk_url` / `browser_download_url` / `html_url` / `link` / `url`，说明字段兼容 `notes` / `changelog` / `body` / `description`
- 版本号按数字段比较，忽略前导 `v` 与 `-beta` 等后缀；仅当远端版本大于当前版本时提示更新

## 后台运行说明

- 自动采集通过 `AlarmManager` 调度，间隔可设为 1~1440 分钟；默认关闭自动采集，配置好上传地址后手动开启。
- 有精确闹钟权限时使用 `setExactAndAllowWhileIdle`；未授权时退回 `setAndAllowWhileIdle`，在系统深度省电（Doze）下可能被延后。
- 开机或应用升级后会通过 `BOOT_COMPLETED` / `MY_PACKAGE_REPLACED` 恢复调度；打开 App 或返回前台时也会检查闹钟是否缺失或过期并自动补建，避免强制停止/覆盖安装后定时任务丢失。
- 正常模式下不使用常驻前台服务，不常驻通知；进程可在后台被回收，到点由闹钟唤醒完成一次采集上传。
- 建议在权限中心开启「精确闹钟」和「忽略电池优化」，并在「设置 → 运行方式 → 自启动」进入系统自启动管理允许本应用（MIUI 等国产 ROM 需要）。
- 位置采集优先 GPS：优先读取 GPS 最近位置，超过 10 分钟或缺失时尝试获取一次新定位；GPS 未开启或获取失败时回退网络定位（WiFi / 基站），`provider` 会按实际来源记录为 `gps` 或 `network`，每次定位尝试最长等待约 3 秒。
- 开启自动采集前需完成已启用采集项的权限授权并开启「精确闹钟」。
- 在系统设置中撤销已开启采集项的权限后，返回 App 时会自动关闭该项；重新点击开启并完成授权后会自动恢复开启。
- 心率采集需要先启动 Shizuku，并在 App 权限中心（或开启心率开关时）点击「授权」，在 Shizuku 弹窗中允许本应用；未授权时点击授权会尝试重新请求，被拒绝过则跳转 Shizuku 管理器。
- 心率通过 Shizuku 用户服务以 adb shell 身份读取小米运动健康本地 Provider，不直接访问蓝牙通道；如果预览提示「Shizuku 未运行 / Shizuku 未授权」，请检查 Shizuku 状态与授权。
- 非 Root 设备重启后 Shizuku 需要重新启动（可通过无线调试激活）；Shizuku 不可用时心率项会跳过并上传 `null`，其他采集项不受影响，建议同时开启「忽略电池优化」等设置避免后台进程被系统限制。
- 小米运动健康的心率数据来自手表同步后的本地缓存，可能有几分钟到数十分钟延迟；如果提示「暂无心率数据」，请先确认小米运动健康已同步过手表数据。
- 开启「锁屏后仅上传一次」后，息屏期间第一次定时触发会正常采集上传，之后同一息屏阶段的定时触发只跳过上传并等待亮屏；亮屏后下一次定时触发恢复正常上传。手动上传不受此开关限制。
- 静默时段规则：全局规则与单项规则叠加生效；定时采集会跳过静默中的采集项（少于全部启用项时其余项仍上传），全部启用项都在静默时段时跳过本次上传且不写入上传日志，唤醒记录会记录跳过原因；手动上传忽略静默限制；预览中静默项显示「静默时段」。支持按周几、法定工作日、法定节假日和跨午夜时间段；法定工作日/节假日使用内置的 2025–2027 年国务院放假调休日历（调休上班日按工作日处理），超出内置年份时按周一至周五为工作日判断，每年需要更新内置日历数据。
- 充电功率由 `BatteryManager.BATTERY_PROPERTY_CURRENT_NOW` 与电池电压估算，部分机型电流单位或符号不一致时可能存在偏差；非充电状态不上报充电功率字段。
- 媒体 `type` 通过常见视频应用包名及元数据键推断：常见视频应用标记为 `video`，其余及未知应用默认 `audio`。
- 定时上传在锁屏 / Doze 下首次请求超时会等待 1.5 秒重试一次，并在执行期间持有最长 60 秒的短时唤醒锁；仍需在系统设置中允许自启动并关闭电池优化，否则系统可能限制后台网络。

## 隐藏桌面图标

设置 → 运行方式 → 「隐藏桌面图标」：

- 禁用 `LauncherAlias` 后桌面启动器中的图标会消失
- **快捷设置磁贴入口**：`设置 → 运行方式 → 快捷设置磁贴 → 添加`（Android 13+ 会弹出系统添加确认框），点击磁贴即可打开应用；开启隐藏图标时也会自动引导添加磁贴
- 不保留任何通知栏常驻通知
- **adb 恢复**：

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
├── QuickEntryTileService.kt     # 控制中心快捷设置磁贴
├── LauncherIconManager.kt       # 桌面图标别名启停
├── config/
│   ├── AppConfig.kt             # 采集项枚举、主题模式与配置模型
│   ├── ChineseWorkCalendar.kt   # 内置 2025–2027 法定节假日与调休日历
│   ├── QuietConfig.kt           # 全局 / 分项静默时段规则与持久化序列化
│   ├── UpdateConfig.kt          # 预留版本更新检测 / 下载地址
│   └── ConfigStore.kt           # SharedPreferences 持久化
├── collect/
│   ├── Permissions.kt           # 权限/系统能力检查（含 Shizuku 状态）
│   ├── BatteryPowerEstimator.kt # 充电电流单位规范化与功率估算
│   ├── MediaNotificationListener.kt
│   ├── HeartRateUserService.kt  # Shizuku 用户服务（shell 身份读取小米运动健康）
│   ├── ShizukuHeartRate.kt      # Shizuku 绑定与心率解析
│   └── StatusCollector.kt       # 8 类采集器
├── data/
│   ├── HistoryStore.kt          # 上传日志与统计持久化
│   ├── RuntimeInfo.kt           # 内存/存储采样与格式化
│   └── WakeupStore.kt           # 后台唤醒/恢复记录持久化
├── net/
│   ├── StatusUploader.kt        # HttpURLConnection JSON POST
│   └── UpdateChecker.kt         # 版本更新检测与响应解析
├── work/
│   ├── ScheduleManager.kt       # AlarmManager 调度
│   ├── LockUploadGate.kt        # 锁屏仅上传一次门控
│   └── Receivers.kt             # 定时/开机接收器
└── ui/
    ├── Theme.kt                 # WashUI 亮 / 暗色令牌与 Material 主题
    ├── BackdropBlur.kt          # RenderNode 真实背景模糊毛玻璃
    ├── Components.kt            # 卡片、按钮、输入框、开关、标签、导航、弹窗等
    ├── DashboardScreen.kt       # 首页：运行状态、采集项与最近上传
    ├── LogsScreen.kt            # 上传统计、日志与底部详情弹框
    ├── RuntimeScreen.kt         # 运行信息：内存/存储与唤醒记录
    ├── SettingsScreen.kt        # 主题、上传配置、权限中心、关于
    ├── UpdateSettings.kt        # 版本更新结果与下载按钮
    ├── LicenseScreen.kt         # 开源许可证全文与第三方组件
    └── QuietHoursScreen.kt      # 静默时段（全局 / 分项）配置页
```

`app/src/main/assets/licenses/` 存放许可证全文（MITNC-1.0、Apache-2.0、MIT）。

`app/src/main/aidl/top/hugstars/phonestatus/IHeartRateUserService.aidl` 为 Shizuku 用户服务的心率读取接口。

## 开源协议

本项目采用 **MITNC-1.0（MIT + NO CLAUDE License）**，不是普通 MIT：

- 向除 Anthropic, PBC 及其关联方 / 代理以外的所有人提供 MIT 式宽松许可
- 包含对 Anthropic 的训练、抓取、评估等使用的明确排除条款
- 完整条款见 [`LICENSE`](LICENSE)，也可在 App 内 `设置 → 关于 → 开源许可证` 查看全文与第三方组件许可（AndroidX / Jetpack Compose、Kotlin、Shizuku API、Material Icons）
- 协议上游：<https://github.com/the-shop/mitnc>

## 参考项目与致谢

- [WashUI](https://ui.hugstars.top/) / [HugStars/WashUI](https://github.com/HugStars/WashUI) — 界面设计语言参考：配色令牌、卡片、按钮、输入框、开关、标签、弹窗与悬浮导航样式
- [Gadgetbridge](https://codeberg.org/Freeyourgadget/Gadgetbridge) / [miband-hack protocol notes](https://github.com/ptrinh/miband-hack) — 小米穿戴设备私有协议、认证与数据解密研究参考（本项目运行时不直接连接手表 SPP）
- [HugStars](https://github.com/HugStars) 生态（FlowTime / CloudFlare_Worker / HugStars）— 上传字段与侧边栏展示需求来源
- [Shizuku API](https://github.com/RikkaApps/Shizuku-API) — 以 adb shell 身份在本地读取小米运动健康 Provider 心率
- 小米运动健康本地 `DeviceProvider` — 手表电量读取

## 已知限制与待办

- 静默时段内长时间跳过上传后，Worker 页面可能因为数据过期阈值隐藏手机、手表、播放等区块；后续可在 Worker 端调整过期策略或保留上次数据（暂不修改 Worker）。
- 小米运动健康的心率仍是其同步到本机的缓存数据；App 无法主动通过蓝牙连接手表，可尝试打开小米运动健康促使其重连同步（目前未做自动拉起）。
- 充电协议（PD/QC/PPS/小米秒充等）无 Android 公开 API，且本机 `/sys/class/power_supply` 节点被 SELinux 拦截，暂不支持读取。
- 法定节假日/调休日历当前内置到 2027 年，后续年份需更新 `config/ChineseWorkCalendar.kt`。

## 隐私与免责声明

- 上传地址完全由用户自行配置；应用不会向任何预设云端发送数据。
- 应用仅在本机读取系统状态、通过 Shizuku 读取小米运动健康 Provider 的本地数据。
- 小米运动健康 Provider 属于非官方接口，小米运动健康后续版本更新可能改变其行为；届时手表电量或心率采集可能失效，其他采集项不受影响。
- Shizuku 权限等同于 adb shell 权限，请仅在信任的环境中使用并定期检查授权列表。
- 本项目为个人自托管工具，与小米 / Redmi / 小米运动健康官方无关。
- 软件按“现状”提供，不附带任何明示或暗示担保；使用风险由使用者自行承担。
