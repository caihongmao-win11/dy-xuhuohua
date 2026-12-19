<p align="center">
  <img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" width="132" alt="dy-xuhuohua 图标">
</p>

<h1 align="center">dy-xuhuohua · 续火花助手</h1>

<p align="center">
  <strong>免无障碍 · 本地登录 · 自动识别 · 跳过群聊 · 每日定时 · Android / Windows</strong><br>
  在 Android / Windows 内嵌抖音网页版，自动完成一对一好友的每日续火花。
</p>

<p align="center">
  <img alt="Android" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white">
  <img alt="Windows" src="https://img.shields.io/badge/Windows-10%2F11%20x64-0078D6?logo=windows&logoColor=white">
  <img alt="Java" src="https://img.shields.io/badge/Java-17-orange?logo=openjdk&logoColor=white">
  <img alt="Version" src="https://img.shields.io/badge/version-1.4-3482FF">
  <img alt="Package" src="https://img.shields.io/badge/package-com.rainbowcat.dyxuhuohua-555">
  <img alt="APK" src="https://img.shields.io/badge/APK-~180_KB-brightgreen">
  <img alt="License" src="https://img.shields.io/badge/license-MIT-blue">
</p>

> [!IMPORTANT]
> **非官方声明**：本项目为个人学习、研究与技术交流用途的开源项目，与抖音、字节跳动及其关联公司**没有任何隶属、合作、授权、赞助或背书关系**。
>
> **使用前请阅读文末《免责声明与使用协议》**。自动化操作第三方网页可能违反平台用户协议，并可能触发账号风控、验证码、功能限制或封禁；所有使用风险由使用者自行承担。

---

## 📖 项目简介

**dy-xuhuohua（续火花助手）** 是一个运行在 Android 手机与 Windows 电脑上的本地自动化工具。它不依赖无障碍服务，而是通过 App 内置的 WebView（Windows 版使用 Microsoft Edge WebView2）加载抖音官方网页版 `/chat`，在 Android 端可用手机号 + 短信验证码完成登录，在 Windows 端可直接在内嵌浏览器登录；登录状态仅保存在本机，之后每日定时自动执行续火花任务。两端共用 `shared/spark_web.js` 自动化脚本，同一仓库、同一版本号同步发布。

App 会自动回到聊天列表顶部，一页一页向下翻页扫描带火花天数标识的一对一好友会话；识别群聊后自动跳过，不会给群聊发送任何消息，也不把群聊计入好友总数。识别完成后，任务按火花天数从高到低依次打开会话、校验聊天标题、通过群聊安全闸、写入文案并发送。

整个流程**只在本机运行**：登录 Cookie 保存在本机 WebView，设置与 API Key 保存在 App 私有 SharedPreferences（`allowBackup=false`），不收集、不上传用户数据。

---

## ✨ 核心亮点

