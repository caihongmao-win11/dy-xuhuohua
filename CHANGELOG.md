# 更新日志

## v1.7 — 2026-12-25

### 新增

- **Windows 端全新 SukiSU 风格三页界面**：和 Android 一样分成「续火花 / 好友 / 设置」三页，底部为胶囊导航栏；深色模式为纯黑背景 + 深灰圆角卡片 + 绿色主状态卡与绿色开关，浅色为浅灰绿背景 + 白色卡片，默认「跟随系统」
- **Windows 端「好友」页**：展示最近一次识别到的火花好友、火花天数与每位好友的发送状态（已续 / 发送中 / 失败 / 已跳过 / 未发送），被跳过的群聊单独列出；首页同步显示火花好友 / 本轮已续 / 最高连火三张数据小卡
- **Windows 端「高级与性能」**：好友间隔（秒，默认 0.9，范围 0.3–5）可调，并显示最近识别到的火花好友人数
- **双端设置页更统一**：Windows 设置页新增「外观」（跟随系统 / 浅色 / 深色，立即生效）与「后台运行与通知」（开机自动启动、关闭 / 最小化到托盘），并提供官网、QQ 交流群、赞赏码、使用说明与说明与关于入口
- **检查更新统一改为打开官网下载页**：Android 与 Windows 发现新版本后，都会调用系统浏览器打开 `https://dy-xuhuohua.chm666.top/#download`，在页面里选择夸克或迅雷网盘下载新版；已是最新版本时打开发行说明页
- **官网地址更新**：官网统一为 `https://dy-xuhuohua.chm666.top/`，下载页提供夸克网盘与迅雷云盘两个入口
- **Android 端全新 SukiSU 风格界面**：深色模式为纯黑背景 + 深灰圆角卡片 + 绿色主状态卡与绿色开关，浅色为浅灰绿背景 + 白色卡片，默认「跟随系统」
- **Android 端「好友」页与三页底部导航**：改为「续火花 / 好友 / 设置」，好友页展示自动识别到的火花好友、火花天数与每位好友的发送状态（已续 / 发送中 / 失败 / 已跳过 / 未发送），被跳过的群聊单独列出

### 优化与文档

- **双端速度更快**：翻页、打开会话、校验标题、查找输入框、写入文案、发送确认全部改为「就绪即继续」，不再固定干等；好友之间的停顿从固定 1.8 秒改为可调（默认 0.9 秒，0.3–5 秒）
- **双端自动统计火花好友**：不再需要填写「火花好友总数」，每次都扫描到会话列表底部，按实际识别到的一对一火花好友人数发送（最多 100 位，群聊自动跳过、不计数），并显示最近识别人数
- **Android 端新增「高级与性能」卡片**：好友间隔可调并显示最近识别到的人数
- **识别更准**：修复会话列表懒加载时提前结束导致漏识别火花好友的问题，有 26 个火花好友时可以完整识别
- **Android 端检查更新与文案同步**：设置页按钮改为「前往官网下载 / 打开发行页」，更新提示、首页横幅与关于说明同步为官网下载页
- README、使用说明、更新日志、Windows 说明与官网同步到 v1.7，统一按用户视角描述，Android 与 Windows 双端同版本发布

## v1.6 — 2026-12-23

### 更新改为浏览器跳转夸克网盘

- Android 端保留应用内「检查更新」、版本信息与「### 新增」更新日志展示，但不再在应用内下载 APK：`SettingsPage` 移除下载进度条、下载状态与安装流程，发现新版本后点击更新按钮改为调用系统浏览器（`Intent.ACTION_VIEW`）打开夸克网盘下载页 `https://pan.quark.cn/s/b5bf6b6afeed`；已是最新版本时打开对应发行说明页
- Android 端删除 `UpdateDownloader.java`、`UpdateInstaller.java`、`UpdateFileProvider.java`，`AndroidManifest.xml` 同步移除 `REQUEST_INSTALL_PACKAGES` 权限与 `UpdateFileProvider` 声明；`UpdateChecker` 新增 `QUARK_DOWNLOAD_URL` 常量
- Windows 端保留应用内「检查更新」：`MainForm.CheckUpdatesAsync` 发现新版本时弹出更新日志，确认后调用系统默认浏览器（`Process.Start` + `UseShellExecute`）打开同一夸克网盘下载页；删除 `DownloadWindowsUpdateAsync` 方法
- 首页更新横幅文案同步改为「点击查看更新日志与夸克网盘下载」；Windows「说明与关于」中的更新说明同步

