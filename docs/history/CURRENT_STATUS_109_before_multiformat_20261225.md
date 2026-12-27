# 当前状态

2026-12-03。当前源码和构建目录为 `D:/03_M1racle Reader/reader-ui-release-20261025`，分支 `refactor/pdf-only`。当前正式签名 Release 为 **1.0.0 / 109（Room 17）**。

正式包为 **6.44 MiB**（6,750,100 字节），SHA-256 为 `CA2655331C3972DB8509AD4FA68753D329AB5C8D4058E3C35362789668BD5C29`。已核对正式签名证书、16 KiB ZIP 对齐及构建输出、Outbox、手机 Download 的哈希。包名为 `com.m1racle.reader`，minSdk 31，targetSdk 35。 [M1racle-Reader-1.0.0-109.apk](</D:/03_M1racle Reader/apk/M1racle-Reader-1.0.0-109.apk>)

109 加入首轮折叠屏适配。首页、文库、书签和设置在宽窗口居中限宽，阅读控件按可用窗口定位。底栏底座沿用 8 dp 模糊。 [适配与对照报告](FOLDABLE_ADAPTATION_20261203.md)

`:app:assembleRelease`、`:app:lintVitalRelease` 和 34 项 QA 专项检查已通过。已在 OPPO Find N2 安装并冷启动正式包，核对内外屏底栏入口、PDF 页码保留与阅读菜单。 [真机截图](<../../output/foldable-dock-20261203/foldable-layout.png>)

状态为 **READY_WITH_LIMITATIONS**。真机通过 ADB 切换内外屏，当前覆盖 Find N2 的全展与合盖窗口。 [107 历史状态](history/CURRENT_STATUS_107_before_foldables_20261203.md)
