# 当前状态

2026-11-21。当前源码和构建目录为 `D:/03_M1racle Reader/reader-ui-release-20261025`，分支 `refactor/pdf-only`。当前正式签名 Release 为 **1.0.0 / 107（Room 17）**。

正式包为 **6.44 MiB**（6,750,004 字节），SHA-256 为 `70AF506CD7A1E6B7A7513EB7712C5D1DCC01870402E287E4835CF8BF53C06DF6`。已核对正式签名证书、16 KiB ZIP 对齐，以及构建输出与交付文件的哈希。包名为 `com.m1racle.reader`，minSdk 31，targetSdk 35。 [M1racle-Reader-1.0.0-107.apk](</D:/03_M1racle Reader/apk/M1racle-Reader-1.0.0-107.apk>)

107 增加 PDF 正文搜索。阅读菜单中的「搜索正文」显示命中页和文字片段，点击结果跳页。搜索使用 PDF 的文本层，纯扫描件会提示无可搜索文字。拆分和页段导出保留范围内可用的目录、页码标签、内部链接及批注弹窗和回复关系。

`:app:assembleRelease` 和 `:app:lintVitalRelease` 已通过。PDF 核心 473 项、Reader Release 866 项、数据库 58 项、仓库内拆分工具 51 项，以及搜索界面专项 1 项均通过。拆分回归重新打开生成的 PDF 检查结构和引用。

状态为 **READY_WITH_LIMITATIONS**。ADB 当前无在线设备。手机传输、覆盖安装、冷启动和真机交互验收待完成。 [106 历史状态](CURRENT_STATUS_106_before_pdf_search_and_split_20261121.md)
