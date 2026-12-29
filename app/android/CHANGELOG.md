# 更新日志

本文件由站点日志 `hub.android` 导出，记录 MiROMS HUB Android 客户端各版本的更新内容。

## V1.0.0 · 2026-12-29

- feat: Release 构建开启 R8 混淆压缩与资源收缩，按 ABI 拆分 APK，并支持正式签名环境变量
- feat: 新增 GitHub Actions 工作流，发布 Release 时自动构建 APK 并上传至 Release 与 Actions Artifacts（附 mapping.txt）
- feat: Pad / 宽屏布局启用 MIUIX 悬浮玻璃导航侧栏（GlassNavigationRail），支持展开折叠与拖拽切换
- feat: 导航图标升级：主页 HomeScreen、机型列表 Device，本机信息按设备类型匹配 MyDevice / FoldingScreenMyDevice / PadDevice
- feat: 精简本机信息页，移除顶部识别状态卡片
- chore: 版本号升级至 1.0.0，versionName 独立维护

## V0.8.0 · 2026-12-22

- feat: 升级依赖链至 Kotlin 2.5.0 / Compose Multiplatform 1.13.0 / MIUIX 0.9.5-rc06 / compileSdk 37.2
- feat: 顶栏、底部导航、悬浮按钮、设置页下拉与搜索浮层改用 MIUIX 玻璃组件
- feat: 页面新增搜索浮层与下拉刷新，卡片操作统一为玻璃图标按钮

## V0.7.0 · 2026-11-21

- feat: 按机型类别（手机 / 平板 / 折叠屏）区分比对应用更新，避免跨类误判

## V0.6.0 · 2026-11-07

- feat: 添加应用更新检测功能，支持本地已安装应用版本比对

## V0.5.0 · 2026-11-01

- feat: 新增 XMS 系统应用更新模块（应用 / 机型索引、应用详情、机型详情）
- feat: 支持 XMS 应用安装包下载与更新日志查看

## V0.4.0 · 2026-10-18

- fix: 兼容北京时间格式的 generatedAt

## V0.3.0 · 2026-09-23

- feat: 添加矢量图标并更新相关资源及依赖

## V0.2.0 · 2026-09-22

- feat: 添加分支线刷包查询功能，优化页面滚动逻辑
- feat: 新增印地语、维吾尔语、藏语语言支持

## V0.1.0 · 2026-09-20

- feat: 完成 Android 客户端基础架构与资源搭建