### 官网与文档同步

- 官网 `docs/index.html` 功能卡片改为「应用内检查更新，浏览器跳转夸克网盘下载」，下载按钮、版本说明与版本规格更新为 v1.6（Android `versionCode 7` / `versionName 1.6`、Windows v1.6）
- 官网 `<head>` 补回 canonical 规范链接 `<link rel="canonical" href="https://dy-xuhuohua.chm666.top/">`
- README、使用说明与 `windows/README.md` 同步 v1.6 更新方式：去掉「应用内直接下载 / 立即更新 / 安装未知应用 / 应用内下载 Windows 新版」等旧表述，权限表移除 `REQUEST_INSTALL_PACKAGES`，项目结构与模块职责移除已删除的下载安装类

### 版本号升级

- Android：`versionCode 7` / `versionName 1.6`，APK 输出 `dy-xuhuohua-v1.6.apk`
- Windows：`1.6` / `1.6.0.0`，单文件产物 `dy-xuhuohua-v1.6-windows-x64.exe`
- 同一 GitHub 仓库、同一 tag 与 Release 同步上传 Android APK 与 Windows 安装包；Android 继续使用同一 `debug.keystore` 签名，可直接覆盖升级

## v1.5 — 2026-12-19

### 双端深色模式与新外观

- Android / Windows 双端新增深色模式，并在设置中提供「跟随系统 / 浅色 / 深色」三种主题切换
- Android 新增 `UiTheme.java` 统一调色板，首页、设置页、登录页、任务页、液态玻璃导航栏与系统栏图标均适配深色；选择主题后自动重建页面并回到设置页
- Windows 新增 `Theme.Apply` 双主题调色板（读取系统 `AppsUseLightTheme`），设置侧栏新增「外观」卡片，选择后重建界面并保留日志与登录状态；主窗体标题栏同步深色
- 双端应用图标改为圆角渐变底 + 火苗设计（Android 5 档 mipmap，Windows 多尺寸 `app.ico`）
- Android 简介卡片与 Windows「说明与关于」中的火苗改用透明 PNG（`ic_flame.png` / `flame.png`），深色模式下不再出现白色方块底

### Android 液态玻璃导航栏（原生 View 自研）

- 新增 `LiquidGlassNavView.java`：原生 View 自研液态玻璃胶囊底栏、背景采样与盒式模糊、Android 13+ AGSL RuntimeShader 折射与色散（低版本与异常时自动回退磨砂玻璃）、液滴指示器弹簧滑动回弹、按压形变与边缘高光、手势拖拽切换、红点提示
- 底部导航改为覆盖式 `FrameLayout`，主界面内容与保存按钮自动避让手势导航安全区；深色模式下玻璃、指示器与图标配色同步适配
- 设置页「外观与导航」新增「液态玻璃导航栏」开关（默认开启），关闭后回退 HyperOS / MIUIX 样式底栏

### Windows 后台常驻、托盘与原生通知

- 新增 `StartupManager.cs`：通过当前用户注册表 `Run` 写入开机自启动（`--minimized` 启动时静默进入托盘），设置「开机自动启动」默认开启
- 支持关闭窗口 / 最小化到系统托盘后台常驻（设置「关闭 / 最小化到托盘」默认开启），右键托盘菜单可打开主界面、立即执行一次或彻底退出
- 新增 `ShowNativeNotification`：任务开始、约每 25% 进度、完成、失败、手动停止均弹出 Windows 原生系统通知
- 修复任务结束或停止时托盘状态与通知不一致的问题

### Android 开机自启动与后台定时可靠性

- 重构 `AlarmScheduler`：精确闹钟不可用时自动回退普通闹钟；由闹钟触发时立即预排次日，避免延迟或漏排
- `BootReceiver` 扩展监听开机、快速开机、应用更新、时间 / 时区变化与精确闹钟权限状态变化，自动恢复下一次定时
- `AlarmReceiver` 与 `WebTaskActivity` 完善悬浮窗权限校验、跳过原因日志、WakeLock 与任务被中断后的自动顺延
- 通知权限状态实时展示，引导用户到系统设置开启

### 更新日志只显示「新增」并按平台过滤

