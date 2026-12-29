# 分组、列表行与交互控件

## Group 与 Item

相邻设置项放同一 `Group`，卡片内用 `Divider`，底注用 `Group.footer` 或 `Footer`：

```kotlin
val colors = CouiPageDefaults.themeColors()
Group(title = groupTitle, footer = note, colors = colors) {
    Item(enabled = enabled, onClick = onOpen,
        title = { Text(text = title, kind = CouiTextKind.ItemTitle, color = if (enabled) colors.title else colors.disabled) },
        summary = { Text(text = summary, kind = CouiTextKind.ItemSummary, color = if (enabled) colors.summary else colors.disabled) })
    Divider()
}
```

### 避坑

- **边距叠加**：`Group`、`Footer` 已带 `16.dp` 水平边距与组间距，父容器勿加同向 padding。
- **禁用态文字未变灰**：`Item.enabled` 只控点击反馈，不改文字色；须手动按 `enabled` 切 `colors.title`/`colors.disabled`。
- **双重反馈**：自定义 `toggleable`/`selectable`/`clickable` 行，省略 `Item.onClick`。带前导图标时给 `Divider` 设对齐标题起始边的 `startIndent`。
- **多项分组首尾 `2.dp` 与遮罩覆盖**：非单项 `Group`（可见项 > 1）的首项顶部、尾项底部各加 `2.dp`（单项不加）。须将 `2.dp` 并入 `Item.contentPadding` 的 `top`/`bottom`，并在 `couiButtonFeedback`/交互 Modifier 之前叠加 `Modifier.defaultMinSize(minHeight = CouiPageDefaults.rowMinHeight + 2.dp)`；**禁在 `Group` 首尾放 `Spacer(2.dp)` 或给 `Item.modifier` 外加 `padding(top/bottom = 2.dp)`**，否则按压遮罩与点击热区留白缝（条件隐藏或展开子行时按当前可见首尾计算）。

## Button

`io.github.wfc35286.coui.button.Button` 为独立胶囊操作按钮，提供 `CouiButtonStyle.Secondary`（默认）、`Primary`、`Transparent` 三档（`Dialog` 的 `CouiDialogActionStyle`/`CouiDialogActionColors` 为其别名），通过尾随 `RowScope` 内容槽放置文字、纯图标或图标加文字，自动提供启用/禁用态内容色与 `CouiButtonDefaults.textStyle()`（与 `CouiTextKind.Button` 同源；本页示例图标统一使用核心 `io.github.wfc35286.coui.icon.Icon`）：

```kotlin
// 1) 普通次按钮 / 主题色主按钮 / 透明按钮（API 31+；M3 宿主直接放 Text，原生可用 io.github.wfc35286.coui.text.Text(text = ..., kind = CouiTextKind.Button)）
Button(onClick = onCancel) { Text(cancelText, maxLines = 2, overflow = TextOverflow.Ellipsis) }
Button(Modifier.fillMaxWidth(), onClick = onSave, enabled = canSave, style = CouiButtonStyle.Primary) {
    Text(saveText, maxLines = 2, overflow = TextOverflow.Ellipsis)
}
Button(onClick = onSkip, style = CouiButtonStyle.Transparent) { Text(skipText, maxLines = 2, overflow = TextOverflow.Ellipsis) }

// 2) 纯图标正圆（传 PaddingValues(0.dp) 避免默认水平 12.dp 撑宽破坏正圆）与图标 + 文字
Button(onClick = onToggle, style = CouiButtonStyle.Primary, contentPadding = PaddingValues(0.dp)) {
    Icon(modifier = Modifier.size(20.dp), imageVector = icon, contentDescription = label)
}
Button(onClick = onShare, style = CouiButtonStyle.Secondary) {
    Icon(modifier = Modifier.size(18.dp), imageVector = shareIcon, contentDescription = null)
    Spacer(Modifier.width(6.dp))
    Text(shareText, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

// 3) 自定义强调色与警告色（整颗强调 / 仅内容变色）
Button(onClick = onDelete, style = CouiButtonStyle.Primary, colors = CouiButtonDefaults.primaryColors(errorColor)) {
    Text(deleteText, maxLines = 2, overflow = TextOverflow.Ellipsis)
}
Button(onClick = onRemove,
    colors = CouiButtonDefaults.secondaryColors().copy(content = errorColor, disabledContent = errorColor.copy(alpha = 0.38f))) {
    Text(removeText, maxLines = 2, overflow = TextOverflow.Ellipsis)
}

// 4) 按钮自身实时背景模糊材质（API 34+；backdrop 必须为不含本按钮的不透明兄弟节点）
val backdrop = rememberCouiBackdrop()
Box(Modifier.fillMaxWidth()) {
    Box(Modifier.matchParentSize().couiBackdrop(backdrop)) { /* 不透明背景 */ }
    Button(onClick = onStart, backdrop = if (Build.VERSION.SDK_INT >= 34) backdrop else null,
        style = CouiButtonStyle.Primary) { Text(startText, maxLines = 2, overflow = TextOverflow.Ellipsis) }
}
```

