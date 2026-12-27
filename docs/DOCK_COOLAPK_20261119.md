# Reader 底栏液态玻璃

2026-11-19 在 `refactor/pdf-only` 的 100 版基线 `7a7b7e2` 上完成。本次签名包由现行工作树构建，包含构建前已有的 PDF 纸色改动。

## 源码核对

展开上游 shader 字符串内的公共 SDF 函数并去除空白后，酷安 16.7.3 提取的四段 AGSL 逐一匹配 Backdrop 2.0.0。对应关系为 `RoundedRectRefractionShaderString`、`RoundedRectRefractionWithDispersionShaderString`、`AmbientHighlightShaderString` 和 `DefaultHighlightShaderString`。生产底栏直接用库的 `lens()` 和 `Highlight.Default`。 [Backdrop 2.0.0 着色器源码](https://github.com/Kyant0/AndroidLiquidGlass/blob/2.0.0/backdrop/src/commonMain/kotlin/com/kyant/backdrop/internal/Shaders.kt)

底栏使用库示例的 8dp 模糊与 `lens(24dp, 24dp)`，镜片使用原版按象限色散。按住时镜片为 `lens(10dp, 14dp)`，配 `Highlight.Default`、库 `Shadow` 和 8dp `InnerShadow`；宽度为静止的 1.4 倍，基准高度由 48dp 增至 67dp。玻璃采样实际页面、底栏和图文。松手从抬手前的位置开始收回，落在中央导入区或取消手势后回到原入口。

## 参数来源

`io.github.kyant0:backdrop:2.0.0` 是官方 Maven artifact，应用内没有自研 AGSL；`DockRefraction.kt` 已删除，源码中不存在 `RuntimeShader`。拆解签名包 101 的 dex 可读到 `RoundedRectRefraction`、`refractionHeight`、`chromaticAberration`、`uniform shader` 等库内字符串，确认运行的是库代码本身。

光学参数已对齐上游 `LiquidBottomTabs`；表面色与拾取几何仍按酷安 16.7.3 真机样本校准：

| 参数 | Reader（本轮） | 示例默认 | 说明 |
|---|---|---|---|
| 轨道模糊 / 透镜 | 8dp，24dp / 24dp | 8dp，24dp / 24dp | 已一致 |
| 按住镜片 | 10dp / 14dp，8dp 内阴影 | 10dp / 14dp，8dp 内阴影 | 已一致，另用库 `Highlight.Default` 与 `Shadow` |
| 轨道表面 | 白 0.32 / 灰 0.22 | #FAFAFA 0.40 / #121212 0.40 | 保留实测值：黑底轨道约 24/255，示例值会压到约 11/255 |
| 按住拾取 | 1.4 倍，48→67dp | 78/56≈1.393，56→78dp | 保留实测值：酷安为 56dp 轨道、48→67dp 透镜 |

对照图里剩余差异来自背景内容：酷安底栏背面是照片，Reader 首页底栏背面是白纸或纯黑，同一段 shader 只能折射它下面的像素；五枚实心圆角图标与绿色加号属于酷安自有资源，不在库里。

## 验证

| 状态 | 结果 |
|---|---|
| implemented | 原库折射和高光接入现有材质入口。底栏动态与主题参数已更新。 |
| automated_verified | app QA 996 项、app Release 864 项、core:database 58 项、core:pdf 465 项、pdf-tool 51 项，共 2,434 项，零失败、零跳过。Release lint 0 错误、76 警告、3 提示。 |
| device_verified | 小米 25098PN5AC，Android 16。保留数据覆盖安装 100 → 101。酷安 16.7.3、Reader 100 和 101 均在浅色、深色各自稳定的首页场景重拍。在每个场景内，取消按住后的采样与静止帧一致。 |
| device_verified | Release 101 慢拖越过导入区时首页内容保持稳定，松手切换。反向快拖、在导入区松手、取消、单点切换均通过。核对完毕回到首页，系统夜间模式恢复自动。 |
| pending | 基线遗留的 `MarkdownEditorRotationInstrumentedTest.kt` 已删除，`:app:compileQaAndroidTestKotlin` 恢复。35 项像素套件在设备掉线前只完成 1 项，其余报 initializationError，待重跑；帧耗时基准同待跑。 |
| pending | 本轮光学参数调整（8dp 模糊、24dp 轨道透镜、10dp/14dp 按住镜片）已跑完 2,434 项单测并在 QA 包真机截图，尚未进入签名 Release。 |

## 交付

签名压缩 Release 1.0.0（101），6,695,536 字节。包名 `com.m1racle.reader`。正式证书 SHA-256 为 `2d9daba0f92c1d19d290dd58657391a71c16c3008e8a2b90065ba7e8602bf9d1`。`apksigner verify` 与 `zipalign -c -P 16 4` 通过。

构建输出、Outbox、本机交付、手机 Download 和设备安装包的 SHA-256 均为 `DD8BE17B5941355B18E28B6D6EDCA705C882D375B2AEA3934A6C1D5F567F5407`。 [本机签名 APK](</D:/03_M1racle Reader/apk/M1racle-Reader-1.0.0-101.apk>)

重拍原图、样本对照、签名检查和手势日志位于 `D:/03_M1racle Reader/output/liquid-glass-20261119/`。 [真机对照图](</D:/03_M1racle Reader/output/liquid-glass-20261119/dock-comparison.png>)