- 双端 `ReleaseNotesFilter` 改为先解析 Markdown 结构，仅截取 `### 新增` 分节，再按 Android / Windows 过滤平台条目；没有新增条目时显示「本次更新以修复与优化为主」
- GitHub Release 仍保留完整四段内容，客户端只展示与本次更新相关的新增内容

### 官网与文档同步

- README、官网、使用说明与 Windows README 改为面向普通用户的软件介绍，弱化技术架构描述，突出核心差异：在抖音网页版中模拟真人点击、输入和发送，不直接调用发消息接口，保留官方登录与风控链路，相对降低风控风险但不承诺不封号
- README 核心亮点与官网核心功能区移除 QQ 交流群入口，仅在 README / 官网顶部展示 QQ 群 `1138412014`
- README、官网与使用说明同步 v1.5 新功能（双端深色模式、圆角图标、透明火苗、液态玻璃导航栏、Windows 托盘常驻与通知、Android 后台定时、更新日志过滤）
- 官网版本说明、下载按钮、版本规格更新为 v1.5（Android `versionCode 6` / `versionName 1.5`、Windows v1.5）
- Android / Windows 设置页与官网顶部 QQ 交流群入口统一替换为 QQ 群 universal-share 邀请链接，解决部分场景下旧 `mqqapi` 链接无法跳转的问题

### 版本号升级

- Android：`versionCode 6` / `versionName 1.5`，APK 输出 `dy-xuhuohua-v1.5.apk`
- Windows：`1.5` / `1.5.0.0`，单文件产物 `dy-xuhuohua-v1.5-windows-x64.exe`
- 同一 GitHub 仓库、同一 tag 与 Release 同步上传 Android APK 与 Windows 安装包

## v1.4 — 2026-12-19

### 双端新增退出登录 / 更换账号

- Android 设置页新增「账号与登录」卡片：显示当前登录状态（已登录 / 未登录），点击「退出登录」二次确认后清除本机 WebView Cookie 与网页存储，并自动打开官方登录页方便更换其他抖音账号
- Windows 侧栏新增「账号与登录」卡片：定时与页面加载后自动检查 `sessionid` / `sessionid_ss` / `sid_tt` Cookie 并显示登录状态；点击「退出登录」二次确认后清除全部 Cookie、WebView2 浏览数据与本地存储，并回到抖音聊天登录页
- Android 首页登录按钮在已登录时显示「切换账号」；Windows 侧栏按钮同步按登录状态切换文案

### Windows 界面重做（HyperOS / MIUIX 风格）

- 新增自绘控件 `windows/UiControls.cs`：浅灰背景、白色圆角卡片、主题蓝 `#3482FF`、胶囊按钮、圆角输入框、自绘开关与圆角渐变进度条
- 重写 `windows/MainForm.cs` 布局：顶部白色工具栏（标题、版本标签与胶囊操作按钮）、左侧 WebView2 圆角卡片、右侧可滚动卡片流；统一「账号与登录」「消息文案」「发送设置」「AI 文案」「运行状态」「功能与关于」「运行日志」分区
- 修复赞赏码右侧「说明与关于」按钮被裁剪、只露出一条边且调整窗口大小仍不可见的问题：功能入口改为 2 列 × 3 行网格布局，「说明与关于」独占整行，所有按钮 `Dock=Fill` 并随窗口宽度自适应
- 「说明与关于」改为与整体风格统一的自绘圆角对话框，展示版本、包名、作者、官网与开源协议信息

### 兼容性与资源

- Android 保持 `minSdk 26`、`compileSdk 34`、`targetSdk 34`；继续使用 APK Signature Scheme v2 与 v1.2 / v1.3 同签名，可直接覆盖升级
- Windows 继续提供自包含单文件 exe（win-x64，内嵌 WebView2 与 `shared/spark_web.js`），免安装 .NET 运行时
- 两端登录状态仍仅保存在本机，不上传任何用户数据；退出登录仅清理本机登录状态，不影响应用设置与 API Key

### 官网与文档同步

- 更新日志按平台过滤：Android 新增 `ReleaseNotesFilter.java`、Windows 新增 `ReleaseNotesFilter.cs`，Android 端只显示 Android 相关与双端通用内容，Windows 端只显示 Windows 相关与双端通用内容，自动隐藏另一平台的条目、安装包与空章节；兼容「Android 端 / Windows 端」独立分节与混合条目两种 Release 写法
- Windows 更新日志移除 800 字截断，过滤后完整显示本平台内容
- 官网更新至 v1.4：版本说明、功能卡片、下载按钮、版本规格（`versionCode 5`）与 Android / Windows 双端退出登录、Windows 新 UI 介绍
- 项目开源协议由 MIT License 调整为 GNU GPL v3.0，README、官网、使用说明与 Android 关于页同步更新
- README、使用说明、Windows README 与 CHANGELOG 同步更新 v1.4 功能与操作步骤