### 避坑

- **入口校验与门槛**：API 31–33 传非空 `backdrop` 抛 `IllegalStateException`，低版本须传 `null`。旧 `Button(text = ..., onClick = ...)` 已弃用（保留过渡重载，空白文案抛 `IllegalArgumentException`），新代码统一用尾随 `content` 槽位。
- **纯图标正圆内边距与无障碍**：默认 `contentPadding` 为水平 `12.dp`、垂直 `4.dp`；纯图标正圆/紧凑胶囊必须传 `contentPadding = PaddingValues(0.dp)`（否则默认 `44.dp` + `24.dp` 图标变成 `48.dp × 44.dp` 胶囊或小尺寸下裁切图标），并给图标传非空 `contentDescription`；图标加文字时图标 `contentDescription = null`。
- **禁止自采样与双重模糊**：`backdrop` 只能挂在兄弟背景节点上，勿包住按钮；模糊 `Dialog` 内部用 `CouiDialogAction`，不要再给按钮传 `backdrop`。
- **重名与交互**：与 M3 同文件混用时用 `import io.github.wfc35286.coui.button.Button as CouiButton`；`interactionSource` 由组件内部管理；按住拖拽越过阈值会自动接管移动防止带动父页滚动，宿主无需禁滚。
- **短文字按钮宽度**：默认最小 `44.dp × 44.dp`（左右内边距各 `12.dp`）；「重试」「启用」等两字独立按钮除非水平空间非常紧张，推荐加 `Modifier.widthIn(min = 80.dp)` 设最小宽度，更长文案仍可自动撑宽且高度保持默认。

## TextField 与 UnderlinedTextField

`io.github.wfc35286.coui.textfield.TextField` 为无边框输入行，放进 `Group` 组成单行或带 `Divider` 的多行/展开表单卡片；前置下拉触发器用 `TextFieldSelector` 配合 `Menu`：

```kotlin
val menuAnchor = rememberCouiMenuAnchor(CouiPageDefaults.horizontalMargin)
Group {
    TextField(modifier = Modifier.padding(vertical = 2.dp), value = phone, onValueChange = onPhoneChange,
        placeholder = phoneHint,
        leading = {
            Icon(
                modifier = Modifier.size(CouiPageDefaults.iconSize),
                imageVector = phoneIcon,
                contentDescription = null,
            )
        },
        prefix = {
            Box {
                TextFieldSelector(text = label, expanded = menuOpen, onClick = { menuOpen = true })
                Menu(expanded = menuOpen, onDismissRequest = { menuOpen = false }, items = items, onItemClick = onSelect,
                    anchor = menuAnchor)
            }
        })
}
```

### 避坑