| 特性 | 说明 |
| --- | --- |
| 🚫 **无需无障碍** | 不申请无障碍服务、不读取屏幕节点，不依赖 Auto.js / 自动点击器 |
| 🔐 **App 内验证码登录** | 原生竖屏登录界面输入手机号和 6 位短信验证码，Cookie 仅保存在本机 WebView |
| 🎯 **自动识别火花好友** | 扫描聊天列表的火花天数标识，自动定位带火花的一对一好友，无需填写好友名或提前置顶 |
| 🛡️ **自动跳过群聊** | 标题后缀、群聊 DOM 属性、群聊头像结构等多重过滤 + 发送前群聊安全闸，群聊不识别、不计数、不发送 |
| 📜 **完整列表翻页** | 支持虚拟列表滚动、滚轮事件、懒加载等待与持续触发加载，实测可完整识别 27 位一对一好友 |
| 🔢 **好友总数停止阈值** | 可填 0–100 位火花好友总数，找齐后立即停止向下识别，避免一直向下翻页 |
| 🧑‍🤝‍🧑 **空白昵称好友支持** | 昵称仅含零宽字符或空格的好友不会被误丢弃，日志中显示为「空白昵称好友」 |
| 🕒 **每日定时 + 随机延迟** | 精确闹钟到点触发，支持 0–180 分钟随机延迟，开机 / 应用更新后自动恢复 |
| 🔓 **锁屏直接执行** | 任务页显示在锁屏之上并自动亮屏，无需解锁即可完成任务 |
| ✍️ **本地 / AI 双文案** | 本地备用文案随机抽取；可选 OpenAI 兼容接口生成文案，失败自动回退本地文案 |
| 🎨 **统一 HyperOS / MIUIX 风格** | Android 与 Windows 均为浅灰背景 + 大圆角卡片 + `#3482FF` 主题蓝 + 胶囊按钮；v1.4 Windows 界面整体重做，加入顶部工具栏、圆角输入框、自绘开关与分区卡片 |
| 🚪 **双端退出登录 / 更换账号** | Android 设置页「账号与登录」与 Windows 侧栏「退出登录」均可清除本机登录 Cookie 与网页缓存，随后直接打开登录页更换其他抖音账号 |
| 🖥️ **Windows 界面修复** | 修复 Windows 版右侧「说明与关于」按钮被裁剪、只露出一条边且调整窗口无效的问题，功能入口改为网格布局并完整显示 |
| 🧭 **底部导航栏 + 设置页** | 首页 / 设置双入口；设置页集成关于软件、快速说明、官网、GitHub、作者信息、关闭按钮与更新日志 |
| 💬 **QQ 交流群直达** | 设置页展示 QQ 交流群 `1138412014`，点击直接跳转 QQ 加群；未安装 QQ 时自动复制群号并提示手动搜索 |
| ☕ **软件内赞赏码** | 设置页展示作者赞赏码，点击可放大查看；赞赏完全自愿，不影响任何功能使用 |
| 🔄 **GitHub 更新检查 + 应用内更新** | 支持「每次打开软件检测更新」开关，也可手动检查；显示完整更新日志，发现新版本可**直接在应用内下载并安装 APK**，无需跳转发布页 |
| 📜 **更新日志完整显示 + 按平台过滤** | 设置页完整展示 Release 更新日志并随页面统一滚动；Android / Windows 各自只显示本平台相关与双端通用内容，自动隐藏另一平台的条目与安装包，Windows 端不再在 800 字处截断 |
| 🔔 **任务进度通知 / 超级岛** | 旧版 Android 使用普通进度通知；Android 16+ 在系统支持且允许时请求原生 Live Updates，可显示到超级岛，否则自动回退，不依赖小米开发者账号 |
| 🖥️ **Windows 桌面版** | WinForms + WebView2 单文件版，内嵌浏览器登录、自动续火花、每日定时、AI 文案、应用内下载更新、退出登录与重做后的 MIUIX 风格界面，与 Android 同仓库同版本发布 |
| 🪶 **轻量无第三方依赖** | Android 端仅使用 Framework / WebView 与系统自带 `org.json`；Windows 端依赖 WebView2，单文件发布 |

---

## 🧭 界面与体验

| 页面 | 布局与作用 |
| --- | --- |
| **首页** | 底部导航「首页 / 设置」；顶部状态卡片（登录 / 定时 / 立刻测试）、自动识别与文案、自动任务、运行权限、最近一次任务与日志；底部固定「保存设置」 |
| **设置页** | 顶部「关闭」按钮返回首页；包含版本更新卡片（检查更新 / 最新版本 / 更新日志 / 每次启动检测开关）、账号与登录（登录状态 / 退出登录）、关于软件、快速使用说明、官网与使用说明入口、作者信息、QQ 交流群与赞赏支持 |
| **登录页** | 竖屏双卡片结构：上方说明与实时状态，下方手机号 / 获取验证码 / 验证码 / 登录表单；支持二次验证官方页面扫码与「重试加载」 |
| **任务页** | 顶部状态栏 + 上方抖音桌面聊天页缩略实时预览 + 下方实时滚动运行日志；任务在锁屏上直接显示 |

- 界面采用 **HyperOS / MIUIX 设计语言**：浅灰底色、大圆角卡片、圆润开关、主题蓝 `#3482FF`。
- 应用图标使用白底橙黄火焰原图，提供 `mdpi / hdpi / xhdpi / xxhdpi / xxxhdpi` 多密度资源。

---

## 🚀 快速开始