### 版本号升级

- Android：`versionCode 5` / `versionName 1.4`，APK 输出 `dy-xuhuohua-v1.4.apk`
- Windows：`1.4` / `1.4.0.0`，单文件产物 `dy-xuhuohua-v1.4-windows-x64.exe`
- 同一 GitHub 仓库、同一 tag 与 Release 同步上传 Android APK 与 Windows 安装包

## v1.3 — 2026-12-19

### 修复更新日志显示不全

- 设置页更新日志移除固定 146dp 高度的内层 `ScrollView`，改为随内容自适应高度直接完整展示 Release 正文，由设置页外层统一滚动，不再出现嵌套滚动导致日志被截断、滑不到底部的问题
- 保留 GitHub API 限流时自动回退 `releases.atom` 与本地缓存离线展示

### 应用内直接下载并安装更新

- `UpdateChecker` 解析 GitHub Release 的 `assets`，获取 APK 下载地址、文件名与大小并缓存；Atom 备用源按统一命名规则推导下载地址
- 新增 `UpdateDownloader`：应用内直接下载 APK，支持 GitHub 302 重定向、进度回调、下载完整性校验、断点临时文件清理
- 新增 `UpdateInstaller` 与 `UpdateFileProvider`：通过 `content://` 只读共享更新包给系统安装器；`AndroidManifest.xml` 注册 Provider 并新增 `REQUEST_INSTALL_PACKAGES` 权限
- 设置页更新按钮升级为「立即更新 / 下载中 xx% / 安装更新」，新增应用内下载进度条与状态提示；已下载且大小匹配时直接复用
- 未授权「安装未知应用」时弹窗引导跳转系统设置，授权返回应用后自动继续安装；下载期间同步显示系统进度通知

### 任务进度原生通知 + Android 16+ Live Updates / 超级岛

- `TaskNotifier` 新增低打扰进度通知渠道，使用同一通知 ID 原地更新，不堆叠通知
- 旧版 Android 继续使用 `Notification.Builder.setProgress` 普通进度通知
- Android 16+ 在 `canPostPromotedNotifications()` 返回允许时请求 `setRequestPromotedOngoing(true)`，并通过反射构建原生 `Notification.ProgressStyle`；在支持原生 Live Updates 映射的 HyperOS 上可显示到超级岛，不支持或未授权时自动回退普通进度通知
- 保持 `minSdk 26`、`compileSdk 34`，不依赖小米开发者账号或私有模板
- `shared/spark_web.js` 新增 `onProgress(pct, msg)` 阶段回调；`WebTaskActivity` 注入脚本时同步更新任务页百分比与系统进度通知

### Windows 版 · Android / Windows 同版本同步发布

- 新增 `windows/` Windows 桌面版（WinForms + Microsoft Edge WebView2）：内嵌浏览器登录抖音网页版并本地保存 Cookie，自动识别一对一火花好友、跳过群聊、手动 / 每日定时执行、本地与 AI 双文案、检查更新并应用内下载 Windows 新版、官网 / QQ 交流群 / 赞赏码入口
- 新增 `shared/spark_web.js` 作为 Android 与 Windows 共用自动化脚本；Android 通过 `assets.srcDirs` 引入，Windows 以嵌入资源引入
- 目录规划：Windows 代码位于 `windows/`，跨端共用文件位于 `shared/`；不做 iOS 版
- 版本号升级：Android `versionCode 4` / `versionName 1.3`，APK 输出 `dy-xuhuohua-v1.3.apk`；Windows 版本 `v1.3`，单文件产物 `dy-xuhuohua-v1.3-windows-x64.exe`
- 同一 GitHub 仓库、同一 tag 与 Release 同步上传 Android APK 与 Windows 安装包

### 官网与文档同步

- 官网更新 v1.3 版本说明、功能亮点、下载按钮、版本规格与 Android / Windows 双端信息
- README、使用说明、构建脚本与 GitHub Actions 工作流同步支持 Android + Windows 构建与发布

