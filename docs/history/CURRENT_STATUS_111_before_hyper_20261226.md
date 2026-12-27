# 当前状态

2026-12-26，当前正式签名压缩版为 **1.0.0 / 111（Room 17）**，状态为 **READY_WITH_LIMITATIONS**。开发与构建仓库为 `D:/03_M1racle Reader/reader-ui-release-20261025`，分支 `refactor/pdf-only`。

[M1racle-Reader-1.0.0-111.apk](</D:/03_M1racle Reader/apk/M1racle-Reader-1.0.0-111.apk>)，7.38 MiB（7,736,246 字节）。SHA-256 为 `C5AB007084D1687B064FB7324A8BD041F8C8863A00485407BFEA540FB37A6EA3`。包名 `com.m1racle.reader`，最低 Android 12（API 31），目标 API 35。

PDF、Markdown、UTF-8 TXT、可重排 EPUB 2/3 和 ZIP 教材包均支持「左右翻页」与「上下滚动」。点击正文中间，再打开右上角齿轮中的「阅读方式」。PDF 按文档保存，其他四类共用偏好。独立文本仍可在当前位置编辑文库副本，EPUB 的卷页效果位于横向模式下。

正式签名与 110 一致，已通过 R8 压缩、资源压缩、Release 关键 lint、16 KiB ZIP 对齐和完整性校验。构建输出、Outbox 和交付文件摘要一致。阅读方式切换、文本重开位置及编辑器专项检查通过。Android 各测试任务共通过 3,459 项，环境跳过 2 项，失败 0 项。另有编辑器单测 9 项及 Chromium 交互检查通过。

Windows 已识别 Android ADB 接口，但工作区打开 USB 设备返回错误 5，未取得在线 ADB 目标。手机传输、保留数据覆盖安装、冷启动、折叠屏切换和实机验收均为 **pending**。见[111 交互与验证](UNIFIED_READER_20261225.md)和[110 历史状态](history/CURRENT_STATUS_110_before_unified_20261225.md)。