> 完整图文操作步骤、逐项设置说明与故障排查请阅读 **[《续火花助手-使用说明.md》](续火花助手-使用说明.md)**。以下为最短上手流程。

### 1. 安装

**Android：**

1. 下载 `dy-xuhuohua-v1.4.apk` 并传到 Android 手机（需允许「安装未知来源应用」）。
2. 项目包名为 `com.rainbowcat.dyxuhuohua`，与旧版 `com.rainbowcat.sparkkeeper` 是两个独立应用；如曾安装旧版，建议先卸载，避免桌面出现两个同名图标。
3. 首次打开允许通知权限；后续可在应用内直接下载并安装新版本。

**Windows：**

1. 下载 `dy-xuhuohua-v1.4-windows-x64.exe`，双击运行（免安装单文件，需 Windows 10 1809+ / Windows 11 x64 与 Microsoft Edge WebView2 Runtime）。
2. 在左侧内嵌浏览器中登录抖音网页版，登录状态会自动保存在本机，随后即可开始续火花；侧栏会实时显示是否已登录，点击「退出登录」可清除本机登录状态并更换账号。

### 2. 登录抖音

1. 点顶部状态卡片中的 **「手机号登录抖音」**。
2. 在竖屏登录页输入抖音绑定的 11 位手机号，点 **「获取验证码」**。
3. 收到短信后填入 6 位验证码，点 **「登录」**。
4. 若提示 **「需要身份验证」**，按页面提示在官方验证页用抖音 APP 扫码完成验证；登录成功后自动返回主界面，显示绿点「已登录」。

### 3. 配置并保存

1. **火花好友总数**：可选，填你实际续火花的一对一好友人数（0–100）；填 `0` 表示不限制、扫到列表底部。
2. **本地备用文案**：一行一条，每天随机抽取一条。
3. **AI 文案生成（可选）**：展开卡片填写 API Key、API 地址与模型名；不填 Key 只使用本地文案。
4. **自动任务**：打开「启用每日自动发送」，设置发送时间与 0–180 分钟随机延迟。
5. 点底部固定按钮 **「保存设置」**。
6. 底部导航进入 **「设置」**：可查看软件信息、使用说明、官网、作者信息；在「交流与赞赏」中点击 QQ 交流群可直接跳转 QQ 加群，点击赞赏码可放大查看；打开「每次打开软件检测更新」后，每次启动会自动检查 GitHub 最新版本与更新日志，也可点「检查更新」手动检查。

### 4. 开启必要权限

在「运行权限」卡片依次开启：

- **后台弹出页面 / 显示在其他应用上层**
- **精确闹钟**
- **忽略电池优化 / 电池优化无限制**
- **通知权限**（显示任务完成 / 失败结果）

小米 / 澎湃 OS（HyperOS）建议额外设置：允许自启动、允许后台弹出界面、省电策略设为无限制、最近任务卡片加锁。

### 5. 立即测试

点击顶部状态卡片里的 **「立即测试」**，确认任务页日志显示识别好友并发送成功，再依赖每日定时任务。

---

## ⚙️ 配置说明

### 自动识别与文案

| 设置项 | 范围 | 说明 |
| --- | --- | --- |
| 自动识别火花会话 | 固定开启 | 无需填写好友名；自动扫描聊天列表火花标识，仅识别一对一好友，群聊自动跳过 |
| 火花好友总数 | 0–100，默认 0 | 填写 1–100 时，识别到该数量的一对一火花好友立即停止继续向下翻页；填 0 时扫描到列表底部并持续等待懒加载，长时间无新增才结束 |
| 本地备用文案 | 多行文本 | 一行一条；每天随机抽取一条，AI 失败或未配置时使用 |
| AI 文案生成（可选） | 折叠设置 | API Key、API 地址（默认 DeepSeek）、模型名；API Key 仅保存在本机私有 SharedPreferences，不写入日志 |

### 自动任务

| 设置项 | 说明 |
| --- | --- |
| 启用每日自动发送 | 打开并保存后创建每日定时任务 |
| 发送时间 | 每日触发基准时间 |
| 随机延迟 | 0–180 分钟，避免每天固定时间操作；由 `AlarmManager.setExactAndAllowWhileIdle` 精确调度 |