## v1.2 — 2026-12-19

### QQ 交流群与赞赏支持

- 设置页新增「交流与赞赏」区块：
  - **QQ 交流群**：展示群号 `1138412014`，点击整行直接拉起 QQ 并打开群资料卡，可一键加入交流群；未安装 QQ 或跳转失败时自动复制群号并弹窗提示手动搜索加群
  - **赞赏支持**：软件内直接展示作者彩虹猫-win11 的赞赏码，点击可弹出放大预览，方便用另一台设备扫码；底部注明「赞赏完全自愿，不影响任何功能使用」
- `AndroidManifest.xml` 新增 Android 11+ 的 QQ 包可见性声明（`<queries>`），保证跳转 QQ 不受包可见性限制
- 新增矢量图标 `ic_group.xml`、`ic_heart.xml` 与裁剪版赞赏码资源 `drawable-nodpi/donate_qr_code.webp`（700×700，约 32 KB），减小安装包体积
- 版本号升级：`versionCode 3` / `versionName 1.2`，APK 输出文件名 `dy-xuhuohua-v1.2.apk`

### 官网与文档同步

- 官网新增 QQ 交流群入口：支持直接跳转 QQ 加群，并提供「复制群号」按钮与复制成功提示；页脚同步增加 QQ 群链接
- 官网版本说明、下载按钮与版本规格同步更新为 v1.2

## v1.1 — 2026-12-19

### 底部导航栏 + 全新「设置」页

- 主界面新增底部导航栏：**首页 / 设置** 两个入口，选中项采用 HyperOS 蓝胶囊高亮，发现新版本时「设置」图标右上角显示红点
- 新增独立「设置」页，顶部提供明显的 **「关闭」** 按钮（× 关闭），点击或按系统返回键即可回到首页
- 设置页包含：
  - **版本更新卡片**：应用图标、当前版本、最新发行版、发布日期、更新日志滚动阅读区、「检查更新」与「前往下载 / 打开发行页」按钮
  - **关于软件**：功能简介、Android 8.0+、MIT 开源，以及官网、使用说明、GitHub 仓库、开源协议快捷入口
  - **快速使用说明**：登录抖音、配置并授权、测试并开启定时三步图文摘要 + 完整使用说明入口
  - **作者信息**：作者 彩虹猫-win11、GitHub 主页与项目仓库入口
  - **免责声明提示**：与抖音、字节跳动无关，使用风险自行承担

### GitHub Releases 更新检查

- 新增 `UpdateChecker.java`：读取 `caihongmao-win11/dy-xuhuohua` 的最新 Release，解析版本号、标题、正文、发布日期与下载链接；API 被限流或不可用时自动回退到公开的 `releases.atom` 订阅源
- 新增设置开关 **「每次打开软件检测更新」**（默认开启）：每次启动 App 自动在后台检查 GitHub 最新版本与更新日志
- 手动点击 **「检查更新」** 可立即检查；发现新版本时首页顶部显示「发现新版本」横幅，设置页状态标签变为「发现新版本」，并展示最新版本号和完整更新日志
- 更新结果缓存在本机 SharedPreferences，离线打开设置页也能查看上次获取到的版本信息与更新日志
- 版本号升级：`versionCode 2` / `versionName 1.1`，APK 输出文件名 `dy-xuhuohua-v1.1.apk`

### UI 细节优化

- 首页状态卡片改为浅蓝渐变 + 细描边，新增版本更新横幅样式
- 设置页使用渐变主卡片、圆角分组卡片、图标徽章、胶囊按钮与统一 `#3482FF` 主题蓝
- 新增首页、设置、关闭、刷新、下载、信息、官网、作者、书本、代码、盾牌等矢量图标资源

## v1.0 — 2026-12-19

### 修复 27 位只识别 15 位 + 群聊漏过滤 + 空白昵称好友 + 找回原图图标

