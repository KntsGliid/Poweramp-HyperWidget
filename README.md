# Poweramp 灵动小组件 (Poweramp HyperWidget)

## Vibecoding产物，感谢理解

兼容小米**澎湃OS 4 (HyperOS 4)** 的桌面音乐小组件应用，实时读取 Poweramp 正在播放的音乐元数据并在桌面卡片中展示。

## 核心功能
- **双引擎读取 Poweramp 元数据**：
  - 监听 Poweramp 官方广播（`TRACK_CHANGED`、`STATUS_CHANGED`、`AA_CHANGED`）并读取 `content://com.maxmpz.audioplayer.aa` 高清专辑封面。
  - 集成 `MediaSessionManager` + `NotificationListenerService` 作为实时同步保障，即使在系统严格后台限制下也能同步歌名、艺术家、专辑、音轨号（`#03` / `Track 3/12`）与播放状态。
- **澎湃OS 4 深度兼容**：
  - 遵循小米小部件技术规范：声明 `miuiWidget`、`miuiWidgetVersion`、`miui.appwidget.action.APPWIDGET_UPDATE` 与 `@android:id/background` 根视图（0% 透明时自动保持 `#01000000` 防止圆角裁剪与动画异常）。
  - 支持 `miuiEditUri` 长按小组件直达编辑页、`miuiIdChanged` 云备份恢复迁移，提供 `4×2` 与 `2×2` 双尺寸且支持自由缩放。
- **高自由度视觉自定义**：
  - **位置与布局**：5 种预设布局（封面居左 / 封面居右 / 封面居上 / 封面铺底沉浸 / 纯文字极简）、水平与垂直对齐、X/Y 像素级偏移与内边距调节。
  - **字体与大小**：内置无衬线/衬线/等宽/粗体，支持从手机本地导入任意 `.ttf` / `.otf` 字体文件；独立调节歌名、副标题、音轨号字号及封面尺寸。
  - **透明度与配色**：背景透明度（0%–100%）、文字透明度（20%–100%）、卡片与封面圆角、专辑封面动态取色（Palette）及自定义调色盘。
- **点击直达正在播放**：
  - 通过 `PendingIntent.getActivity` 拉起 `LaunchPowerampActivity`，优先调用 Poweramp 官方 `com.maxmpz.audioplayer.ACTION_SHOW_CURRENT` 直达正在播放界面。

## 构建说明
1. 使用 **Android Studio**（Ladybug 或更新版本，JDK 17）打开此项目目录。
2. 等待 Gradle 同步完成后，连接小米澎湃OS 4 手机或使用 `./gradlew assembleDebug` 编译 APK。
3. 安装后建议在系统设置中授予「通知使用权」并开启「自启动 / 省电无限制」，以获得最佳同步体验。
