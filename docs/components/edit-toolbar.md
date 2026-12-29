<!-- Copyright © 2026 wfc35286-coui -->

# 图片编辑工具栏 EditToolbar

`EditToolbar` 用于图片编辑页底部的互斥工具选择，宿主持有当前选中工具。组件位于 `io.github.wfc35286.coui.edittoolbar`，需要 Android 14（API 34+）和排除工具栏自身的不透明 SDR `CouiBackdrop` 正文背景源；不依赖 Material 3 或图标模块。

## 最小用法

放入 COUI `Scaffold.bottomBar` 时可省略 `backdrop` 和 `renderer`，并自动读取当前背景源：

~~~kotlin
@RequiresApi(34)
@Composable
fun PhotoEditorActions(
    items: List<CouiEditToolbarItem<String>>,
    selectedTool: String,
    onToolSelected: (String) -> Unit,
) {
    EditToolbar(
        items = items,
        selectedValue = selectedTool,
        onSelected = onToolSelected,
    )
}
~~~

`items` 提供稳定唯一的业务 `value`、本地化 `label` 与 `ImageVector`。宿主保存 `selectedTool`，并在 `onToolSelected` 中更新；图标与标签由 COUI 同步设色。点击当前项也会调用回调，重复点击是否执行同一业务动作由宿主决定。

## 选择、可见性与布局

- `selectedValue` 必须属于非空 `items`；每项 `value` 唯一且 `label` 非空白，否则会触发 `require` 异常。组件提供单选组与 Tab 语义，禁用项仍保留可访问的禁用状态。
- `enabled` 控制整栏选择和横向滚动，`CouiEditToolbarItem.enabled` 可单独禁用项目。禁用状态关闭按压、触摸形变、横向滚动与跟手光，并显示禁用态颜色。按住并横向拖动时复用与 `NavigationBar` 同源的 COUI 触摸形变、位移和按压通道，材质与前景同步运动；该通道只观察触摸，横向列表仍正常滚动，不会因拖动而让果冻反馈被消费取消。
- `visible` 控制整栏缩放显隐。需要播放退场动画时保留组件组合；隐藏期间停用滚动、移除整栏无障碍语义，工具区仍保留布局占位。
- 胶囊高 `56.dp`，使用 `28.dp` 标准 RoundRect；宽度随项目增长并限制在 `460.dp`。原厂项宽 `51.dp`、间距 `8.dp`，标签 `49.dp` / `8.sp`、单行尾部省略。两侧 `16.dp` 是胶囊相对页面的外边距；胶囊内部滚动视口覆盖全宽，不再额外缩进。超宽项目可横向滚动，滑到首/末后仍可继续拖动并松手回弹；选中项变化会自动滚入视口。横向边界回弹复用 [`couiHorizontalScroll`](../effects/overscroll.md) 与 `CouiScrollPhysics`，触觉和边界物理与纵向页面共用实现。
- 组件内置底部 `WindowInsets.tappableElement` 和悬浮留白，两侧使用固定 `16.dp` 边距，不叠加横向安全区。勿再包 `navigationBarsPadding()`。IME 避让由宿主页面处理。预览容器需在胶囊上下留出约一个胶囊高度的空间；若紧贴卡片底边，拖动果冻位移会被宿主边界裁住。`EditToolbar` 已统一在自身 `graphicsLayer` 上裁剪与触摸变换，宿主不要再给同一节点叠加静态 `clip` 或额外轮廓绘制；端部灰蒙按上面的 50dp 内容渐隐规则由组件内部完成。

## 外观与宿主接线

默认外观采用 Gallery 深色编辑画布：填色 `#232323`、标准 RoundRect 半径 `28.dp`、选中前景 `#FFB200`、普通前景 `#73FFFFFF`、禁用前景 `#33FFFFFF`。深色交互分支默认固定，不随宿主系统主题变化。底色、边缘描边与内阴影由同一个浮动材质绘制，采用 Gallery `TYPE_FRAMEWORK_CAPSULE_3` 的暗色参数（描边 alpha `0.8`、宽 `2.5.dp`、内侧 fade-in `0.03`）；浅色对应 `0.25` / `2.5.dp` / `0.1`。`contourGlowEnabled = false` 时关闭描边/内晕。左右两端的内容渐隐采用原厂 `EditorLinearListView` 的 50dp DST_IN 遮罩：只淡化被视口裁到的图标和文字，不改变材质、圆角或边缘光；左侧在 `scroll` 非零时渐隐，右侧在未到末尾时渐隐，中间滑动时两侧渐隐，静态短列表不渐隐。与 Gallery 私有 native/material 合成并非逐像素兼容。选中只改变图标和文字颜色，不增加独立选中底块；自定义外观可通过 `CouiEditToolbarStyle`。

第三方容器需要在正文兄弟节点挂载 `rememberCouiBackdrop()` 与 `.couiBackdrop(backdrop)`，并把同一源传给工具栏。源须覆盖不透明 SDR 正文且排除工具栏自身。每个工具栏绘制节点使用独立的 `CouiFloatingRenderer.standalone()`；默认 renderer 初始化失败会向宿主抛出，需自行显示替代界面时可预先用 `runCatching` 创建后传入。[背景采样与浮动表面](../effects/backdrop.md)

互斥编辑工具使用 `EditToolbar`；多个并列操作使用 [`FloatingToolbar`](floating-toolbar.md)。

## 源码与 Demo

- **公开 API 与预设**：[EditToolbar.kt](../../coui/src/main/java/io/github/wfc35286/coui/edittoolbar/EditToolbar.kt)、[CouiEditToolbarDefaults.kt](../../coui/src/main/java/io/github/wfc35286/coui/edittoolbar/CouiEditToolbarDefaults.kt)
- **完整示例**：[DemoEditToolbar.kt](../../demo/src/main/java/io/github/wfc35286/coui/demo/DemoEditToolbar.kt)
