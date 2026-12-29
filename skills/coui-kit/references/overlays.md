<!-- Copyright © 2026 wfc35286-coui -->

# 浮层：Menu、Dialog 与 BottomSheet

三类浮层均依赖根部[窗口背景源](backdrop-and-effects.md#窗口源)（`ProvideCouiMenuBackdrop`）且**保持调用常驻**。

| 组件 | 显隐参数 | API 33+ 有窗口源时的材质默认行为 |
| --- | --- | --- |
| `Menu` | `expanded: Boolean` | 自动启用模糊与光效（无源回退纯色） |
| `Dialog` / `InputDialog` / `LoadingDialog` | `visible: Boolean` | 默认 `material = null`，**须显式传 `material` + `backdrop`** |
| `SingleChoiceDialog` | `visible: Boolean` | 自动启用，传 `material = null` 使用纯色表面 |
| `BottomSheet` | `visible: MutableState<Boolean>` | 省略 `material` 即自动启用 |

## Menu

### 设置行菜单

要使用行宽并按触点弹出，共享 `anchor`，行加 `.couiMenuAnchor(anchor)` 并在 `onClick` 调 `anchor.open`（示例图标使用核心 `io.github.wfc35286.coui.icon.Icon` 与可选 `CouiIcons`）：

```kotlin
val anchor = rememberCouiMenuAnchor(); var expanded by remember { mutableStateOf(false) }
Box {
    Item(Modifier.couiMenuAnchor(anchor), onClick = { anchor.open { expanded = true } },
        trailing = { Icon(imageVector = CouiIcons.Outlined.Popup, contentDescription = null) }, title = title)
    Menu(anchor = anchor, expanded = expanded, onDismissRequest = { expanded = false },
        items = items, onItemClick = { expanded = false; onSelect(it.value) })
}
```

展开期高亮触发行：在 `Item` 用 `couiButtonFeedback(..., list = true, hoverLocked = expanded)` + `clickable`，并**省略 `Item.onClick`**。

### 按钮菜单

用仅包单个按钮的 `Box` 并列放按钮与 `Menu`，**省略 `anchor`** 按按钮左/右缘定位（前置选择器等需相对控件居中并避开屏幕边距时，传 `anchor = rememberCouiMenuAnchor(CouiPageDefaults.horizontalMargin)`，无需 `couiMenuAnchor` 修饰符）；API 31–33 换宿主按钮：

```kotlin
var expanded by remember { mutableStateOf(false) }
Box {
    if (Build.VERSION.SDK_INT >= 34) TopAppBarButton(onClick = { expanded = true }) { moreIcon() }
    else androidx.compose.material3.IconButton(onClick = { expanded = true }) { moreIcon() }
    Menu(expanded = expanded, onDismissRequest = { expanded = false }, items = items,
        onItemClick = { expanded = false; onSelect(it.value) }, offset = DpOffset(0.dp, 4.dp))
}
```

### 避坑

- **位置或紧贴图标**：`Box` 误包整排按钮，或 `Menu` 放进按钮内容槽。确保 `Box` 仅包单个按钮。
- **变纯色**：检查根部 `ProvideCouiMenuBackdrop`，或是否被内层传 `null` 屏蔽。
- `CouiMenuItem` 限两级（`children` 不可再嵌 `children`）。单选用 `selected`，默认沿用普通内容色且不绘制额外选中底块；传 `Menu(..., showSelectionCheckmark = true)` 或为项设 `checked = true` 显示行尾勾（同时作用于子菜单；带 `children` 的父项保留展开图标，禁用项不绘勾）。`checked` 是独立行尾勾状态（`null` 为普通项），不触发额外选中背景。
- 自定义非 `CouiShape` 的 `CouiMenuStyle` 须传 `radius`。行尾 `CouiIcons.Outlined.Popup` 仅作提示，不旋转、不单绑点击；可按页面主题指定次要色 `tint`。

## Dialog 系列

推荐由 App 自行判断是否为大屏设备。大屏设备上的 `Dialog`（两个重载）、`SingleChoiceDialog` 和 `InputDialog` 应传入 `placement = CouiDialogPlacement.Center` 居中显示，其他设备沿用默认的底部位置。COUI-Kit 不会自动判断设备类型。`LoadingDialog` 固定居中，不接收 `placement`。

```kotlin
var visible by rememberSaveable { mutableStateOf(false) }
val backdrop = rememberCouiWindowBackdrop()
val material = if (CouiDialogDefaults.isMaterialSupported() && backdrop != null) CouiDialogDefaults.material(CouiTheme.isDark) else null
Dialog(visible = visible, onDismissRequest = { visible = false }, title = title, message = message,
    placement = if (isLargeScreen) CouiDialogPlacement.Center else CouiDialogPlacement.Bottom,
    confirmAction = CouiDialogAction(confirmText, { onConfirm(); visible = false }),
    dismissAction = CouiDialogAction(cancelText, { visible = false }), material = material, backdrop = backdrop)
```

- `Dialog` 的 `message` 和 `content` 共用滚动区，标题和底部操作区保持固定。多行操作用 `Dialog(actionRows = ...)`（1–4 行，每行非空）。
- 普通按钮跟随纯色面板或已染色模糊面板的底色；主操作（`CouiDialogActionStyle.Primary`）默认取主题强调填色，需要覆盖时传 `colors = CouiDialogDefaults.primaryActionColors(accent)`。单独指定任意按钮配色可传 `CouiDialogAction.colors`。
- **`SingleChoiceDialog`**：使用 `CouiSingleChoiceItem(value, text)` 描述选项；`actionRows` 为空时省略按钮区，各按钮执行自己的 `onClick`，返回和外点触发 `onDismissRequest`。
  - **说明文字**：可选参数 `message` 默认为 `null`；非空白时显示在标题下、选项前并随选项滚动，标题和底部操作区保持固定。
  - **图标颜色**：`icon` 槽中的核心 COUI `Icon` 省略 `tint` 即直接继承选项行内容色（含禁用态）；启用 `CouiMaterial3Style` 时，Material 3 `Icon` 也同样继承。显式传 `tint` 可指定颜色，传 `tint = Color.Unspecified` 可保留图标原色（如功能色/多色）。
  - **提交时机**：点选触发 `onItemSelected(value)`，即时提交时可在回调中保存并关闭；需要点「确定」才提交时，每次打开用已保存值初始化草稿并将 `selectedValue` 绑定到草稿，点选只更新草稿，「确定」的 `onClick` 保存并关闭，取消、返回和外点只关闭。
- **`InputDialog`**：接收 `TextFieldState`，可传 `inputTransformation` 过滤用户编辑；打开时初始化草稿，保存失败后重新打开可沿用原草稿：

```kotlin
val draft = rememberTextFieldState() // 打开时: draft.edit { replace(0, length, name); selection = TextRange(name.length) }
InputDialog(state = draft, visible = editing, title = title, clearContentDescription = clearText,
    onDismissRequest = { editing = false }, confirmAction = CouiDialogAction(saveText, {
        onRename(recordId, draft.text.toString()); editing = false
    }, enabled = draft.text.isNotBlank()), dismissAction = CouiDialogAction(cancelText, { editing = false }),
    material = material, backdrop = backdrop)
```

- **`LoadingDialog`**：`LoadingDialog(visible = loading, message = loadingText, material = material, backdrop = backdrop)`。默认拦返回键；支持取消传 `onDismissRequest`（允许点外取消加 `dismissOnClickOutside = true`）。
- 独立的下划线输入框与胶囊操作按钮分别位于 `io.github.wfc35286.coui.textfield.UnderlinedTextField` 和 `io.github.wfc35286.coui.button.Button`，用法与避坑见 [UnderlinedTextField](list-and-controls.md#textfield-与-underlinedtextfield) 与 [Button](list-and-controls.md#button)。在 `Dialog` 的 `content` 中自由放置 `UnderlinedTextField` 时，外层按 `CouiDialogDefaults.contentPadding`（`24.dp`）对齐且 `contentPadding` 水平传 `0.dp`（无标题 `PaddingValues(vertical = 15.dp)`、带 `title` `PaddingValues(top = 10.dp, bottom = 11.dp)`）；若该输入框为弹窗正文最底部元素紧邻操作按钮，外层底部建议保留 `18.dp` 间距（同 `InputDialog`），避免底线紧贴按钮。

### 避坑

- **启用材质**：`Dialog`、`InputDialog` 和 `LoadingDialog` 需要显式开启；传入非空 `material` 时需要 API 33+ 与有效窗口源。
- **外包 `if (visible)`**：立即毁窗，丢退场动画。
- **`require` 崩溃**：`CouiDialogAction.text`、`LoadingDialog.message`、显式传入的 `InputDialog.clearContentDescription` 不可空白。
- 自定义非 `CouiShape` 开材质须传 `cornerRadius`。宿主页优先用 `rememberCouiImeInsets()` 自动防弹窗夺焦抬高；使用原生 `imePadding()` 时须仅在 `LocalWindowInfo.current.isWindowFocused` 为真时启用。

## BottomSheet

面板和弹窗共用 `CouiDialogPlacement`。大屏窗口建议由宿主传入 `Center`，省略 `placement` 时仍贴底。居中模式保留下拉关闭，正文无需补底部导航栏间距。

传 `MutableState<Boolean>` 本身并保持常驻。关闭前二次确认时，让 `onDismissRequest` 与取消按钮共用确认流程，确认后再改 `visible.value = false`。顶部按钮弹菜单放 `CouiSheetButton.popupContent`；`CouiSheetButton.icon` 槽中的核心 `Icon`（及启用 M3 适配后的 M3 `Icon`）省略 `tint` 自动继承按钮内容色与禁用态，需保留原色时传 `tint = Color.Unspecified`：

```kotlin
val visible = rememberSaveable { mutableStateOf(false) }
val draft = rememberSaveable { mutableIntStateOf(0) }
Item(title = timeTitle, onClick = { draft.intValue = savedValue; visible.value = true })
BottomSheet(visible = visible, titleContent = { Text(text = title, kind = CouiTextKind.SheetTitle) },
    placement = if (isLargeScreen) CouiDialogPlacement.Center else CouiDialogPlacement.Bottom,
    leadingButton = CouiSheetButton(onClick = { visible.value = false }, label = cancelText, enabled = visible.value),
    trailingButton = CouiSheetButton(onClick = { onSave(draft.intValue); visible.value = false }, label = saveText, enabled = visible.value)) {
    /* 正文；含 LazyColumn 必传 scrollableContent = false */
}
```

### 避坑

- **与键盘间多空白**：`BottomSheet` 自带底栏与 IME 避让，正文勿加 `imePadding()` / `navigationBarsPadding()`。
- **正文 `LazyColumn` 滚不动或手势冲突**：传 `scrollableContent = false`。
- **卡片内控件勿传 `rememberCouiSheetSurfaceBackdrop()`**：它会透出卡片背后底色。