- **卡片与分隔线**：`TextField` 默认透明无圆角，放入 `Group` 时给单行 `TextField` 或多行外层 `Column` 加 `Modifier.padding(vertical = 2.dp)` 对齐原厂 `56.dp` 单行卡高与展开零跳动；带 `24.dp` 前导图标的多行同卡用 `Divider(startIndent = CouiTextFieldDefaults.iconDividerIndent)` 与 `Spacer(Modifier.size(CouiPageDefaults.iconSize))` 对齐首行文字。
- **重载、顶部小标题、行数与自动聚焦**：需要编辑事务、撤销或 `InputTransformation`/`OutputTransformation` 时用 `TextFieldState` 重载；`TextField` 与 `UnderlinedTextField` 均支持可选静态顶部小标题 `title: String? = null`（`16sp` Medium 标题配 `15sp` 正文，点击标题同样聚焦、禁用自动变灰，省略 `contentPadding` 时自动切到 `titledContentPadding` 上 `10.dp`/间距 `4.dp`/下 `11.dp`），通过 `minLines` / `maxLines` 统一控单/多行（均为 `1` 自动单行，任一大于 `1` 自动多行；`minLines <= 0` 或 `maxLines < minLines` 入口抛异常），并均支持 `autoFocus = true` 在窗口获焦后自动聚焦弹键盘（同一页面至多开启一处）。
- **槽位着色与禁用**：`textStyle.color` 会被 `colors` 覆盖；组件不自动改写 `leading` / `trailing` 内图标的颜色与禁用态（核心 `Icon` 默认随主题取 `onSurface`，仅在同步自定义 `colors` 或随 `enabled = false` 切换禁用色时显式传 `tint`），禁用输入行时同步给 `TextFieldSelector` 或自定义槽位按钮处理禁用态。密码值与明文开关使用 `remember` 而非 `rememberSaveable`。
- **下划线输入框**：需要底部焦点展开线、可选顶部小标题、前置图标、清除按钮、字符计数或尾部操作按钮（如密码显隐开关；无 `prefix` 下拉选择器）时，用同包 `UnderlinedTextField(value = text, onValueChange = { text = it }, title = label, clearable = true, minLines = 1, maxLines = 1, placeholder = hint, counter = ..., counterIsError = ..., leading = ..., trailing = ...)` 或 `TextFieldState` 重载；未传 `title` 时默认 `contentPadding = CouiTextFieldDefaults.underlinedContentPadding`（水平 `16.dp` 对齐 `Group` 卡片、垂直 `15.dp`，底线画在水平内边距之内）。外层已有水平边距（如在 `Dialog.content` 中自由组合）时，改传水平 `0.dp` 的 `contentPadding`（无标题 `PaddingValues(vertical = 15.dp)`、带 `title` `PaddingValues(top = 10.dp, bottom = 11.dp)`）；若该输入框位于弹窗正文最底部紧邻操作按钮，外层底部建议留 `18.dp`（同 `InputDialog`），避免底线紧贴按钮。`leading` 位于左侧且底线从输入区起边开始；右侧按 `counter` → `×` → `trailing` 顺序共用底部焦点线，多行时与前置图标保持垂直居中。设 `clearable = false` 隐藏 `×`；`clearable = true` 时 `clearContentDescription` 默认内置双语文案（显式传空白抛错）。颜色覆盖走 `CouiTextFieldDefaults.underlinedColors(dark)`（`indicator = Color.Transparent` 可仅聚焦显线）。
- **键盘避让防空白带**：含 `TextField` / `UnderlinedTextField` 的边到边页面在滚动容器 / `Scaffold` 外侧用 `Modifier.background(bg).windowInsetsPadding(rememberCouiImeInsets())`，不要在未配 `adjustResize` 的 Activity 上裸用 `imePadding()`，以免与系统 `ADJUST_PAN` 叠加在键盘上方露出空白带（也避免 `TextFieldSelector` 弹出 `Menu` 时失焦闪跳）。

## Switch

独立即时生效：`Switch(checked = checked, onCheckedChange = onChange)`（包 `io.github.wfc35286.coui.switch`）。
异步等待直接用内置 `loading`：`Switch(checked = checked, onCheckedChange = onRequest, enabled = canChange, loading = saving, loadingDescription = savingDesc)`。

整行开关由 `Item` 管点击与语义，尾部滑块保留拖动并共用 `interactionSource`：

```kotlin
val view = LocalView.current; val source = remember { MutableInteractionSource() }; val interactive = enabled && !loading
Item(modifier = Modifier.couiButtonFeedback(CouiTheme.isDark, source, interactive, list = true)
    .toggleable(checked, source, null, interactive, Role.Switch) { target ->
        view.performCouiHapticFeedback(CouiHapticFeedback.Switch); onCheckedChange(target)
    }, title = title, trailing = { Switch(checked = checked, onCheckedChange = null,
    onDragCheckedChange = onCheckedChange, interactionSource = source, enabled = enabled, loading = loading, loadingDescription = loadingDesc) })
```

