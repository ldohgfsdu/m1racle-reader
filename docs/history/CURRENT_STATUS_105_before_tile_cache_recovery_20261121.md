# 当前状态

2026-11-20。当前开发与构建仓库为 `D:/03_M1racle Reader/reader-ui-release-20261025`，分支 `refactor/pdf-only`。交付的签名 Release 为 **1.0.0 / 105，Room17**。真机上次确认安装的正式版本为 104。

正式包为 **6.40 MiB**（6,713,940 字节）。SHA-256 为 `C800C30EE67774BB155CCE3F77C8C13B5A30636CAF1C0680AC641137ED1C3DBB`。正式签名证书 `2d9daba0f92c1d19d290dd58657391a71c16c3008e8a2b90065ba7e8602bf9d1` 与 16 KiB 对齐检查通过。包名 `com.m1racle.reader`，minSdk 31、targetSdk 35。 [M1racle-Reader-1.0.0-105.apk](</D:/03_M1racle Reader/apk/M1racle-Reader-1.0.0-105.apk>)

105 的移动透镜分别折射页面与真实轨道投影。轨道投影的位移限制为 4dp，轨道折弯后仍有外缘间隙。 [实现与验证](LIQUID_GLASS_20261120.md)

小米 25098PN5AC（Android 16）上的隔离 QA 覆盖 35 项真机回归，首轮 34 项通过，拾取几何单独复测通过。使用同一新测例对照，104 的四个轨道折射用例均失败，105 全部通过。宿主侧 QA 和 Release 共 183 项相关单测通过，零失败、零跳过。

状态为 **READY_WITH_LIMITATIONS**。105 已推送至手机 Download，ADB 随后断开。正式包覆盖安装与冷启动待复验。 [104 版历史状态](history/CURRENT_STATUS_104_before_dock_refraction_20261120.md)
