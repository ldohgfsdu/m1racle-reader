# 当前状态

2026-12-27，当前正式签名压缩版为 **1.0.0 / 112（Room 17）**，状态为 **READY_WITH_LIMITATIONS**。开发与构建仓库为 `D:/03_M1racle Reader/reader-ui-release-20261025`，分支 `refactor/pdf-only`。

[M1racle-Reader-1.0.0-112.apk](</D:/03_M1racle Reader/apk/M1racle-Reader-1.0.0-112.apk>)，7.38 MiB（7,736,254 字节）。SHA-256 为 `A857A986A142F8F6C286797A010DDAF0BC41129ECE6C14F50D96B14452FB9A00`。包名 `com.m1racle.reader`，最低 Android 12（API 31），目标 API 35。

PDF 恢复左侧返回、居中页码和右侧三点圆钮。目录在「更多」里。EPUB 和文本的右上角胶囊去掉常驻灰底。Markdown 和 ZIP 教材包只用上下滚动。TXT、EPUB 和 PDF 仍可选择左右翻页与上下滚动。独立文本保留文库副本编辑。首页使用四项悬浮导航和独立加号，默认材质为「设置 → 界面材质 → 柔光玻璃」。

正式签名与 111 一致，已通过 R8、资源压缩、关键 lint、16 KiB ZIP 对齐与完整性校验。Android 宿主测试通过 3,460 项，环境跳过 2 项，失败 0 项。另有编辑器 9 项单测、资源与浏览器交互检查通过。320 dp 深浅两套宿主渲染图已检查。

ADB 未列出在线设备。传输、保留数据覆盖安装、冷启动、实机玻璃效果与折叠屏验收均为 **pending**。 见[112 控件与验证](READER_CONTROLS_20261227.md)和[111 历史状态](history/CURRENT_STATUS_111_before_hyper_20261226.md)。