### 避坑

- 勿外挂 `CircularProgressIndicator`，勿用 `enabled = false` 冒充加载。
- 加载中点行仍提交：检查 `Item.toggleable` 是否漏用 `enabled && !loading`。
- 只要点击不要拖动：省略 `onDragCheckedChange`，保持 `onCheckedChange = null`。

## Checkbox 与 RadioButton

两者**纯绘制，无点击和无障碍语义**。整行共享 `MutableInteractionSource`；单选组外加 `Modifier.selectableGroup()`；独立放置也须包隐藏涟漪的点击热区与语义：

```kotlin
val source = remember { MutableInteractionSource() }
Item(Modifier.couiButtonFeedback(CouiTheme.isDark, source, enabled, list = true)
    .toggleable(checked, source, null, enabled, Role.Checkbox, onCheckedChange),
    trailing = { Checkbox(checked = checked, enabled = enabled) }, title = checkTitle)
// RadioButton: 改用 selectable(selected, source, null, enabled, Role.RadioButton, onSelect)
```

## Slider

拖动更新状态用 `onValueChange`，松手/键盘调节后持久化用 `onValueChangeFinished`：`Slider(Modifier.semantics { contentDescription = title }, value = level, onValueChange = { level = it }, valueRange = 0f..4f, steps = 3, showTickMarks = true, onValueChangeFinished = { onSave(level) })`。

传入 `hapticEnabled = false` 可关闭滑条的内置触感反馈。

- **避坑**：`steps` 只计端点**之间**点数（`0f..4f` 要 5 档传 `steps = 3`）；隐藏刻度设 `showTickMarks = false` 并保留 `steps`，删 `steps` 会失量化步进。

## ProgressBar

**API 33+**，使用 `io.github.wfc35286.coui.progressbar.ProgressBar`，无需 `CouiBackdrop`。默认细轨跟随主题。

**浅色背景下不推荐开启追光（锥光）**，建议保留默认值 `showConicLight = false`。以卡片实际底色为准，固定深色卡片可传 `dark = true` 和 `showConicLight = true`。

```kotlin
if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    ProgressBar(
        modifier = Modifier.fillMaxWidth().height(48.dp).semantics { contentDescription = playbackLabel },
        progress = fraction,
        playing = playing,
        bufferedProgress = bufferedFraction,
        onSeek = { next -> seekTo(next) },
        elapsedText = { p -> formatTime((p * durationSeconds).toLong()) },
        durationText = totalText,
    )
} else {
    fallbackProgressBar()
}
```

### 避坑

