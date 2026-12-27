# 当前状态

2026-11-20。当前开发与构建仓库为 `D:/03_M1racle Reader/reader-ui-release-20261025`，分支 `refactor/pdf-only`。已安装的签名 Release 为 **1.0.0 / 102，Room17**。

正式包为 **6.40 MiB**（6,713,940 字节）。SHA-256 为 `CA77906104609E048530E5EAAEB62008B388D79CA65DDAB8EF19E031A1327656`。沿用正式签名证书 `2d9daba0f92c1d19d290dd58657391a71c16c3008e8a2b90065ba7e8602bf9d1`，签名和 16 KiB 对齐检查通过。包名 `com.m1racle.reader`，minSdk 31、targetSdk 35。 [M1racle-Reader-1.0.0-102.apk](</D:/03_M1racle Reader/apk/M1racle-Reader-1.0.0-102.apk>)

102 增加随控件实际尺寸缩放的光学参数、阅读菜单与跳页面板各自的配方及液态玻璃显示偏好。轨道与镜片的外部尺寸延续 101。当前工作树在此基础上按 IMPL 调整折射曲线和拾取动效。 [实现与验证](LIQUID_GLASS_20261120.md)

状态为 **READY_WITH_LIMITATIONS**。102 的应用及各模块共 2,438 项单测通过，零失败、零跳过。应用 Release lint 0 错误、75 警告、3 提示。小米 25098PN5AC（Android 16）覆盖安装 101 → 102，构建输出、Outbox、本机交付、手机 Download 与安装包摘要一致。103 的构建和验收单独记录。

102 的 35 项真机底栏像素用例有 27 项通过，端帽与轮廓强度、均匀底色上的角色散和深色图标绝对亮度阈值有 8 项失败。正式包 PDF 打开、跳页卡与滚动采样完成，完整日夜菜单与显示偏好复验待完成。Macrobenchmark、Baseline Profile 与鼠标滚轮真机复验仍待完成。 [101 版历史状态](history/CURRENT_STATUS_101_before_material_20261120.md)
