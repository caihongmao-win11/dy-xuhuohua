# 续火花助手 Windows 版

与 Android 版共用同一仓库、同一版本号和 `shared/spark_web.js` 自动化脚本。

## 功能

- HyperOS / MIUIX 风格界面：浅灰背景、白色圆角卡片、主题蓝 `#3482FF` 胶囊按钮、圆角输入框、自绘开关与圆角进度条，顶部工具栏 + 左侧内嵌浏览器 + 右侧可滚动卡片设置区
- 内嵌 Microsoft Edge WebView2，登录抖音网页版后本地自动识别一对一火花好友并发送问候（自动跳过群聊）
- 「账号与登录」卡片实时显示登录状态，支持「退出登录」清除本机 Cookie 与 WebView2 浏览数据，方便更换其他抖音账号
- 支持本地消息文案轮换、可选 AI 文案（OpenAI / DeepSeek 兼容接口）
- 支持每日定时自动发送 + 随机延迟
- 应用内检查更新并下载 Windows 新版；更新日志按平台过滤，Windows 端只显示 Windows 相关与双端通用内容，自动隐藏 Android 专属条目与 APK 安装包
- 功能入口采用网格布局，「说明与关于」「官网」「QQ 交流群」「赞赏码」等按钮在任意窗口宽度下完整显示，不再被裁剪
- 官网、QQ 交流群（1138412014）、赞赏码与自绘「说明与关于」对话框入口
- 登录状态、设置均保存在 `%LOCALAPPDATA%\RainbowCat\dy-xuhuohua\`

## 系统要求

- Windows 10 1809+ / Windows 11，x64
- Microsoft Edge WebView2 Runtime（Windows 11 通常已自带；如缺失可从微软官网安装）
- 免安装单文件版，无需单独安装 .NET 运行时（已自包含发布）

## 构建

```powershell
.\windows\build.ps1
```

产物输出到 `dist/dy-xuhuohua-v<version>-windows-x64.exe`。

> 免责声明：本工具为个人学习与开源项目，与抖音、字节跳动及其关联公司无关；自动化操作第三方平台可能带来账号风控等风险。