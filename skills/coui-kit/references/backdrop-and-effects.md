<!-- Copyright © 2026 wfc35286-coui -->

# 背景采样、材质效果与交互

## 背景采样

| 源类型 | 创建与挂载 | 消费者 | 核心约束 |
| --- | --- | --- | --- |
| **正文源** | COUI `Scaffold` 自动提供；第三方容器挂 `rememberCouiBackdrop()` | 顶栏、底栏、`FloatingToolbar`、`Fab`、搜索、输入栏 | 挂在铺满视口、含**不透明底色**且在滚动 padding 之前的正文节点（见[顶栏接线](bars-and-scaffold.md#topappbar-与-topappbarsurface)） |
| **窗口源** | 根部 `ProvideCouiMenuBackdrop`（`Scaffold` 不提供） | `Menu`、`Dialog`、`BottomSheet`（`rememberCouiWindowBackdrop()`） | 根部挂一次；浮层在独立窗口绘制 |

### 窗口源

```kotlin
ProvideCouiMenuBackdrop { windowSource ->
    Box(Modifier.fillMaxSize().then(windowSource)) { pageContent() }
}
```

- 仅静态、全屏、不透明且自身不做缩放/透明度转场的主根，可用 `ProvideCouiMenuBackdrop(isolateContent = false)` 降低空闲离屏开销（子树 `Clear`/`DstIn` 需自行隔离）。弹窗与面板保持默认 `isolateContent = true`。

### 避坑

- **禁止自采样**：消费者不可在自身源子树内。正文内放 `ChipTabRow`、透明 `SegmentedControl` 或自绘模糊，须另建**兄弟节点**和独立源。
- **单节点专源**：一个 `CouiBackdrop` 只挂一节点，禁止跨页/跨窗复用（勿把主 Activity 源传给 Dialog）。
- **`ProvideCouiBackdrop` 不录制**：仅传已有源。缺不透明底色会导致模糊发黑或断层。

## 模糊与材质

优先用组件预设；渐进模糊用 `TopAppBar`/`TopAppBarSurface`。自绘面板将录制与显示节点设为兄弟关系，两层混色（API 33+）用 `rememberCouiMaterialEffect`：

```kotlin
val backdrop = rememberCouiBackdrop()
Box(Modifier.fillMaxSize()) {
    Box(Modifier.matchParentSize().couiBackdrop(backdrop).background(pageColor)) { backgroundContent() }
    Box(Modifier.drawCouiBackdrop(backdrop, shape = { panelShape }, effects = { blur(radiusPx) })) { panelContent() }
}
```

## 阴影与浮动表面

- **普通阴影（API 34+）**：`.couiShadow(...)` 放 `.background()` 和 `.clip()` **之前**；父级留出绘制余量。`CouiShadowOutline.RoundRect` 禁传 `clipping = true`（直接抛 `IllegalArgumentException`；仅 `Oval`/`SmoothCapsule` 支持）：

```kotlin
Box(Modifier.size(160.dp, 56.dp)
    .couiShadow(CouiShadowDefaults.menu(CouiTheme.isDark), CouiShadowOutline.SmoothCapsule, radius = 28.dp)
    .background(surfaceColor, CouiCapsuleShape))
```

- **浮动表面（API 34+）**：优先用 `Fab`、`NavigationBar`、`SearchBar`。改色须同步更新 `material`、`shadow` 与 `LocalCouiContourGlowEnabled.current`。自绘单、双、三主体依次用 `CouiFloatingRenderer.standalone()`、`CouiFloatingRenderer.pair()`、`CouiFloatingRenderer()`，分别配合 `couiFloatingSurface`、`couiFloatingPair`、`couiFloatingSurfaces`，三类不可混用，逐节点独立创建。
- **玻璃面板（API 34+）**：用 `Modifier.couiGlassPanel(backdrop = backdrop)`（COUI `Scaffold` 独立栏位或 `ProvideCouiBackdrop` 内可省略 `backdrop`，缺源抛 `IllegalStateException`），`shape` 只接收 `CouiShape`。改材质从 `CouiGlassPanelDefaults.material(...)` 开始（关染色传 `themeTint = Color.Transparent`，调参数可接 `.copy(...)`）。背景源须覆盖采样区域且排除面板，关闭 `foregroundComposition` 会回填矩形，不能补齐缺失的背景。需渲染器失败降级时先 `runCatching { CouiFloatingRenderer.standalone() }` 创建后传入 `renderer`；每个节点单独调用，外层留出投影空间。

## 点击反馈、回弹与融合

- **自定义行点击**：`.couiButtonFeedback` 与 `.clickable(source, indication = null, ...)` 共用同一 `MutableInteractionSource`；菜单展开持续高亮行时传 `hoverLocked = expanded`：

```kotlin
val source = remember { MutableInteractionSource() }
Modifier.couiButtonFeedback(CouiTheme.isDark, source, enabled, list = true, hoverLocked = expanded)
    .clickable(source, indication = null, enabled = enabled, role = Role.Button, onClick = onOpen)
```

- **缩放显隐**：用 `rememberCouiScaleVisibility(visible)`，在 `isPresent` 期间保留内容并挂 `Modifier.couiScaleVisibility(motion)`。自绘链读取 `scale.value` 和 `alpha.value`，并将 `foregroundBlurEffect` 赋给前景图层。宿主按 `visible` 控制交互。
- **纵向/横向回弹**：普通 `Column` 用 `.couiVerticalScroll(rememberScrollState())`，横向列表用 `.couiHorizontalScroll(rememberScrollState())`；`.padding(padding)` 放滚动**之后**。`LazyColumn` / 其他容器传独立 `overscrollEffect = rememberCouiOverscrollEffect()`，横向需设 `axis = CouiScrollAxis.Horizontal`。禁止跨列表共享、双层同轴滚动，或用于横向分页/侧滑。
- **横向融合（API 33+）**：同坐标系准备两个 `CouiMetaballBody`，背景与 `BlendMode.DstIn` 内容遮罩各自持有独立 `CouiMetaballRenderer`。跟随位移用 `rememberCouiMetaballFollowingTranslation`（像素），业务触发在松手完成时决定。

- **整行展开**：用 `RowZoomHost(activeKey, onDismissRequest)` 包裹常驻的 home 与详情，来源行挂 `Modifier.couiRowZoomSource(key, first, last)`。`activeKey` 和来源 key 由宿主持有且唯一；返回按钮与 `onDismissRequest` 更新同一状态。要共享标题位置时，目录标题使用 `Modifier.couiRowZoomTitle(text, sourceKey = key)`，详情大标题使用 `Modifier.couiRowZoomTitle(text)`。两端各标记一个单行标题。点击时先调用 `LocalCouiRowZoomHostState` 提供的 `open(activeKey, sourceKey)`，再同步更新选中项。用 `RowZoomDeferredContent` 为次要内容预留空间，可用非负 `frameOffset` 在详情首帧后错开组合，标题和首组操作留在外部。全屏自动解除圆角裁剪，避免重复裁剪整页。后台页面读 `LocalCouiRowZoomPageActive`；多级导航嵌套 Host，不复制动画实现。