### AI 文案接口（可选）

填写 API Key 后，每次发送前调用 OpenAI 兼容 `/chat/completions` 接口生成当天短文案；失败 / 超时 / 空返回自动回退本地文案并写入日志。

| 服务 | API 地址 | 模型示例 |
| --- | --- | --- |
| DeepSeek（默认） | `https://api.deepseek.com/chat/completions` | `deepseek-chat` |
| OpenAI | `https://api.openai.com/v1/chat/completions` | `gpt-4o-mini` |
| 硅基流动 | `https://api.siliconflow.cn/v1/chat/completions` | 例如 `Qwen/Qwen2.5-7B-Instruct` |

- API 地址支持 base 地址、`/v1` 地址或完整 `/chat/completions` 地址，App 会自动补全。
- API Key 以明文保存在本机私有 SharedPreferences（`allowBackup=false`），请勿在公共设备或共享手机上使用自己的 Key。

---

## 🧠 工作原理

```mermaid
flowchart TD
    A[AlarmManager 每日定时 + 随机延迟] --> B{已授权悬浮窗?}
    B -- 否 --> B1[通知提醒授权]
    B -- 是 --> C[WakeLock 亮屏 / WebTaskActivity 显示在锁屏之上]
    C --> D[WebView 打开 douyin.com/chat 复用本机 Cookie]
    D --> E{已登录?}
    E -- 否 --> E1[通知：请先在 App 内用手机号验证码登录]
    E -- 是 --> F[准备文案：AI 生成失败回退本地随机]
    F --> G[扫描会话列表火花标识并自动翻页（跳过群聊）]
    G --> H{识别到火花好友?}
    H -- 否 --> H1[兜底逐个打开最近会话（跳过群聊）读取右侧火花天数]
    H -- 是 --> I[按火花天数从高到低排序]
    H1 --> I
    I --> J[校验聊天标题一致 + 群聊安全闸复核 → Slate 输入框写入文案 → Enter 发送]
    J --> K[校验输入框清空 → 下一位或完成通知 + 日志]
```

### 手机号验证码登录链路

```mermaid
sequenceDiagram
    participant UI as 原生 MIUIX 验证码登录界面
    participant JV as DouyinWebActivity 状态机
    participant WV as 背后 WebView（官方 douyin.com/chat）
    participant DY as 抖音官方页面与风控 SDK
    UI->>JV: 输入手机号并点「获取验证码」
    JV->>WV: evaluateJavascript 调用 sms_login.js clickSend(phone)
    WV->>DY: 点击「验证码登录」标签、写入官方手机号输入框、点「获取验证码」
    DY->>DY: 官方 challenge → POST /passport/web/send_code/ 发送短信
    WV-->>JV: state() 返回 codeBtnText（变为「59s后重新发送」）或错误文案
    UI->>JV: 输入 6 位验证码并点「登录」
    JV->>WV: sms_login.js submit(phone, code)
    WV->>DY: 写入官方验证码输入框并点击「登录」
    DY->>DY: 官方 POST /passport/web/sms_login/ 并写入 sessionid Cookie
    JV->>WV: 轮询 CookieManager（sessionid / sessionid_ss / sid_tt）
    WV-->>UI: 检测到登录 Cookie → 保存并返回主界面
```

### 自动识别与防误发流程

1. **会话列表扫描**：每次任务开始回到聊天列表顶部，等首批数据加载稳定后，使用容器滚动 + 滚轮事件 + 最后一项滚入视图，一页一页向下扫描。
2. **懒加载等待**：到达当前已加载列表底部后，持续等待并轻微上下滚动触发加载；设置目标人数时最多等 15 秒，未设置时最多等 9 秒，最多翻 180 页，直到长时间无新增才结束。
3. **火花好友筛选**：读取会话项中的火花天数标识（`.commonStreaknormalText` 等选择器），仅保留带火花的一对一好友。
4. **群聊过滤**：通过以下多重规则识别并跳过群聊，群聊火花不进入待发送列表，也不占用「火花好友总数」名额：
   - 标题末尾带成员数后缀（限制 2–1000 人，如「同学群 (12)」，避免把「昵称 (2024)」误判成群聊）；
   - 群聊 DOM 属性 / 标记（`aria-label`、`title`、`data-*`、`GroupTag`、`isGroup`、`GroupIcon`、`GroupMember` 等）；
   - 真实页面群聊头像结构：头像为 `img.commonConversationIconnoDrag` 且没有 `.commonIMAvataravatarContainer` / `.semi-avatar` 包裹。
