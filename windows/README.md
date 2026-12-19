# 续火花助手 Windows 版

与 Android 版共用同一仓库、同一版本号和 `shared/spark_web.js` 自动化脚本。

## 功能

- 内嵌 Microsoft Edge WebView2，登录抖音网页版后本地自动识别一对一火花好友并发送问候（自动跳过群聊）
- 支持本地消息文案轮换、可选 AI 文案（OpenAI / DeepSeek 兼容接口）
- 支持每日定时自动发送 + 随机延迟
- 应用内检查更新并下载 Windows 新版
- 官网、QQ 交流群（1138412014）、赞赏码入口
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