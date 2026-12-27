# 当前状态

2026-12-27，当前正式签名压缩版为 **1.0.0 / 113（Room 17）**，状态为 **READY_WITH_LIMITATIONS**。开发与构建仓库为 `D:/03_M1racle Reader/reader-ui-release-20261025`，本机分支 `refactor/pdf-only`。

[M1racle-Reader-1.0.0-113.apk](</D:/03_M1racle Reader/apk/M1racle-Reader-1.0.0-113.apk>)，7.38 MiB（7,736,150 字节）。SHA-256 为 `DF82B9C068500E58ECCF577D7912DEB61DFD482F25F4FE8E45A287BB4ADC061A`。包名 `com.m1racle.reader`，最低 Android 12（API 31），目标 API 35。

首页、文库、书签、设置、搜索和文件工具统一布局与明暗层次。阅读器与设置共用字号、边距控件。文件信息、重命名及常用弹窗统一样式。PDF 工具根据所选文件数量显示操作。设置保留居中纯 M 与单次 Reader，底部保留悬浮导航、独立加号和柔光玻璃。PDF 使用独立三点菜单与居中页码。Markdown 和 ZIP 仅滚动，TXT、EPUB 与 PDF 可左右翻页或上下滚动。独立文本保留当前页编辑。

签名与 112 一致，已通过压缩与包完整性校验。Android 宿主测试通过 3,461 项，跳过 2 项，失败 0 项。编辑器 9 项单测、资源与浏览器交互检查通过。已检查 8 个界面的深浅色宿主渲染图。

ADB 无在线设备。手机传输、覆盖安装、冷启动、真机玻璃及折叠屏验收均为 **pending**。见[113 界面与验证](READER_UI_20261227.md)和[112 历史状态](history/CURRENT_STATUS_112_before_ui_20261227.md)。