5. **空白昵称好友**：昵称仅含零宽字符或空格的会话使用头像地址保留候选，日志显示为「空白昵称好友」。
6. **无标识兜底**：若列表完全无可读火花标识，逐个打开最近 6 个会话（跳过群聊），读取右侧聊天标题栏的火花天数。
7. **停止阈值**：设置「火花好友总数」后，识别到该数量立即停止继续翻页；填 0 则持续扫描到列表底部并等待懒加载，长时间无新增才结束；若到底仍不足目标数，会记录日志提示。
8. **发送前安全闸**：打开会话后校验聊天标题与识别昵称一致；对空白昵称校验选中项 / 右侧空白标题；再次检查选中会话项、右侧标题栏与右侧群聊专属界面，确认是一对一好友后才写入文案。
9. **发送与排序**：按火花天数从高到低依次处理，最多 100 位；使用 Slate 输入框 `execCommand('insertText')` 写入文案，Enter 发送，未清空时回退点击发送按钮；每位好友之间间隔 1.8 秒，任务总超时 15 分钟。

---

## 🔀 手机号验证码登录与兜底

- **原生界面 + 官方链路**：原生竖屏登录页输入手机号 / 验证码；背后 WebView 真实加载抖音官方 `/chat` 登录弹窗，由 `shared/spark_web.js` 操作官方「验证码登录」表单，保留官方 `challenge` / `ticket_guard` / `get_sec_ts` / `x-tt-session-dtrait` 风控链路。
- **桌面视口伪装**：Android WebView 即使使用桌面 UA，`navigator.userAgentData.mobile` 仍可能为 `true`，导致抖音网页版只渲染移动端「抖音聊天」骨架屏。`WebViewSetup` 拦截 `www.douyin.com` 主文档并注入伪装脚本（`userAgentData.mobile=false`、`platform=Windows`），关闭 wide viewport / overview 缩放，按约 1000×480 CSS 像素桌面视口布局。
- **流程兜底**：`/chat` 页面 8 秒未出现登录弹窗时自动切换到官方首页点击「登录」；页面加载失败显示「登录页加载失败」和「重试加载」；发送验证码与登录分别有超时保护；发送验证码按钮 60 秒倒计时后可重发；修改手机号自动重置已发送状态。
- **二次身份验证**：短信登录后若抖音要求刷脸 / 原设备扫码，App 自动打开官方验证页展示二维码；可用另一台手机扫码，或同一台手机截图后从抖音「扫一扫 → 相册」选择截图继续验证。
- **登录状态**：通过本机 Cookie（`sessionid` / `sessionid_ss` / `sid_tt`）判断登录成功并自动返回；已登录时首页登录按钮显示「切换账号」，也可在设置页「账号与登录」点击「退出登录」清除本机登录 Cookie 与网页缓存后更换其他账号。

---

## 🔐 权限与隐私