- 修复只识别到前 15 位火花好友：抖音网页版会话列表是分批懒加载的，旧逻辑到底后只短等两轮就结束；现在扫描前先等会话列表初步稳定，翻到当前已加载列表底部后会持续等待并轻微上下滚动触发懒加载（设置目标人数时最多等 15 秒、未设置时最多等 9 秒），最多翻 180 页，直到长时间无新增才结束
- 修复群聊漏过滤：按真实页面的群聊头像结构识别——群聊头像直接是 `img.commonConversationIconnoDrag` 且没有 `.commonIMAvataravatarContainer` / `.semi-avatar` 包裹；「迷你直播群（126天）」「SkyFrame（169天）」等群火花会自动跳过，不识别、不计数、不发送
- 支持空白昵称好友：昵称全为零宽字符 / 空格的会话不再被丢弃，用原始标题和头像地址去重、查找，日志显示为「空白昵称好友」；打开后校验选中项 / 右侧空白标题，仍执行群聊安全闸
- 实测真机账号完整会话列表：共识别 27 位一对一火花好友（含空白昵称好友），自动跳过 2 个群聊火花
- 图标改为**直接使用用户提供的火焰原图**（白底橙黄火焰）并生成 mdpi / hdpi / xhdpi / xxhdpi / xxxhdpi 多密度 `ic_launcher.png`，不再使用生成的蓝底图标

### 项目改名 dy-xuhuohua + 全新火焰图标

- 项目名称由 `SparkKeeper` 改为 `dy-xuhuohua`：`settings.gradle` 的 `rootProject.name`、README、GitHub Actions 产物名和仓库目录结构同步更新
- Android 包名由 `com.rainbowcat.sparkkeeper` 改为 `com.rainbowcat.dyxuhuohua`：`namespace`、`applicationId`、`AndroidManifest.xml`、全部 Java 源码 `package` 声明、Java 包目录及 `ACTION_RUN_TASK` 广播 Action 同步迁移
- 根据用户提供的火焰图片生成全新应用图标：HyperOS 蓝渐变圆角背景 + 橙黄立体火焰，替换旧的蓝底闪电图标；新增 mdpi / hdpi / xhdpi / xxhdpi / xxxhdpi 多密度 `ic_launcher.png`
- APK 输出名改为 `dy-xuhuohua-v1.0.apk`；因包名变更，新版与旧版是两个独立应用，首次使用需重新用手机号验证码登录

### 只识别一对一好友，自动跳过群聊火花

- `spark_web.js` 新增群聊识别与多重过滤：
  - 群聊标题末尾带成员数后缀（如「班级群 (12)」「家人群（8）」；限制 2–1000 人，避免把「昵称 (2024)」误判成群聊）
  - 会话项内部带群聊属性或群聊标记（`aria-label` / `title` / `data-*` 含群聊或 group、`GroupTag`、`isGroup`、`GroupIcon`、`GroupMember` 等；排除所有会话都有的 `headImageGroup` 头像外层）
  - 扫描候选会话、无火花标识时的最近会话兜底、按名称查找会话（`findConversationByName`）全部跳过群聊；群聊火花不进入待发送列表，也不占用「火花好友总数」名额
  - 新增发送前群聊安全闸 `isGroupConversationOpen()`：打开会话后、写入文案前再次检查选中会话项、右侧标题栏（成员数后缀 / 群聊文字）和右侧群聊专属界面（`ConversationInfoGroup`、`GroupParticipants`、`MessageItemGroupNotice/Invite/Announcement`、`ContentBottomHasReadisGroup` 等）；确认是群聊则跳过并记录日志，绝不写入或发送
  - 运行日志新增「已跳过群聊「…」，不识别群火花」、翻页/扫描完成里的已忽略群聊数量、结果汇总里的「已跳过群聊 N 个」；未识别到好友时提示「未自动识别到一对一好友的火花会话（已忽略群聊 N 个）」
- `MainActivity` / `WebTaskActivity` 界面说明同步改为「仅识别一对一好友 / 群聊自动跳过」，好友总数说明注明群聊不计数
- README、使用说明补充群聊过滤与安全闸说明

### 火花好友总数停止阈值（防止一直向下识别）

- `MainActivity` 的「自动识别与文案」卡片新增 **「火花好友总数」** 输入框（0–100 位，默认 0）：
  - 填 1–100：脚本在向下翻页扫描时，累计识别到这么多位带火花好友就立即停止继续向下翻页，直接进入发送流程
  - 填 0：保持原有行为，一直扫到列表底部连续两轮无新增才结束（最多处理 100 位）
  - 保存校验 0–100，超出范围会提示；设置持久化在 `spark_prefs` 的 `friend_count`
