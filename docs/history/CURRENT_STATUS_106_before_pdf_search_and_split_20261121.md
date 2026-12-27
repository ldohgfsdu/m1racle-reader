# 当前状态

2026-11-21。当前开发与构建仓库为 `D:/03_M1racle Reader/reader-ui-release-20261025`，分支 `refactor/pdf-only`。交付的签名 Release 为 **1.0.0 / 106，Room 17**。

正式包为 **6.40 MiB**（6,713,940 字节）。SHA-256 为 `CB1DB5FB0B2207382D08B5194566958ACF1EF73979A3D425E9F22A24D3CD71B4`。正式签名证书 `2d9daba0f92c1d19d290dd58657391a71c16c3008e8a2b90065ba7e8602bf9d1` 与 16 KiB 对齐检查通过。包名 `com.m1racle.reader`，minSdk 31、targetSdk 35。 [M1racle-Reader-1.0.0-106.apk](</D:/03_M1racle Reader/apk/M1racle-Reader-1.0.0-106.apk>)

106 修复了 PDF 分块在内存不足时的回收。缓存淘汰时同步移除待显示队列和阅读层持有的位图引用。常规淘汰和内存压力清理共用一次缓存遍历。

应用和 PDF 核心的 Release Kotlin 编译、`lintVitalRelease` 与 `assembleRelease` 已通过。使用本机缓存的 Android 测试运行库离线复跑，`:core:pdf:testReleaseUnitTest` 全部 **466 项通过**，零失败、零跳过。故障对照中，关闭淘汰通知后同一用例会失败。

状态为 **READY_WITH_LIMITATIONS**。ADB 已能启动，设备列表为空。设备传输、覆盖安装、冷启动和真机性能验证待完成。 [105 版历史状态](history/CURRENT_STATUS_105_before_tile_cache_recovery_20261121.md)
