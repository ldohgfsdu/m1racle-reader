# 110 多格式阅读恢复与验证

2026-12-25  [当前状态](CURRENT_STATUS.md)  [格式边界](PRODUCT_SCOPE_20261115.md)

## implemented

以 109 工作区为基础，仅从当前 Git 历史 `da4d6b4` 找回阅读器、编辑器及配套测试，合并 109 的导入取消清理、显示设置、折叠屏和品牌改动。Room 17 和原有文档类型继续使用，未执行数据库迁移。未修改旧工作树。

| 格式 | 已接入的功能 | 限制 |
|---|---|---|
| PDF | 现有阅读、批注、书签、搜索与工具 | 导入上限 2 GiB，正文检索需要文字层 |
| Markdown、TXT | 导入、阅读、正文搜索、当前页编辑、草稿恢复、标注位置重映射 | 按 UTF-8 读取，正文上限 32 MiB，编辑文库副本 |
| EPUB | EPUB 2/3 目录、字体、分页、连续滚动和阅读位置 | 源文件上限 200 MiB，不支持固定版式及加密 |
| ZIP 教材包 | Markdown 入口和相对图片、原始包导出、缺失原包时重建 | 源文件和解压总量各上限 200 MiB，入口正文上限 32 MiB，需手动导入 |

系统选择器和外部打开共用文件类型判断。带明确 PDF 或 EPUB 后缀的文件即使被文件管理器标成 ZIP，也不会按教材包解压。文库「文本」包含 Markdown、TXT 和教材包。搜索标题恢复上次进度，点标注结果跳转到标注位置。

## automated_verified

| 检查 | 通过 | 跳过 | 失败 |
|---|---:|---:|---:|
| pdf-tool | 63 | 0 | 0 |
| QA | 1518 | 1 | 0 |
| Release | 1331 | 1 | 0 |
| database | 59 | 0 | 0 |
| pdf | 473 | 0 | 0 |

同一测试在不同变体中分别计数。QA 与 Release 各有一项 `MarkdownAssetResolverSecurityTest.symlink_escape_rejected_when_supported` 因本机不支持创建符号链接而跳过。普通路径越界、相对图片、ZIP 损坏清理和导出回读均有单测。PDF 拆分工具只运行宿主单测，无独立 APK 交付。

- 通过替换源文件后重开文库副本验证 MD、Markdown、TXT、EPUB 2 和 3。QA 还验证目录、翻页、重排后定位、返回首页与编辑相关状态。
- 编辑器 9 项 Node 测试通过。Chromium 在 390 × 844 视口验证源码与渲染切换、光标与撤销栈、输入法组合输入、BOM、换行、深浅色及外部请求阻断。
- `:app:assembleRelease` 使用本机正式签名、R8 和资源压缩。Release lint 为 `0 errors, 81 warnings, 6 hints`。APK 签名证书与 109 一致，证书 SHA-256 为 `2d9daba0f92c1d19d290dd58657391a71c16c3008e8a2b90065ba7e8602bf9d1`。APK 通过 16 KiB ZIP 对齐和 ZIP 完整性检查。
- 实际 APK 的 VIEW、SEND 各包含 10 项 MIME 声明，未申请 INTERNET 权限。29 个编辑器文件（含清单）逐字节与源码资源一致。构建目录、Outbox 和交付包摘要一致。
- 826 个构建、源码、资源和测试输入前后相同，清单 SHA-256 为 `493115a6774a1f41331636d130b02a21213487f594a937564c6e5af645a5c9c0`。本机日志与证据目录为 `D:/03_M1racle Reader/output/reader110-20261225`。

静态检查仍有警告。Markdown 阅读页存在使用屏幕配置宽度和在组合阶段读取频繁变化状态的提示，应在折叠屏分屏、展开和长文滚动场景复核。另有 3 条 TrustAllX509TrustManager 警告来自 bcpkix-jdk15to18 1.72 依赖。产物权限清单中没有 INTERNET。

## device_verified

本轮无设备结果，109 的设备记录仅供历史对照。

## pending

1. 通过 ADB 传入 Download，执行保留数据升级和冷启动，核对原文库、进度与标注。
2. 从系统选择器及分享面板分别导入各格式。检查 Markdown 编辑、中文输入、草稿恢复和折叠屏切换。
3. 实机核对 EPUB 翻页与重排、ZIP 相对图片、PDF 进度及书签跳转。