- `AlarmScheduler` 新增 `KEY_FRIEND_COUNT = "friend_count"`
- `WebTaskActivity` 读取好友总数并写入注入配置 `expectedFriends`，同时记录任务日志「目标火花好友 N 位，找齐后停止翻页 / 未设置好友总数，扫到列表底部」
- `spark_web.js`：
  - 解析 `expectedFriends`，扫描前日志提示是否已设置目标数量
  - 每页合并候选后检查 `Object.keys(map).length >= expectedFriends`，达到即 `reachedTarget = true` 并退出翻页循环（当前页如果同时翻出多位，会把已发现的一并保留，避免漏发）
  - 扫描结束日志区分三种情况：达到设定数量停止 / 翻到底但少于设定数量 / 未设置而正常扫到底

### 竖屏手机样式 + 自动向下翻页识别全部火花会话

- 登录页与任务页改为竖屏手机样式：
  - `AndroidManifest.xml` 中 `DouyinWebActivity` / `WebTaskActivity` 改为 `android:screenOrientation="portrait"`，登录页加 `adjustResize` 防止软键盘遮挡输入框
  - `DouyinWebActivity` 由横屏左右双栏改为竖屏上下两张卡片：上方说明与实时状态卡片（标签、标题、状态指示、详情），下方表单卡片（手机号、获取验证码、验证码、登录、隐私说明均纵向排列）
  - `WebTaskActivity` 改为竖屏手机布局：顶部状态栏 + 上方桌面聊天页缩略实时预览卡片 + 下方实时运行日志卡片（滚动显示最近 40 条日志并自动滚到底部）
  - 任务页 WebView 在竖屏 Activity 中仍按 1067×480dp 的桌面视口布局，再等比缩小渲染到预览卡片，保持抖音桌面聊天页 DOM、列表滚动容器和会话选择器与横屏时一致
- 自动向下翻页识别（修复只续上 8 个）：
  - 根因：`WebTaskActivity` 给脚本传入 `maxFriends=8`，并且脚本只扫描 7 次 0.85 屏、只用 `scrollTop` 一种滚动方式，容易漏掉列表下方或懒加载出来的火花会话
  - `spark_web.js` 将上限提升到 100 位；`getListContainer()` 更稳健地从首/尾会话项向上及全页查找可滚动容器
  - 扫描前回到列表顶部，最多向下翻 120 页：同时使用设置 `scrollTop` + 派发 `scroll` 事件、派发 `WheelEvent`、把当前最后一项 `scrollIntoView({block:"end"})`，到底部后等待懒加载并连续两轮无新增才结束；日志逐页显示「向下翻页第 N 页：累计发现带火花会话 X 个」
  - `findConversationAnywhere()` 同步支持全量向下翻页查找，不再只翻 8 页；任务超时放宽到 15 分钟，脚本全局超时 14 分钟

### 手机号验证码登录（不再扫码）

- 删除二维码轮询脚本 `assets/qr_poll.js`；登录方式由扫码改为原生界面输入手机号与短信验证码
- `DouyinWebActivity` 重写为 MIUIX 竖屏双卡片页面（上方说明与实时状态，下方手机号/验证码表单）：
  - 左侧：说明与实时状态（加载中 / 请输入手机号 / 正在发送验证码 / 验证码已发送 / 正在登录 / 登录成功 / 失败提示）
  - 右侧：手机号输入框 + 「获取验证码」按钮（60 秒倒计时后变为「重新获取」）+ 验证码输入框 + 「登录」按钮
  - 手机号限定 11 位数字、验证码限定 6 位数字；修改手机号后自动重置已发送状态；发送验证码与登录分别有超时保护
  - 登录页仍由屏幕背后的全屏 WebView 真实加载抖音官方 `https://www.douyin.com/chat`（只拦截拖慢加载的 applog 统计脚本），保留官方 `challenge` / `ticket_guard` / `get_sec_ts` / `x-tt-session-dtrait` 风控链路
- 新增 `assets/sms_login.js`（`window.__SK__` 控制器）：
  - `state()` 返回官方弹窗是否出现、验证码登录表单是否就绪、按钮文案、错误文案、安全验证提示等
  - `openSmsTab()` 点击官方登录弹窗的「验证码登录」标签
  - `clickSend(phone)` 用原生 setter 写入官方手机号输入框并点击「获取验证码」，由官方页面自行执行 challenge 与 `/passport/web/send_code/`
  - `submit(phone, code)` 写入官方验证码输入框并点击「登录」，由官方页面自行请求 `/passport/web/sms_login/` 并写入 Cookie
  - 首页兜底自动点击右上角「登录」按钮
