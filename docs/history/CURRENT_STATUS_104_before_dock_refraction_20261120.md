# 当前状态

2026-11-20。当前开发与构建仓库为 `D:/03_M1racle Reader/reader-ui-release-20261025`，分支 `refactor/pdf-only`。已安装的签名 Release 为 **1.0.0 / 104，Room17**。

正式包为 **6.40 MiB**（6,713,940 字节）。SHA-256 为 `BAA511050060804551846CEDF4B064CE27557B8CB8F471B369EA57067B324394`。正式签名证书 `2d9daba0f92c1d19d290dd58657391a71c16c3008e8a2b90065ba7e8602bf9d1` 与 16 KiB 对齐检查通过。包名 `com.m1racle.reader`，minSdk 31、targetSdk 35。 [M1racle-Reader-1.0.0-104.apk](</D:/03_M1racle Reader/apk/M1racle-Reader-1.0.0-104.apk>)

104 按 IMPL §11、§12 实现底栏折射、默认高光和阴影、按压比例与独立弹簧。移动透镜直接折射页面，在内表面合成已折射的真实轨道，让外缘和轨道端帽分别可见。应用保留液态玻璃显示偏好、阅读菜单和跳页面板的独立配方。 [实现与验证](LIQUID_GLASS_20261120.md)

小米 25098PN5AC（Android 16）上已覆盖安装 103 → 104 并冷启动，构建输出、Outbox、本机交付、手机 Download 与安装包摘要一致。隔离真机的 35 项底栏检查全部通过。正式包的四个玻璃模式、关闭模式重启保留、PDF 跳页、更多菜单和教材目录均通过。

共 2,438 项宿主单测通过，零失败、零跳过。应用 Release lint 0 错误、75 警告、3 提示。PDF 拆分工具 Release lint 0 错误、14 警告。

状态为 **READY_WITH_LIMITATIONS**。正式包 PDF 滚动样本 P95 为 10ms，Android 帧截止时间计数为零，旧口径 jank 为 2.25%。Macrobenchmark、Baseline Profile 与鼠标滚轮真机复验仍待完成。 [102 版历史状态](history/CURRENT_STATUS_102_before_impl_20261120.md)