| 权限 | 用途 | 不授权的后果 |
| --- | --- | --- |
| `INTERNET` | 加载抖音网页版、调用你配置的文案 API | 无法登录或发送 |
| `SYSTEM_ALERT_WINDOW`（显示在其他应用上层 / 后台弹出页面） | 锁屏和后台弹出任务页 | 定时任务无法显示页面，自动发送失败 |
| `SCHEDULE_EXACT_ALARM`（精确闹钟） | 准时触发每日任务 | 定时可能延迟或不准 |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`（忽略电池优化） | 防止系统后台杀进程 | 定时任务可能不执行 |
| `POST_NOTIFICATIONS` | 显示进度 / 完成 / 失败通知 | 收不到结果通知（任务本身仍可运行） |
| `POST_PROMOTED_NOTIFICATIONS` | Android 16+ 在系统允许时请求 Live Updates / 超级岛进度展示 | 自动回退普通进度通知 |
| `REQUEST_INSTALL_PACKAGES` | 应用内直接下载更新后调起系统安装器 | 无法完成应用内安装更新 |
| `WAKE_LOCK` | 任务期间保持亮屏 / CPU 唤醒 | 锁屏任务可能中断 |
| `RECEIVE_BOOT_COMPLETED` | 开机 / 应用更新后恢复定时 | 重启后需手动重新保存设置 |

**隐私说明：**

- 不申请无障碍服务，不读取屏幕节点，不收集或上传任何用户数据。
- 登录 Cookie 仅保存在本机 WebView；设置和 API Key 仅保存在 App 私有 SharedPreferences（`allowBackup=false`）。
- 联网仅访问抖音网页版（`www.douyin.com`）、你主动配置的文案 API 地址，以及在设置中检查更新时访问的 GitHub API / Releases 公开信息（不发送任何用户数据）。
- 登录页只拦截拖慢加载的 applog 统计脚本，不影响官方登录与风控请求。

---

## 📦 安装包与兼容性

- **应用名**：续火花助手
- **项目名 / 仓库名**：`dy-xuhuohua`
- **包名**：`com.rainbowcat.dyxuhuohua`
- **版本**：v1.4（Android `versionCode=5` / `versionName=1.4`；Windows v1.4）
- **最低系统**：Android 8.0（API 26）；Windows 10 1809+ / Windows 11 x64
- **目标 SDK**：Android 14（API 34）
- **APK 大小**：约 180 KB（含多密度图标与矢量图标，无第三方 SDK）
- **Windows 安装包**：`dy-xuhuohua-v1.4-windows-x64.exe`（自包含单文件版，约 70 MB，需 WebView2 Runtime）
- **签名状态**：Android 已使用 APK Signature Scheme v2 签名，与 v1.2 保持同一签名，可直接覆盖升级

> 与旧版 `com.rainbowcat.sparkkeeper` 是两个独立应用；升级安装新包后需要重新用手机号验证码登录一次。

---

## 🛠️ 构建

要求：**JDK 17**、**Android SDK 34**、**Gradle 8.9**（或 Android Studio Ladybug+）。

```bash
# 命令行构建（需配置 ANDROID_HOME 与 JDK 17）
./gradlew assembleDebug
# 产物：app/build/outputs/apk/debug/app-debug.apk
```

也可以直接使用 Android Studio 打开仓库根目录同步构建。Android 端无第三方依赖，仅使用 Android Framework 与系统自带 `org.json`。

**Windows 版构建**（要求 .NET 8 SDK）：

```powershell
.\windows\build.ps1
# 产物：dist/dy-xuhuohua-v1.4-windows-x64.exe
```

---

## 📁 项目结构

```text
dy-xuhuohua/
├── shared/
│   └── spark_web.js                    # Android / Windows 共用自动识别与发送脚本
├── windows/
│   ├── DyXuhuohua.Windows.csproj       # WinForms + WebView2 项目
│   ├── MainForm.cs                     # 内嵌浏览器、任务、定时、更新与 MIUIX 风格设置界面
│   ├── UiControls.cs                   # HyperOS / MIUIX 风格自绘控件（圆角卡片、胶囊按钮、开关等）
│   ├── ReleaseNotesFilter.cs           # Windows 更新日志平台过滤与 Markdown 纯文本整理
│   ├── AppSettings.cs                  # 本机设置持久化
│   ├── Program.cs                      # 入口与崩溃日志
│   ├── build.ps1                       # Windows 单文件发布脚本
│   └── README.md                       # Windows 版说明
├── app/
│   ├── build.gradle
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── assets/
│       │   └── sms_login.js             # 官方登录弹窗验证码登录控制脚本
│       ├── java/com/rainbowcat/dyxuhuohua/
│       │   ├── MainActivity.java        # 首页、底部导航与权限引导
│       │   ├── SettingsPage.java        # 设置页：关于、说明、官网、作者、QQ 群、赞赏与完整更新日志
│       │   ├── UpdateChecker.java       # GitHub Releases 更新检查、APK 资源解析、Atom 备用源
│       │   ├── ReleaseNotesFilter.java  # Android 更新日志平台过滤与 Markdown 纯文本整理
│       │   ├── UpdateDownloader.java    # 应用内 APK 下载与进度回调
│       │   ├── UpdateInstaller.java     # 安装器 Intent 与未知来源授权
│       │   ├── UpdateFileProvider.java  # 更新 APK 只读 ContentProvider
│       │   ├── DouyinWebActivity.java   # 竖屏手机号验证码登录页
│       │   ├── WebTaskActivity.java     # 锁屏任务页与自动发送调度
│       │   ├── WebViewSetup.java        # WebView 桌面视口 / UA 伪装 / Cookie
│       │   ├── AiMessageGenerator.java  # OpenAI 兼容文案生成
│       │   ├── AlarmScheduler.java      # 定时调度
│       │   ├── AlarmReceiver.java       # 闹钟广播接收
│       │   ├── BootReceiver.java        # 开机 / 更新恢复
│       │   ├── TaskLog.java             # 运行日志
│       │   └── TaskNotifier.java        # 系统通知：普通进度通知 + Android 16+ Live Updates
│       └── res/
│           ├── drawable/                 # 底部导航与设置页矢量图标（含 QQ群 / 赞赏图标）
│           ├── drawable-nodpi/donate_qr_code.webp # 裁剪版赞赏码（700×700）
│           ├── mipmap-mdpi/ic_launcher.png
│           ├── mipmap-hdpi/ic_launcher.png
│           ├── mipmap-xhdpi/ic_launcher.png
│           ├── mipmap-xxhdpi/ic_launcher.png
│           └── mipmap-xxxhdpi/ic_launcher.png
├── build.gradle
├── settings.gradle
├── gradle.properties
├── docs/                                 # GitHub Pages 官网
├── CHANGELOG.md
├── 续火花助手-使用说明.md
└── README.md
```

### 模块职责

| 模块 | 文件 | 职责 |
| --- | --- | --- |
| 界面与配置 | `MainActivity.java` | 首页、底部导航、权限引导、登录状态 / 定时状态与日志展示 |
| 设置与更新 | `SettingsPage.java` / `UpdateChecker.java` / `ReleaseNotesFilter.java` / `UpdateDownloader.java` / `UpdateInstaller.java` / `UpdateFileProvider.java` | 设置页、按平台过滤的完整更新日志、应用内下载与安装 APK、检查更新 |
| 手机号登录 | `DouyinWebActivity.java` | MIUIX 竖屏登录页：手机号 / 验证码输入、状态机、轮询 Cookie |
| 官方弹窗控制 | `assets/sms_login.js` | 切换「验证码登录」标签、写入手机号 / 验证码、点击获取验证码 / 登录 |
| 定时任务页 | `WebTaskActivity.java` | 锁屏显示的任务 Activity：加载 `/chat`、注入脚本、准备文案、超时与结果处理 |
| 自动识别与发送 | `shared/spark_web.js` | Android / Windows 共用：登录检测、群聊过滤与安全闸、火花识别与滚动扫描、标题校验、Slate 输入与发送、进度回调 |
| WebView 配置 | `WebViewSetup.java` | 桌面 UA、桌面视口、主文档 UA-CH 伪装注入、Cookie 持久化、统计 SDK 本地桩 |
| AI 文案生成 | `AiMessageGenerator.java` | 调用 OpenAI 兼容 `/chat/completions` 接口 |
| 定时调度 | `AlarmScheduler.java` / `AlarmReceiver.java` / `BootReceiver.java` | 计算触发时间、启动任务页、开机 / 更新恢复 |
| 通知与日志 | `TaskNotifier.java` / `TaskLog.java` | 普通进度通知 / Android 16+ Live Updates、结果通知、App 内实时日志 |
| Windows 版 | `windows/MainForm.cs` / `AppSettings.cs` | 内嵌 WebView2、手动 / 定时续火花、AI 文案、应用内检查更新与下载、本机设置持久化 |

---

## 🧪 已知限制

- 抖音网页版前端结构、class 名称或接口随时可能调整；若页面改版，选择器可能需要同步更新。
- 自动化操作存在平台风控与账号风险；本工具不提供任何绕过风控、批量营销或防封保证。
- 火花是否延续取决于**双方**每天互发消息，本工具只负责你这一侧的发送。
- 部分系统（尤其是 MIUI / HyperOS、ColorOS、OriginOS）对后台弹出、自启动和电池优化限制较严格，需要按使用说明完成权限配置。
- AI 文案属于可选功能，需要自备可用的 OpenAI 兼容 API Key；失败时会自动回退本地备用文案。

---

## 💬 交流与支持

- **QQ 交流群**：`1138412014`（App 设置页点击「QQ 交流群」可直接跳转加群）
- **项目官网**：<https://caihongmao-win11.github.io/dy-xuhuohua/>
- **作者抖音主页**：<https://v.douyin.com/VdndDerqsF4/>
- 如果项目帮到了你，可在 App 设置页或官网扫码赞赏支持；赞赏完全自愿，不影响任何功能使用。

---

## 📚 文档

- **[续火花助手-使用说明.md](续火花助手-使用说明.md)**：完整图文式操作教程、设置说明、日志解读、常见问题排查与免责声明。
- **[CHANGELOG.md](CHANGELOG.md)**：版本更新与修复记录。

---

## 📄 License

本项目基于 [MIT License](LICENSE) 开源。使用、复制、修改或分发本项目即表示你已阅读并同意下方免责声明与使用协议；如不同意，请停止使用并删除本项目副本。

---

## ⚠️ 免责声明与使用协议

> **请在使用、下载、编译或分发本项目前完整阅读本声明。一旦使用，即表示你已理解并同意以下全部内容。**

**一、非官方项目**

本项目为个人学习、研究与技术交流用途的开源项目，与抖音、字节跳动及其关联公司无任何隶属、合作、授权、赞助或背书关系；“抖音”等名称、商标、界面及内容的权利归其权利人所有。

**二、合规义务**

你应自行遵守所在国家/地区的法律法规、监管规定以及抖音的用户协议、社区规则、隐私政策等第三方条款。不同地区和账号类型的规则可能不同；如平台协议不允许自动化操作、脚本或其他方式，请立即停止使用本项目。不得将本项目用于商业营销、批量引流、骚扰好友、发送垃圾信息、诈骗、虚假流量、侵犯隐私、绕过平台安全/风控机制或其他违法违规、侵权用途。

**三、账号与第三方风险**

自动化操作第三方网页可能触发平台风控、验证码、消息发送失败、功能限制、账号封禁、数据或会话丢失等后果，相关风险与损失由使用者自行承担。本项目仅按你的指令在你的设备本地运行，登录 Cookie 仅存本机，但你必须自行保护账号、设备、网络与本地数据安全。

**四、无担保**

本项目按“现状”（AS IS）提供，不附带任何明示或默示担保，包括但不限于适销性、特定用途适用性、不侵权、持续可用性、准确性、无错误或无中断。第三方网页、接口、界面和平台规则可能随时变更，作者不保证项目持续兼容或可用。

**五、责任限制**

在法律允许的最大范围内，作者、贡献者、维护者及发布者均不对因使用或无法使用本项目产生的任何直接、间接、附带、特殊、惩罚性、示范性或后果性损失承担责任，包括但不限于账号封禁/降权、数据丢失、利润或商誉损失、第三方索赔、平台投诉、行政处理或诉讼费用。如果适用法律不允许排除或限制某些责任，则在法律允许的最小范围内承担责任。

**六、使用者责任与赔偿**

因你违反法律法规、本声明、第三方平台规则或侵犯他人合法权益，或因你使用/滥用本项目而引发的任何投诉、举报、索赔、诉讼、处罚、损失或费用，由你自行承担；在法律允许的范围内，你应使作者、贡献者、维护者及发布者免受损害并承担相应赔偿。

**七、停止使用与下架**

如你不再同意本声明，或收到平台、监管机构、权利人的通知/要求，应立即停止使用并删除本项目副本；如本项目由你公开分发，应及时停止分发并下架相关页面/仓库。

**八、声明解释**

本声明不构成法律意见，也不能保证完全免除责任；其解释与执行以适用法律为准。本声明中任何条款被认定无效或不可执行的，不影响其余条款的效力。

---

<p align="center">
  <sub>本项目仅用于 Android / Windows 自动化学习与个人研究；火花需要双方每天互发消息才有效，本工具只负责“你这一侧”。</sub>
</p>