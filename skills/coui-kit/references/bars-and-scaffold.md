<!-- Copyright © 2026 wfc35286-coui -->

# Scaffold、顶栏、底栏、FAB 与输入栏

## Scaffold

将顶栏、底栏、FAB 放入 COUI `Scaffold` 槽位即可自动采样正文；容器须有界宽高：

```kotlin
Scaffold(topBar = { TopAppBar(title = title) }, containerColor = CouiPageDefaults.themeColors().background) { padding ->
    LazyColumn(Modifier.fillMaxSize().consumeWindowInsets(padding), contentPadding = padding, content = rows)
}
```

### 避坑

- 普通 `Column` 配 `couiVerticalScroll` 时，`.padding(padding)` 与 `.consumeWindowInsets(padding)` **放在滚动之后**，否则内容无法滚入栏位下方。
- 勿在 COUI 顶栏/底栏外重复加 `statusBarsPadding()` / `navigationBarsPadding()`。
- 含输入框的边到边页面在滚动容器或 `Scaffold` **外侧**用 `Modifier.background(bg).windowInsetsPadding(rememberCouiImeInsets())` 缩小视口（自动临时切换 `adjustResize` 并防 `Menu` / 弹窗夺焦跳动；勿在未配 `adjustResize` 的 Activity 上裸加 `imePadding()`，否则会与系统 `ADJUST_PAN` 双重上移并在键盘上方露出空白带）。

## TopAppBar 与 TopAppBarSurface

COUI `Scaffold` 直接用 `TopAppBar(title = title)`；M3 `Scaffold` 须显式挂载正文源：

```kotlin
val backdrop = rememberCouiBackdrop()
androidx.compose.material3.Scaffold(topBar = { TopAppBar(title = title, backdrop = backdrop) }) { padding ->
    LazyColumn(Modifier.fillMaxSize().couiBackdrop(backdrop).background(MaterialTheme.colorScheme.background)
        .consumeWindowInsets(padding), contentPadding = padding, content = rows)
}
```

- 自定义多行固定顶栏用同一 `TopAppBarSurface(backdrop = backdrop)` 包裹，内部处理一次 `Modifier.windowInsetsPadding(CouiTopAppBarDefaults.windowInsets)`（`TopAppBar` 已内置）。
- **只要模糊不要渐变遮罩**：`TopAppBar` 传 `colors = CouiTopAppBarDefaults.colors(backgroundColor = Color.Transparent)`；`TopAppBarSurface` 传 `gradientColor = Color.Transparent`。
- 渐进模糊后端（API 33+ 默认 Compose）：用 `ProvideCouiTopAppBarBlur(useComposeBlur)` 或 `useCouiBlur` 切换。

## 折叠顶栏

`LargeTopAppBar` 折叠大标题（`expandedHeight > collapsedHeight > 0.dp`）；大标题带常驻搜索改用 `CollapsingTopAppBar`：

```kotlin
val list = rememberLazyListState()
val behavior = CouiTopAppBarDefaults.exitUntilCollapsedScrollBehavior(list)
val density = LocalDensity.current // backdrop / background 接线同上
androidx.compose.material3.Scaffold(Modifier.nestedScroll(behavior.nestedScrollConnection),
    topBar = { LargeTopAppBar(title = title, scrollBehavior = behavior, backdrop = backdrop) }) { insets ->
    val padding = remember(behavior.state, insets, density) { behavior.state.contentPadding(insets, density) }
    LazyColumn(Modifier.fillMaxSize().couiBackdrop(backdrop).background(bg).consumeWindowInsets(insets),
        state = list, contentPadding = padding, content = rows)
}
```

带常驻搜索替换 `topBar`：

```kotlin
CollapsingTopAppBar(state = behavior.state, searchState = search, backdrop = backdrop,
    title = titleText, color = MaterialTheme.colorScheme.onSurface) {
    SearchBar(state = search, query = query, onQueryChange = onQueryChange, onExpandedChange = onExpandedChange,
        placeholder = hint, cancelText = cancelText, clearDescription = clearDesc, shadowProgress = behavior.state.collapsedFraction)
}
```

### 避坑

- **收起后顶部留白**：须用 `behavior.state.contentPadding(insets, density)`；`.consumeWindowInsets(insets)` 仍传原始 `insets`。
- **直接筛选原列表时绑定 `ScrollableState`**：搭配 `CollapsingTopAppBar` + `SearchBar` 且搜索期间允许滚动原正文时，须传底层正文 `ScrollableState` 给 `exitUntilCollapsedScrollBehavior(scroll)` / `rememberCouiCollapsingAppBarState(scroll)`，避免滚离顶部后取消搜索误展开大标题并丢失顶栏模糊。
- `LargeTopAppBar` 的 `title` 槽须继承槽位样式；COUI `Scaffold` 可省略手动 `backdrop`。