- **提交与显示** 点击到位、慢拖松手、快甩惯性结束时各提交一次，键盘与无障碍立即提交。在 `onSeek` 中更新显示值，异步回执由宿主管理。省略 `onSeek` 为只读，保留 `onSeek` 且 `enabled = false` 为禁用态。
- **`elapsedText` 必读入参 `p`**：拖动与惯性期间组件仅通过该回调参数提供预览进度；直接读取外部 `fraction` 会导致时间不随手变化。
- **轨道粗细** `thickness` 是有限正值，默认 `4.dp`。`Modifier.height` 控制整体高度。`expandBackgroundOnPress` 默认为 `false`。设为 `true` 后，按住时仅背景展开，空间充足时每侧展开轨道厚度的 20%，最少 2 dp。启用锥光时，外层卡片须留出光尾空间。
- **进度与缓冲** `progress` 和非空的 `bufferedProgress` 须有限。拖动时缓冲位置由宿主持有，缓冲色默认从底轨色推导，使用不透明底轨时显式传入 `bufferedColor`。
- **触摸反馈** 按下时锥光沿用暂停动画收起，跟手光在背景内渐入。松手后跟手光淡出，锥光按播放状态恢复。跟手光独立于播放状态和 `showConicLight`。
- **锥光编译失败** 省略 `renderer` 时首次启用锥光才编译。需要提前处理失败时，使用 `remember { runCatching { CouiConicProgressRenderer() } }`，每个节点独立持有。[进度条](https://github.com/ItosEO/COUI-Kit/blob/main/docs/components/progress-bar.md)

## Chip

`io.github.wfc35286.coui.chip.Chip`（API 31+）无需 `backdrop`。用 `shape` 修改默认胶囊轮廓，`icon` 放前置图标，`label` 放 COUI `Text`。单选分类用 `ChipTabRow`。

```kotlin
Chip(onClick = { onSearch(query) }) {
    Text(text = query, kind = CouiTextKind.Chip)
}
```

## ChipTabRow

**API 34+**。放在背景源之外并留足投影空间；前置筛选菜单按钮放 `leadingAction` 避免切走分类：

```kotlin
Box {
    Box(Modifier.matchParentSize().couiBackdrop(backdrop).background(pageColor))
    ChipTabRow(items = items, selectedKey = selectedKey, onSelectedKeyChange = onSelect, backdrop = backdrop,
        leadingAction = { ChipTabButton(onClick = onOpenFilter, contentDescription = filterDesc, backdrop = backdrop, icon = filterIcon) })
}
```

- **避坑**：`items` 的 `key` 须唯一，非空时 `selectedKey` 须在列表中；`leadingAction` 要退场动画时保留内容只切 `leadingActionVisible`。

## SegmentedControl

普通填色 **API 31+**；传非空 `backdrop` 的透明模糊 **API 34+**，低版本传入抛 `IllegalStateException`。`Group` 或 `BottomSheet` 卡片内省略 `backdrop`：

```kotlin
SegmentedControl(Modifier.fillMaxWidth().padding(20.dp, 12.dp), labels = options.map { it.label },
    selectedIndex = options.indexOfFirst { it.id == draftId }, onSelected = { draftId = options[it].id })
```

仅直接贴在图片、渐变或面板底图上且需透出变化时，才传兄弟 `backdrop` + 独立 `CouiFloatingRenderer.standalone()`（失败回退填色）；省略 `renderer` 时也须自行确保 `Build.VERSION.SDK_INT >= 34`。
**避坑**：卡片内勿传 `rememberCouiSheetSurfaceBackdrop()`（透出卡片背后色）；`labels` 非空且 `selectedIndex` 须有效（删项前先修正）。

## WheelPicker 与 CalendarPicker

单列 `WheelPicker(value = ..., onValueChange = ..., valueRange = ..., label = ...)`；日历 `CalendarPicker(value = ..., onValueChange = ..., minDate = ..., maxDate = ...)`（两者首位参数均为 `modifier`，建议具名传参）。
多列（如 24h 时分）锁定 LTR 并用 `couiPickerSelectionLines` 画共享线，回调读同一 `MutableIntState` 最新值防快速滑动丢值：

```kotlin
CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
    Row(modifier.fillMaxWidth().couiPickerSelectionLines(CouiTheme.colorScheme.outlineVariant)
        .padding(vertical = CouiPickerDefaults.padding), verticalAlignment = Alignment.CenterVertically) {
        WheelPicker(Modifier.weight(1f), mins.intValue / 60, { mins.intValue = it * 60 + mins.intValue % 60 },
            0..23, hLabel, formatter = twoDigits, visualWidth = 76.dp, visualAlignment = Alignment.End)
        WheelPicker(Modifier.weight(1f), mins.intValue % 60, { mins.intValue = (mins.intValue / 60) * 60 + it },
            0..59, mLabel, formatter = twoDigits, repeatIntervalMillis = 100, visualWidth = 76.dp, visualAlignment = Alignment.Start)
    }
}
```

### 避坑

- **`WheelPicker`**：`valueRange` 非空且 `value in valueRange`；`textSize`/`focusTextSize` 为 `Dp`（不叠 SP 缩放）；对称垂直 padding 放 `couiPickerSelectionLines` 内侧。
- **`CalendarPicker`**：左右箭头仅翻月，等 `onValueChange` 再更新选中日；收紧范围前先钳制 `value`；点月份标题切内置滚轮。嵌入弹窗/面板时打开复制草稿，确认写回。
