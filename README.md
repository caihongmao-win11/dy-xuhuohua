# 续火花助手 · dy-xuhuohua（v1.0）

![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Java](https://img.shields.io/badge/Language-Java-orange?logo=openjdk&logoColor=white)
![License](https://img.shields.io/badge/License-MIT-blue)
![Version](https://img.shields.io/badge/version-1.0-blue)

一个基于 **App 内嵌抖音网页版** 的本地自动续火花工具：在 App 内用 **手机号 + 短信验证码** 登录一次（Cookie 仅保存在本机 WebView），之后每天定时自动打开抖音聊天页，**自动识别带火花的一对一好友会话（自动跳过群聊）**并发送一条随机文案（可选 AI 生成），最后记录结果并通知。界面采用 **HyperOS / MIUIX 风格**：浅灰背景、大圆角卡片、HyperOS 蓝 `#3482FF` 主色、底部固定保存按钮。

> **不需要无障碍服务，也不需要锁屏 PIN**。定时任务通过「显示在其他应用上层」权限在锁屏上直接弹出任务页完成发送。
>
> **仅用于 Android 自动化学习与个人研究。** 自动化操作第三方网页可能违反平台用户协议，存在账号风控风险；火花需要双方每天互发消息才有效，本工具只负责你这一侧。

## ✨ 功能特性

- 🔐 **原生手机号验证码登录界面**：不再需要扫码。原生 MIUIX 竖屏手机页面直接输入手机号、收短信验证码；背后仍由全屏 WebView 真实加载抖音官方 `https://www.douyin.com/chat` 登录弹窗（只拦截拖慢加载的 applog 统计脚本），由 `assets/sms_login.js` 驱动官方弹窗里的「验证码登录」标签、手机号输入框、获取验证码、验证码输入框和登录按钮，保留官方 `challenge` / `ticket_guard` / `get_sec_ts` / `x-tt-session-dtrait` 风控链路
- 🖥️ **桌面视口伪装（解决真机只出骨架屏）**：Android WebView 即使改了桌面 UA，`navigator.userAgentData.mobile` 仍为 `true`，抖音网页版会进入移动分支、只渲染「抖音聊天」骨架屏，登录弹窗永远不出现。v1.0 在 `WebViewSetup` 拦截 `www.douyin.com` 主文档并在页面脚本前注入伪装脚本（`userAgentData.mobile=false`、`platform=Windows`），同时关闭 wide viewport / overview 缩放，按约 1000×480 CSS 像素桌面视口布局，并保留响应 Cookie
- 🧩 **登录流程与兜底**：`/chat` 页面 8 秒内未出现登录弹窗会自动切到官方首页并点击右上角「登录」；页面超时给出错误和「重试加载」而不是无限转圈；发送验证码与登录分别有超时、倒计时（60s 后重发）、手机号修改重置、验证码错误 / 网络异常 / 安全验证提示；**如果短信登录后抖音要求二次身份验证（手机刷脸 / 原设备扫码），自动识别并打开官方验证页展示二维码**，用户用抖音 APP 扫码（同一台手机可截图后从「扫一扫 → 相册」选择）即可继续登录，不再误报登录超时；已登录时提供「重新登录」清除本机 Cookie 后切换账号
- 🎯 **续火花自动识别（无需填好友名，自动跳过群聊）**：自动扫描聊天列表中的火花天数标识（`.commonStreaknormalText` 等选择器），**仅识别一对一好友，群聊会话一律跳过（群火花不参与识别计数和发送）**；通过群名末尾成员数后缀（如「同学群 (12)」）、群聊 DOM 属性/标记以及真实群聊头像结构（无好友头像容器的 `img.commonConversationIconnoDrag`）识别群聊，打开会话后再做一次右侧标题栏与群聊专属界面的安全闸复核；支持空白昵称好友（日志显示「空白昵称好友」）；**自动回到顶部并一页页向下翻页扫描**（滚动容器 + 滚轮事件 + 最后一项滚入视图 + 到达当前底部后持续等待并轻微上下滚动触发懒加载，最多 180 页），日志逐页显示累计识别数量；**可填「火花好友总数」作为停止阈值**，识别到设定数量立即停止向下翻页并开始发送（填 0 则扫到当前列表底部并持续等待懒加载，长时间无新增才结束；群聊不计入数量）；列表无标识时逐个打开最近会话（同样跳过群聊）读取右侧标题栏火花天数作为兜底；按火花天数从高到低依次发送，最多 100 位，任务总超时 15 分钟
- 🛡️ **防发错人 / 防发错群**：打开会话后校验右侧聊天标题与识别到的昵称一致才写入文案；若检测到当前会话是群聊（标题带成员数、右侧出现群聊专属界面等）直接跳过、绝不写入或发送；未确认直接跳过并记录日志
- 💬 **Slate 输入框适配**：按官方聊天输入框（`data-slate-editor`）用 `execCommand('insertText')` 写入，Enter 发送，未清空时回退点击发送按钮，发送后校验输入框是否清空
- 🎨 **MIUIX / HyperOS 风格竖屏手机界面**：主界面状态卡片、分组设置、Switch、可折叠 AI 设置、底部固定「保存设置」；登录页为竖屏双卡片（上方说明与实时状态 / 下方手机号与验证码表单）；任务页为竖屏手机样式（上方桌面聊天页缩略实时预览 + 下方实时运行日志卡片）
- 🔥 **火焰应用图标（直接使用原图）**：直接使用用户提供的白底橙黄火焰原图，提供 mdpi / hdpi / xhdpi / xxhdpi / xxxhdpi 多密度图标
- ⏰ **每日定时**：`AlarmManager.setExactAndAllowWhileIdle`，支持 0–180 分钟随机延迟；开机 / 应用更新后自动恢复
- 🔓 **锁屏直接执行**：任务页使用 `setShowWhenLocked` + `setTurnScreenOn`，显示在锁屏之上，无需解锁
- 💬 **每日文案**：本地备用文案一行一条随机抽取；填写 API Key 后优先调用 OpenAI 兼容接口生成（默认 DeepSeek），失败自动回退本地文案
- 🔔 **通知 + 日志**：完成后发系统通知；App 内实时显示每一步运行日志（识别到哪些火花会话、发送成功/失败原因、页面诊断信息）
- 🛡️ **轻权限**：不申请无障碍、不读取屏幕节点；不收集、不上传任何数据。联网仅访问抖音网页版和你配置的文案 API
- 📦 **小体积**：仅依赖 Android Framework / WebView，无第三方 SDK，APK 约 190 KB（含多密度图标）

## 📲 安装

1. 下载 `dy-xuhuohua-v1.0.apk` 传到手机安装（需要允许「安装未知来源应用」）。
2. 项目已改名为 `dy-xuhuohua`，包名为 `com.rainbowcat.dyxuhuohua`，与旧版 `com.rainbowcat.sparkkeeper` 是两个独立应用；如果手机里还装着旧版「续火花助手」，建议先卸载旧版，避免桌面出现两个同名图标。全新安装无需卸载，登录状态需要重新用验证码登录。
3. 首次打开时允许通知权限。

## 🚀 使用

1. 打开「续火花助手」，允许通知权限
2. **手机号登录抖音**：点顶部状态卡片里的「手机号登录抖音」，进入竖屏手机登录页；先点「获取验证码」，把收到的 6 位短信验证码填进「验证码」输入框，再点「登录」。如提示「需要身份验证」，在自动打开的官方验证页用抖音 APP 扫码；提示「登录成功」后自动返回，主界面显示绿点「已登录」
3. 在「自动识别与文案」卡片配置：
   - **好友备注已移除**：无需填写任何好友名，运行时自动识别带火花的一对一好友会话，群聊自动跳过
   - **火花好友总数**：可选，填你续火花好友的实际人数（0–100）；找齐这么多位后立即停止继续向下翻页，填 0 表示不限制、扫到列表底部；仅统计一对一好友，群聊自动跳过、不计数
   - **本地备用文案**：一行一条，每天随机抽一条
   - **AI 文案生成（可选）**：点开折叠项填 API Key、API 地址（默认 DeepSeek）、模型名；不填 Key 只用本地文案
4. 在「自动任务」卡片打开「启用每日自动发送」，设置发送时间与随机延迟
5. 点底部固定按钮「保存设置」
6. 在「运行权限」卡片依次开启：**后台弹出页面（显示在其他应用上层）**、**精确闹钟**、**电池优化无限制**
7. 点顶部状态卡片里的「立即测试」：竖屏显示任务页，自动向下翻页识别火花好友（自动跳过群聊）并发送文案；识别到多位好友时按火花天数从高到低依次发送（人数多时可能需要几分钟），完成后弹出通知。确认日志显示发送成功后，定时任务才算可靠

> 登录过程中不要退出页面，收到短信后填写验证码并点「登录」，登录成功会自动保存 Cookie 并返回。若提示「登录页加载失败」，检查网络后点「重试加载」（按钮会显示为「重试加载」）；多次失败可切换 Wi-Fi / 5G。若发送验证码后触发官方滑块验证，按页面提示完成或稍后重试。

### 小米 / 澎湃 OS（HyperOS）额外设置

- **自启动**：允许
- **后台弹出界面**：允许
- **省电策略**：无限制
- 最近任务卡片里给本应用**加锁**

## 💬 AI 文案配置（可选）

填写 API Key 后，每次发送前调用 OpenAI 兼容 `/chat/completions` 接口生成当天短文案；失败 / 超时 / 空返回自动回退本地文案并写日志。

| 服务 | API 地址 | 模型示例 |
| --- | --- | --- |
| DeepSeek（默认） | `https://api.deepseek.com/chat/completions` | `deepseek-chat` |
| OpenAI | `https://api.openai.com/v1/chat/completions` | `gpt-4o-mini` |
| 硅基流动 | `https://api.siliconflow.cn/v1/chat/completions` | 例如 `Qwen/Qwen2.5-7B-Instruct` |

- API 地址支持 base 地址、`/v1` 地址或完整 `/chat/completions` 地址，App 自动补全
- API Key 明文保存在本机私有 SharedPreferences（`allowBackup=false`），不会写入日志

## ⚙️ 工作原理

```mermaid
flowchart TD
    A[AlarmManager 每日定时 + 随机延迟] --> B{已授权悬浮窗?}
    B -- 否 --> B1[通知提醒授权]
    B -- 是 --> C[WakeLock 亮屏 / WebTaskActivity 显示在锁屏之上]
    C --> D[WebView 打开 douyin.com/chat 复用本机 Cookie]
    D --> E{已登录?}
    E -- 否 --> E1[通知：请先在 App 内用手机号验证码登录]
    E -- 是 --> F[准备文案：AI 生成失败回退本地随机]
    F --> G[扫描会话列表火花标识并自动滚动（跳过群聊）]
    G --> H{识别到火花好友?}
    H -- 否 --> H1[兜底逐个打开最近会话（跳过群聊）读取右侧火花天数]
    H -- 是 --> I[按火花天数排序并打开会话]
    H1 --> I
    I --> J[校验聊天标题一致 + 群聊安全闸复核 → Slate 输入框写入文案 → Enter 发送]
    J --> K[校验输入框清空 → 下一位或完成通知 + 日志]
```

### 手机号验证码登录链路（v1.0）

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

| 模块 | 文件 | 职责 |
| --- | --- | --- |
| 界面与配置 | `MainActivity.java` | 设置界面、权限引导、登录状态 / 定时状态与日志展示（无好友备注输入） |
| 手机号登录 | `DouyinWebActivity.java` | MIUIX 竖屏手机登录页：原生手机号 / 验证码输入与状态机，背后加载官方 `/chat`，调用 `window.__SK__` 发码和登录，轮询 Cookie 判断成功 |
| 官方弹窗控制 | `assets/sms_login.js` | 在官方页面内切换「验证码登录」标签、写入手机号、点击获取验证码、写入验证码、点击登录；返回表单/按钮/错误/安全验证状态；首页兜底点击「登录」 |
| 定时任务页 | `WebTaskActivity.java` | 锁屏显示的任务 Activity：加载 `/chat`、注入自动脚本、准备文案、超时与结果处理 |
| 自动识别与发送 | `assets/spark_web.js` | 登录检测、群聊过滤与发送前群聊安全闸、火花好友识别与滚动扫描、面板天数兜底、标题校验、Slate 输入、Enter 发送与校验 |
| WebView 配置 | `WebViewSetup.java` | 桌面 UA、桌面视口（关闭 wide viewport）、主文档 UA-CH 伪装注入、Cookie 持久化、登录状态检测、统计 SDK 本地桩 |
| AI 文案生成 | `AiMessageGenerator.java` | 调用 OpenAI 兼容 `/chat/completions` 接口 |
| 定时调度 | `AlarmScheduler.java` / `AlarmReceiver.java` / `BootReceiver.java` | 计算触发时间、到点启动任务页、开机 / 更新后恢复 |
| 通知与日志 | `TaskNotifier.java` / `TaskLog.java` | 系统通知、App 内实时日志 |

## 🛠️ 构建

要求：JDK 17、Android SDK 34、Gradle 8.9（或 Android Studio Ladybug+）。

```bash
# 命令行（需配置 ANDROID_HOME 与 JDK 17）
./gradlew assembleDebug
# 产物：app/build/outputs/apk/debug/app-debug.apk
```

也可直接用仓库根目录的 Android Studio 打开同步构建。源码无第三方依赖，仅使用 Android Framework 与系统自带 `org.json`。

## 📁 项目结构

```text
dy-xuhuohua/
├── app/
│   ├── build.gradle
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── assets/
│       │   ├── sms_login.js             # 官方登录弹窗验证码登录控制脚本
│       │   └── spark_web.js             # 火花会话自动识别与发送脚本
│       ├── java/com/rainbowcat/dyxuhuohua/
│       │   ├── MainActivity.java
│       │   ├── DouyinWebActivity.java
│       │   ├── WebTaskActivity.java
│       │   ├── WebViewSetup.java
│       │   ├── AiMessageGenerator.java
│       │   ├── AlarmScheduler.java
│       │   ├── AlarmReceiver.java
│       │   ├── BootReceiver.java
│       │   ├── TaskLog.java
│       │   └── TaskNotifier.java
│       └── res/
│           ├── mipmap-mdpi/ic_launcher.png
│           ├── mipmap-hdpi/ic_launcher.png
│           ├── mipmap-xhdpi/ic_launcher.png
│           ├── mipmap-xxhdpi/ic_launcher.png
│           └── mipmap-xxxhdpi/ic_launcher.png
├── build.gradle
├── settings.gradle
├── gradle.properties
├── CHANGELOG.md
├── 续火花助手-使用说明.md
└── README.md
```

## ❓ 常见问题

| 现象 | 处理 |
| --- | --- |
| 登录页一直加载 / 提示「登录页加载失败」 | v1.0 已修复真机 WebView 被识别成移动设备导致只渲染骨架屏的问题（注入 `userAgentData.mobile=false` + 桌面视口）。若仍超时，页面会自动切换备用方式并显示「重试加载」及页面诊断；检查网络后点「重试加载」，或切换 Wi-Fi / 5G |
| 获取验证码失败 / 提示网络异常 | 检查手机号是否正确、是否收到短信；60 秒倒计时结束后可点「重新获取」；若触发官方安全验证，按页面提示完成或稍后重试 |
| 登录失败 / 验证码错误 | 核对 6 位短信验证码是否最新；修改手机号后需要重新获取验证码；重新输入后再点「登录」 |
| 主界面显示未登录 | 点「手机号登录抖音」重新用验证码登录；若显示「当前已登录」可点「重新登录」清除本机登录状态再切换账号 |
| 收不到短信验证码 | 确认手机号是抖音绑定号码、手机未拦截短信；等待 60 秒后点「重新获取」，或切换网络重试 |
| 未识别到带火花的好友 | 确认抖音网页版聊天列表中能看到一对一好友的火花标识；群聊火花会被自动忽略（不会识别和发送）。App 会自动滚动列表扫描，列表无标识时会逐个打开最近 6 个会话（跳过群聊）检查右侧标题栏 |
| 多个火花好友只发送了一部分 / 识别一直往下翻 | 在「自动识别与文案」里填「火花好友总数」（0–100），识别到该数量就停止向下翻页（群聊自动跳过、不计数）；填 0 则扫到列表底部，最多依次处理 100 位。查看运行日志中「向下翻页第 N 页」「已跳过群聊」「会话列表扫描完成」与「未完成」原因（标题未确认 / 无输入框 / 写入失败 / 发送失败） |
| 找不到输入框 / 发送失败 | 抖音网页版改版可能导致选择器失效；复制运行日志中的页面诊断反馈更新 `spark_web.js` |
| 定时不触发 | 检查悬浮窗、精确闹钟、电池无限制权限，以及小米自启动 / 后台弹出界面 / 任务加锁 |

## 📄 License

MIT

## ⚠️ 免责声明

本项目仅用于 Android 自动化学习与个人研究。使用脚本自动操作第三方网页可能违反平台用户协议，存在账号被风控的风险；火花本身需要**双方每天互发消息**才算有效互动，本工具只负责“你这一侧”。请自行评估并承担使用风险。