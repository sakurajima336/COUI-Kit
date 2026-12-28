# Agent Note: 单主体玻璃面板便捷入口

Status: implemented

## Problem

固定尺寸的浮层也需要独立投影、边缘高光和清晰的前景内容。直接调用单主体浮动表面时，每个容器都要持有渲染器、跟踪边界并录制前景。漏掉录制步骤时，材质能正常绘制，前景内容却会消失。

## Decision

[玻璃面板](../../../../coui/src/main/java/com/itos/coui/effect/CouiGlassPanel.kt) 在每个调用点独立装配单主体渲染器、内容图层和边界。布局和输入由宿主负责。需要控制位移、形变或多主体融合时，宿主直接调用[浮动表面](../../../../coui/src/main/java/com/itos/coui/effect/CouiFloatingSurfaces.kt)。

内容裁剪和材质距离场共用 `CouiShape` 的半径与权重。通用 `Shape` 只能给出裁剪轮廓，无法可靠提供距离场所需的两个参数。若将半径一律取短边的一半，普通圆角卡片会得到胶囊形材质。投影沿用[底栏透明附件](../../../../coui/src/main/java/com/itos/coui/navigation/CouiNavigationBarDefaults.kt)的光源和颜色，圆角达到短边一半时使用胶囊投影，避免在宽面板下方绘制椭圆。

省略材质和显式调用 `CouiGlassPanelDefaults.material()` 使用同一套主题染色与采样外扩。宿主可通过 `copy` 只调整所需字段，显式材质保留自己的设置。

## 原厂依据与适配边界

玻璃预设取用 [BottomSheet](../../../../coui/src/main/java/com/itos/coui/sheet/BottomSheet.kt) 的深浅色混色值。玻璃面板的 120px 高斯模糊、亮度混合、Overlay 和边缘强度属于项目调校，用于在大面积磨砂背景上保留底图色相和可辨的边缘。

玻璃面板在[浮动几何](../../../../coui/src/main/java/com/itos/coui/effect/CouiFloatingGeometry.kt)和[浮动着色器](../../../../coui/src/main/java/com/itos/coui/effect/CouiFloatingShader.kt)中单独区分浅色（`LightGlassPanelStroke`）与深色（`DarkGlassPanelStroke`）描边分支，同样属于项目调校：浅色从外沿渐隐；深色复用原厂 `u_edgeArray[9]` 闲置槽位传递 `rimWidth`，仅在上沿最外圈补足高光，并在单主体 `FloatingStandaloneMain` 中平滑上沿直边与圆角的抗锯齿接缝。其余 `strokeType` 保持 `u_edgeArray[9] == 0`，不改变既有浮动组件的渲染路径。

[原厂面板的移植依据](2026-11-07-modal-bottom-sheet.md)中，400 是 Fast Kawase 的引擎等级。[Sheet 表面](../../../../coui/src/main/java/com/itos/coui/sheet/CouiSheetSurface.kt)先逐通道混合 RGB，再按浅色 ColorDodge、深色 Overlay 合成。两条路径的采样范围、模糊算法和混色方式不同，不能按固定比例换算模糊半径。

## Existing-note audit

- [统一材质主题染色](../architecture/2026-11-23-unified-material-theme-tint.md)规定材质染色基准色的来源和覆盖顺序。
- [悬浮操作栏](2026-11-12-coui-floating-toolbar.md)同样复用浮动表面，另行负责交互和形变。
- [栏位采样与材质修复](../bug-fix/2026-11-21-coui-bar-sampling-and-material.md)说明前景合成和所属页面的采样边界。

## Alternatives considered

- 只用背景采样加混色可以支持 API 33，但采样层受形状裁剪，无法在形外绘制投影和光晕。重做这些绘制步骤又会重复维护浮动表面的合成逻辑。
- 让宿主自行装配可以减少公开入口，但多个固定容器需要重复录制前景并同步几何参数。便捷入口只接管这些共同步骤。
- 缺少背景源时自动画纯色能保留内容，却会隐藏接线错误。入口直接报告缺少背景源和渲染器构造失败，由宿主决定替代界面。

## Consequences

面板要求 API 34 及以上。每个绘制节点独立应用修饰符，外层需要保留投影空间。默认前景合成可以保留相邻节点。完整合成按矩形回填，可能覆盖未被录入的内容。两种模式都要求不透明的 SDR 背景覆盖采样区域，并排除面板自身。

宽面板沿用浮动表面的边缘衰减，长边中段的高光会减弱。接入方式见[浮动表面文档](../../../../docs/effects/floating-surfaces.md)。
