# 当前状态

2026-12-25，当前正式签名压缩版为 **1.0.0 / 110（Room 17）**，状态为 **READY_WITH_LIMITATIONS**。开发与构建仓库为 `D:/03_M1racle Reader/reader-ui-release-20261025`，分支 `refactor/pdf-only`。

[M1racle-Reader-1.0.0-110.apk](</D:/03_M1racle Reader/apk/M1racle-Reader-1.0.0-110.apk>)，7.39 MiB（7,745,538 字节）。SHA-256 为 `1D9FDA05719C6481FBFD436D19C8570C13CB101EEEA423526B74A4DE0B81FD42`。包名 `com.m1racle.reader`，最低 Android 12（API 31），目标 API 35。

支持 PDF、独立 Markdown 和 UTF-8 TXT、未加密可重排 EPUB 2/3，以及含 Markdown 入口的 ZIP 教材包。独立文本可在阅读位置编辑文库副本。ZIP 从系统文件选择器、打开方式或分享导入。

正式签名与 109 相同，已验证 16 KiB ZIP 对齐。构建输出与 Outbox 摘要一致。Android 单测执行 3444 项通过、2 项环境跳过、0 失败。另通过编辑器 9 项单测和 Chromium 交互验证。Release lint 为 `0 errors, 81 warnings, 6 hints`。

本轮没有在线 ADB 设备。手机传输、保留数据覆盖安装、冷启动和折叠屏多格式实测均为 **pending**。见[恢复与验证记录](FORMAT_RESTORE_20261225.md)和[109 历史状态](history/CURRENT_STATUS_109_before_multiformat_20261225.md)。