- 登录可靠性与兜底：
  - `/chat` 页面加载完成但 8 秒内没有弹出登录框时，自动切到官方首页并点击右上角「登录」
  - 主页面超时或加载失败时显示「登录页加载失败」与「重试加载」，不再无限转圈
  - 发送验证码成功以按钮文案变为「xxs后重新发送」为准；失败 / 安全验证 / 网络异常给出明确提示
  - 登录失败识别官方页面错误文案；登录成功通过本机 Cookie（`sessionid` / `sessionid_ss` / `sid_tt`）判断并自动返回
  - 已登录时主界面可点「重新登录」清除本机登录状态并重新加载官方登录页
- `MainActivity` / `WebTaskActivity` 文案同步改为「手机号登录抖音」「手机号验证码登录」，移除所有扫码相关提示
- 真机修复（登录页一直转圈 / 骨架屏后超时）：
  - 根因：Android WebView 即使设置了桌面 UA，`navigator.userAgentData.mobile` 仍为 `true`，同时 meta viewport 会把页面放大成移动视口，抖音网页版前端因此判定为移动设备，只渲染「抖音聊天」骨架屏，不创建登录弹窗
  - `WebViewSetup` 拦截 `www.douyin.com` 主文档 HTML，用桌面请求头重新拉取并保留 `Set-Cookie` 到本机 CookieManager，在 `<head>` 顶部注入脚本把 `navigator.userAgentData.mobile` 伪装为 `false`、`platform` 伪装为 `Windows`；同时去掉响应 CSP 与页面 CSP meta 以允许内联脚本先于业务脚本执行
  - `WebViewSetup` 关闭 `setUseWideViewPort` / `setLoadWithOverviewMode` / 缩放，按桌面视口（约 1000×480 CSS 像素）布局
  - 登录页与任务页都接入该主文档拦截；超时提示附带当前 URL、readyState 和页面文字诊断
- 二次身份验证修复（真机输入验证码点「登录」后转圈 22 秒报登录超时）：
  - 根因：抖音对短信登录返回「身份验证」弹窗（`为保障账号安全，请先完成身份验证，以确保为本人操作`，可选「手机刷脸验证」或「使用原设备扫码」），原错误关键词只匹配「安全验证」，识别不到该提示，于是一直等到 22 秒统一超时报「登录超时」
  - `sms_login.js` 新增 `IDENTITY_RE` 与 `needVerify` / `verifyText` 状态，错误关键词补充 `账号安全`、`身份验证`、`刷脸验证`、`原设备扫码`
  - `DouyinWebActivity` 新增 `ST_VERIFY` 状态：识别到身份验证后取消登录超时，自动把官方 WebView 切到前台并显示顶部说明条，直接展示抖音官方验证二维码；支持系统返回键 / 顶部「返回」回到原生界面，原生页按钮变为「显示验证页」可再次打开
  - 用户用抖音 APP 扫码（同一台手机可先截图，再用「扫一扫 → 相册」选择截图）完成刷脸 / 原设备验证后，官方页面自动继续登录并写入 Cookie，`cookiePoll` 检测到 `sessionid` 后自动完成登录

### 续火花自动识别（无需好友备注）

- `MainActivity` 移除「好友备注」输入框与必填校验，改为说明「自动识别火花会话」
- `WebTaskActivity` 不再读取好友名，直接注入自动识别脚本；任务超时放宽到 120 秒，支持依次处理多位火花好友
- `assets/spark_web.js`：
  - 扫描会话列表 `[data-e2e="conversation-item"]` 内的 `.commonStreaknormalText` 等火花天数标识，自动滚动列表收集更多会话
  - 列表无火花标识时兜底逐个打开最近 6 个会话，读取右侧标题栏 `.commonStreaknormalText` 判断火花天数
  - 识别结果按火花天数从高到低排序，默认最多依次发送 8 位；每两位之间间隔 1.8 秒
  - 打开会话后校验右侧聊天标题与识别昵称一致，防止发错人
  - 适配 Slate 输入框（`div[data-slate-editor="true"][contenteditable="true"]`），`execCommand('insertText')` 写入、Enter 发送，未清空时回退点击发送按钮并校验发送结果
  - 运行日志列出识别到的火花会话（昵称 + 天数）以及失败原因
- 版本号统一为 `versionCode 1` / `versionName 1.0`