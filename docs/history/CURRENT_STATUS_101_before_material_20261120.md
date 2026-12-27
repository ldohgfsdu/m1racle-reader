# 当前状态

2026-11-19。当前开发与构建仓库为 `D:/03_M1racle Reader/reader-ui-release-20261025`，分支 `refactor/pdf-only`。本机交付为 **1.0.0 / 101，Room17**。

正式包为 **6.39 MiB**（6,695,536 字节）。SHA-256 为 `DD8BE17B5941355B18E28B6D6EDCA705C882D375B2AEA3934A6C1D5F567F5407`。沿用正式签名证书 `2d9daba0f92c1d19d290dd58657391a71c16c3008e8a2b90065ba7e8602bf9d1`，签名和 16 KiB 对齐检查通过。包名 `com.m1racle.reader`，minSdk 31、targetSdk 35。 [M1racle-Reader-1.0.0-101.apk](</D:/03_M1racle Reader/apk/M1racle-Reader-1.0.0-101.apk>)

底栏直接使用与酷安 16.7.3 提取结果匹配的 Backdrop 2.0.0 折射和高光，并按重拍样本调整透镜尺寸、色散和收回动作。正式包从当前工作树构建，包含已有的 PDF 纸色改动。 [底栏实现、取样与验证](DOCK_COOLAPK_20261119.md)

状态为 **READY_WITH_LIMITATIONS**。应用及各模块共 2,434 项单测通过，零失败、零跳过。Release lint 0 错误、76 警告、3 提示。小米 25098PN5AC（Android 16）覆盖安装 100 → 101，浅色和深色的底栏实拍、跨导入区拖动、松手、取消和单点切换通过。构建输出、Outbox、本机交付、手机 Download 与安装包摘要一致。

仪器化像素测试因旧 Markdown 用例引用已删除接口而未执行。Macrobenchmark、Baseline Profile 与鼠标滚轮真机复验待完成。横向分页模式仅支持原有手势输入，连续滚动模式支持鼠标滚轮。 [100 版历史状态](history/CURRENT_STATUS_100_before_liquid_glass_20261119.md)