## TopAppBarButton

**API 34+**。顶栏内直接调用。顶栏外传 `backdrop`，或从 `ProvideCouiBackdrop` / COUI `Scaffold` 栏位获取背景源。背景源须排除按钮自身，缺少背景源时抛出异常。独立按钮可用普通 `Row` 排列。`TopAppBarButtonGroup` 依赖顶栏过渡浮层。弹菜单见[按钮菜单](overlays.md#按钮菜单)。

自定义顶栏按钮样式时，优先复用 `CouiTopAppBarButtonDefaults.style()` 返回的材质。顶栏搜索框和搜索按钮使用 `style(search = true)`。直接调用该对象的 `material()` 或 `systemMaterial()` 会跳过主题底色 `barMaterialBase`，仅设置 `themeTint` 无法恢复完整的主题配色。

## NavigationBar

**API 34+**。放入 COUI `Scaffold.bottomBar`，勿叠 `navigationBarsPadding()`：

```kotlin
NavigationBar(
    items = items, selectedIndex = index, onSelection = onNav,
    leftAction = CouiNavigationBarAction(themeIcon, themeDesc, visible = showLeft, onClick = onToggleTheme),
    rightAction = CouiNavigationBarAction(addIcon, addDesc, visible = showRight, onClick = onAdd,
        style = CouiNavigationBarDefaults.coloredActionStyle()),
)
```

- 省略 `style` 默认使用透明附件；`coloredActionStyle()` 省略 `containerColor` 即跟随主题强调色；`onClick` 可为 `null`（只保留拖拽与按压光效）。
- 中间胶囊固定 `CouiCapsuleShape`，由顶层 `material` / `themeTint` / `lightColor` 控制；左右附件各自通过 `CouiNavigationBarAction.style` 控制。
- `showLabels` 默认 `true`；设为 `false` 时隐藏标题文字并居中显示 `26.dp` 图标（`CouiNavigationItem.title` 仍用作无障碍描述）。
- 拖动底栏只预选，松手才提交。跨标签触感默认开启，传 `hapticFeedbackEnabled = false` 可关闭。选中胶囊默认关闭。
- 与 `HorizontalPager` 联动时，传 `showSelectionIndicator = true, pagerState = pager, selectedIndex = pager.targetPage`。页序须与标签一致。胶囊跟随正文拖动和惯性，宿主在 `onSelection` 中调用 `animateScrollToPage` 时胶囊保持在目标标签。见[底栏示例](https://github.com/ItosEO/COUI-Kit/blob/main/docs/components/navigation-bar.md#跟随-horizontalpager)。

### 避坑

- **顶层 `material` / `themeTint` 不作用于透明附件**：它们只影响中间胶囊；透明附件需同步材质或关闭染色时，传 `style = CouiNavigationBarDefaults.transparentActionStyle(material = customMaterial)`。
- 整栏显隐使用 `NavigationBar(visible = …)`，布局保留原高度。仅收起附件时保留 `CouiNavigationBarAction` 实例并将其 `visible` 设为 `false`。传 `null` 会立即移除该附件。
- **自定义附件样式**：`CouiNavigationBarActionStyle.shape` 须使用 `CouiShape`，`shadow` 须同步读取 `LocalCouiContourGlowEnabled.current`。
- **门槛与稳定位置**：API 31–33 或 `CouiFloatingRenderer()`（**不可用 `standalone()`**）创建失败时同槽位回退宿主普通底栏；切页保持底栏与 `renderer` 处于稳定组合位置。
- `items` 非空且 `selectedIndex` 有效；勿对图标预乘状态透明度。

## FloatingToolbar

**API 34+**。编辑页底部的悬浮操作放入 COUI `Scaffold.bottomBar`，勿外叠 `navigationBarsPadding()`（组件内置 `WindowInsets.tappableElement` 横向/底部安全区及悬浮边距，收起整栏时保留占位；IME 避让由宿主页处理）。调用 `FloatingToolbar(items = actions, onItemClick = onAction, visible = showBar)`，各项使用稳定的 `CouiFloatingToolbarItem.value`，可通过顶层 `dark`、`style` 与 `themeTint`（同步作用于“更多”菜单）定制外观。详见[悬浮操作栏](https://github.com/ItosEO/COUI-Kit/blob/main/docs/components/floating-toolbar.md)。

## EditToolbar

**API 34+**。图片编辑页的底部工具选择放入 COUI `Scaffold.bottomBar`，可省略 `backdrop`；第三方容器须传入不含工具栏自身的不透明 SDR 正文源。宿主保存 `selectedValue`，点击后通过 `onSelected` 更新；`visible = false` 时保留组件组合以播放退场动画。默认交互分支匹配 Gallery 黑色编辑画布，标签单行尾部省略，使用 28dp RoundRect。默认底色、描边与内阴影由同一个浮动材质绘制，采用 Gallery Capsule 3 的公开参数适配。左右边缘使用原厂同源的 50dp DST_IN 内容渐隐，只淡化被裁到的图标和文字，不改变胶囊/边缘光；左侧仅在 `scroll` 非零时渐隐，右侧仅在未到末尾时渐隐。两侧 16dp 是胶囊外边距，内部滚动视口不额外缩进。工具栏内置底部 `WindowInsets.tappableElement` 和悬浮留白，勿重复 `navigationBarsPadding()`；IME 避让由宿主处理。按住滑动时复用与导航栏同源的 COUI 触摸形变/按压通道，只观察触摸，不消费横向滚动。预览区须在上下预留约一个胶囊高度，避免果冻位移被卡片底边裁住。超宽项目可横向滚动，选中项自动滚入视口。详见[图片编辑工具栏](https://github.com/ItosEO/COUI-Kit/blob/main/docs/components/edit-toolbar.md)。

`EditToolbar` 为互斥编辑工具选择提供选中态；`FloatingToolbar` 用于并列执行操作。编辑栏内部使用 `couiHorizontalScroll`，滑到两端仍可继续拖动并松手回弹；横向越界的库门槛与 `couiVerticalScroll` 相同（API 31+）。

## Fab

**API 34+**。放 `Scaffold.floatingActionButton`，默认强调色省略 `material` 和 `shadow`；指定颜色时用同一 `color` 配对传入（示例图标使用核心 `io.github.wfc35286.coui.icon.Icon` 与可选 `CouiIcons`）：

```kotlin
val dark = CouiTheme.isDark; val c = CouiFabDefaults.containerColor(CouiFabColor.Notes, dark)
Fab(onClick = onAdd, material = CouiFabDefaults.material(c, dark),
    shadow = CouiFabDefaults.shadow(c, LocalDensity.current.density, LocalCouiContourGlowEnabled.current)) {
    Icon(imageVector = CouiIcons.Filled.Add, contentDescription = addDesc)
}
```

### 避坑

- **相邻多 `Fab` 互擦投影**：必传 `foregroundComposition = true` 并用不含按钮的不透明 SDR 正文源。
- 默认内容色在日夜均为不透明白色，COUI `Icon`（及启用 M3 适配后的 M3 `Icon`）省略 `tint` 即可继承；传 `contentColor = Color.Unspecified` 继承外部内容色；每个按钮须使用独立的 `renderer`。

## TopAppBarSearch 与 SearchBar

- `TopAppBarSearch`（**API 34+**）：放 `TopAppBar` `title` 槽 + `actions` 槽放 `TopAppBarSearchButton`，共用 `rememberCouiTopAppBarSearchState(expanded)`；`BackHandler(expanded)` 与取消按钮共用关闭逻辑（清查询、收键盘）。低版本改用 `SearchBar` 或宿主入口。
- **顶栏操作间距**由宿主设置，`TopAppBarButtonGroup` 将按钮向末端排列。需要等距时，以按钮的可见表面为准。搜索按钮占宽 `48.dp`，圆形表面宽 `40.dp`。用 `TopAppBarSearchAction(visibleWhileSearching = true)` 保留分类按钮时，可用 `Modifier.padding(start = if (expanded) 0.dp else 4.dp)` 补齐收起态中搜索与分类的间距，展开搜索时收回这段留白。`4.dp` 为宿主示例值。
- `SearchBar`（API 31–33 填色，API 34+ 浮动材质）：独立结果层覆盖原列表时保留底层节点以维持滚动位置；`search.active` 期间同步禁用底层滚动、点击、焦点并 `clearAndSetSemantics {}`；上层结果层按 `search.active` 保留退场绘制、按 `search.expanded` 控制交互与自身滚动。
- **避坑**：两者内置搜索图标，勿再放放大镜。

## MessageInputBar

**API 34+**。放 COUI `Scaffold.bottomBar`（第三方容器传不含自身的正文源），`onSubmit` 与 `primaryAction.onClick` 共用提交函数。
**避坑**：组件已补底部导航栏占位，宿主只处理 IME 避让，勿叠底部留白；`placeholderMaxLines > 0`。
