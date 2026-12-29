# MiROMS HUB Android v1.0.0

首个正式版本，基于 Compose Multiplatform 与 MIUIX 构建，提供 HyperOS / MIUI ROM 查询、下载与本机信息查看。

## 主要功能

- **ROM 数据查询**：按机型浏览小米 / Redmi / POCO 机型，查看机型详情、分支与全部 ROM 版本。
- **刷机包索引**：按系统大版本浏览刷机包，支持搜索与按品牌筛选。
- **ROM 下载**：支持卡刷包 / 线刷包链接复制、调用系统下载器下载，并可按需获取高速下载链接。
- **更新日志**：查看 ROM 版本更新日志，支持中英文内容展示。
- **本机信息**：自动识别本机机型，展示系统版本、Android 版本、运行时版本，并列出该机型的可用 ROM；未匹配到机型时不显示该入口。
- **应用更新**：支持 XMS 系统应用更新查询，按手机 / 平板 / 折叠屏类别比对已安装应用版本。
- **HyperOS 风格界面**：使用 MIUIX 玻璃组件打造顶栏、底部导航、悬浮按钮、搜索浮层与下拉刷新。
- **Pad / 宽屏适配**：宽屏设备使用悬浮玻璃导航侧栏，支持展开与折叠。
- **主题与语言**：支持跟随系统 / 浅色 / 深色主题，深色模式下系统栏图标自动适配；支持 21 种语言，包含 RTL 布局。

## 下载与安装

每个版本按 ABI 提供两个 APK，请根据设备架构选择：

| 文件 | 适用设备 |
| --- | --- |
| `miroms-hub-android-1.0.0-arm64-v8a.apk` | 大多数现代 64 位 Android 设备（推荐） |
| `miroms-hub-android-1.0.0-armeabi-v7a.apk` | 较旧的 32 位 Android 设备 |

- 最低系统版本：Android 8.0（API 26）
- 首次安装需允许「安装未知来源应用」
- 若已安装旧版本，可直接覆盖安装

## 说明

- 数据来源于 [data 仓库](https://github.com/HegeKen/hub.miuier.com) 导出的 v3 JSON 接口，与网页端 `hub.miuier.com` 同源。
- 本应用为第三方非官方应用，与小米公司及 MIUI / HyperOS 开发团队无任何关联。
- 更新日志见 [CHANGELOG.md](CHANGELOG.md)，问题反馈请前往 [GitHub Issues](https://github.com/HegeKen/hub.miuier.com/issues)。
