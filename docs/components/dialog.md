# 弹窗

`Dialog` 用于确认与警告，`SingleChoiceDialog` 用于从列表选择一项，`InputDialog` 用于单行输入，`LoadingDialog` 在任务执行时显示加载提示。这些组件位于 `io.github.wfc35286.coui.dialog`，显隐状态、文案、输入校验与业务提交均由宿主持有。

- **基础不透明弹窗**支持库的最低系统版本（API 31+）。
- **半透明模糊材质与轮廓光**：要求 Android 13（API 33）及以上，并需要宿主提供不包含本弹窗的窗口背景源（`backdrop`）。

## 基本用法

`Dialog` 支持两种显隐控制方式，接入时按是否需要**移动过程中实时采样背景**与**自定义退场动画**二选一：

1. **常驻组合传入 `visible`（推荐用于材质弹窗）**：将 `Dialog` 持续保留在组合中，通过 `visible` 切换展开与关闭。`visible = true` 开始入场，`false` 开始退场并在动画结束后释放窗口；背景模糊采样与卡片位移、缩放共用同一帧变换，支持动画中途反向。**不要在外层再用 `if (visible)` 包裹**，否则关闭时会直接销毁窗口、跳过退场动画。
2. **外层 `if (visible)` 控制（省略 `visible`）**：`visible` 默认为 `null`。由外层条件决定是否进入组合，使用系统窗口动画；此方式不提供卡片移动过程中的实时背景采样。

下面展示常驻组合的确认弹窗用法，文案、深浅色模式与回调均由宿主传入：

~~~kotlin
@Composable
fun ConfirmDialogExample(
    modifier: Modifier = Modifier,
    visible: Boolean,
    dark: Boolean,
    title: String?,
    message: String?,
    confirmLabel: String,
    cancelLabel: String,
    onConfirm: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    Dialog(
        modifier = modifier,
        visible = visible,
        onDismissRequest = onDismissRequest,
        dark = dark,
        title = title,
        message = message,
        confirmAction = CouiDialogAction(confirmLabel, onConfirm),
        dismissAction = CouiDialogAction(cancelLabel, onDismissRequest),
    )
}
~~~

若不需要实时背景采样，也可省略 `visible`，改由外层控制组合：

~~~kotlin
if (visible) {
    Dialog(
        onDismissRequest = onDismissRequest,
        title = title,
        message = message,
        confirmAction = CouiDialogAction(confirmLabel, onConfirm),
        dismissAction = CouiDialogAction(cancelLabel, onDismissRequest),
    )
}
~~~

接入时注意以下要点：

- **显式关闭由宿主控制**：点击按钮会触发 `CouiDialogAction.onClick`，**组件不会自动关闭弹窗**；需要在回调中由宿主将 `visible` 设为 `false`。系统返回键与点击遮罩区域会触发 `onDismissRequest`。
- **可选标题与正文**：`title` 和 `message` 可传 `null` 或空字符串，对应区域会自动隐藏。
- **主题默认解析**：省略 `dark` 与 `colors` 时自动读取局部 `CouiTheme` 或全局初始化策略，详见[外观与预设](../guide/appearance.md)。

## 显示位置

`Dialog` 的两个重载（`confirmAction` 和 `actionRows`）、`SingleChoiceDialog` 和 `InputDialog` 都通过 `placement` 设置窗口位置。COUI-Kit 默认在底部显示弹窗，不会根据设备类型自动切换位置。

**推荐由 App 自行判断是否为大屏设备。** 大屏设备应传入 `placement = CouiDialogPlacement.Center`，让弹窗居中显示。其他设备沿用默认的 `CouiDialogPlacement.Bottom`。示例中的 `isLargeScreen` 由 App 提供。

~~~kotlin
Dialog(
    visible = visible,
    onDismissRequest = onDismissRequest,
    title = title,
    placement = if (isLargeScreen) CouiDialogPlacement.Center else CouiDialogPlacement.Bottom,
    confirmAction = CouiDialogAction(confirmLabel, onConfirm),
)
~~~

`LoadingDialog` 固定居中，不接收 `placement`。[Demo 弹窗页](../../demo/src/main/java/io/github/wfc35286/coui/demo/DemoDialogSamples.kt) 提供“居中显示”开关，方便在同一设备上对比其他弹窗的两种位置。

## 多操作、主操作配色与自定义正文

通过 `neutralAction` 可添加第三个操作，通过 `CouiDialogActionStyle.Primary` 可突出主操作按钮；需要在正文中放置列表或[选择器](pickers.md)时，可使用尾随 `content` 槽位：

~~~kotlin
@Composable
fun MultiActionDialogExample(
    modifier: Modifier = Modifier,
    visible: Boolean,
    dark: Boolean,
    title: String,
    confirmLabel: String,
    cancelLabel: String,
    resetLabel: String,
    canConfirm: Boolean,
    onConfirm: () -> Unit,
    onReset: () -> Unit,
    onDismissRequest: () -> Unit,
    bodyContent: @Composable ColumnScope.() -> Unit,
) {
    Dialog(
        modifier = modifier,
        visible = visible,
        onDismissRequest = onDismissRequest,
        dark = dark,
        title = title,
        confirmAction = CouiDialogAction(
            text = confirmLabel,
            onClick = onConfirm,
            enabled = canConfirm,
            style = CouiDialogActionStyle.Primary,
        ),
        dismissAction = CouiDialogAction(cancelLabel, onDismissRequest),
        neutralAction = CouiDialogAction(resetLabel, onReset),
        content = bodyContent,
    )
}
~~~

- **按钮排布规则**：两个短按钮自动横排（`dismissAction` 在左、`confirmAction` 在右）；单个按钮、三个按钮，或任意按钮文案在均分宽度下放不下时，自动转为竖排（自上而下依次为 `neutralAction`、`confirmAction`、`dismissAction`）。
- **主操作与破坏性配色**：`CouiDialogActionStyle.Primary` 默认使用当前主题的强调填色（`controlAccent`），需要覆盖时传入 `colors = CouiDialogDefaults.primaryActionColors(accent)`；`neutralAction` 默认使用破坏性文字色（`colors.destructive`）；`enabled = false` 仅禁用对应按钮。
- 普通按钮透出纯色面板或已染色模糊面板的底色，浅色主题压暗按钮，深色主题提亮按钮。关闭模糊材质的染色时，普通按钮使用原生半透明白底。传入 `CouiDialogAction.colors` 可指定该按钮的底色与文字色。
- 正文超出可用高度时，`message` 和 `content` 一起滚动，标题和底部操作区保持固定。若正文使用 Material 3 的 `Text` 等组件，宿主需自行声明 Material 3 依赖。

### 自定义底部操作行

需要一颗通栏按钮加两颗并排按钮时，使用 `actionRows` 重载。每行从布局起始侧开始排列，按钮均分该行可用宽度。受窗口宽度或字体大小影响时，放不下的行按声明顺序拆成竖排，操作区仍与正文滚动分开。

~~~kotlin
Dialog(
    visible = visible,
    onDismissRequest = onDismiss,
    title = title,
    message = message,
    actionRows = listOf(
        listOf(CouiDialogAction(
            text = confirmLabel,
            onClick = onConfirm,
            style = CouiDialogActionStyle.Primary,
        )),
        listOf(
            CouiDialogAction(cancelLabel, onDismiss),
            CouiDialogAction(laterLabel, onLater),
        ),
    ),
)
~~~

可声明 1 至 4 行，每行至少提供一个操作。宽度不足拆行后，实际显示的行数可能更多。按钮样式和配色由各自的 `CouiDialogAction` 指定，关闭弹窗由操作回调负责。`confirmAction`、`dismissAction` 与 `neutralAction` 属于自动排布重载。

## 单选弹窗

当设置项需要从多个候选值中选择时，可用 `SingleChoiceDialog` 保持标题和底部操作区固定，说明和选项共用滚动区。需要确认后再保存时，打开前将当前值复制到草稿，点选只更新草稿。

~~~kotlin
val close = { showChoices = false }
SingleChoiceDialog(
    visible = showChoices,
    title = title,
    message = description,
    items = options,
    selectedValue = draft,
    onItemSelected = { draft = it },
    onDismissRequest = close,
    actionRows = listOf(listOf(
        CouiDialogAction(cancelLabel, close),
        CouiDialogAction(confirmLabel, {
            currentValue = draft
            close()
        }),
    )),
)
~~~

- 用 `message` 在标题下、选项前补充说明。省略或传入空白文本时隐藏说明区。
- 用 `CouiSingleChoiceItem(value, text)` 定义候选项。至少提供一项，选项值须唯一且稳定，文案须非空白。用 `icon` 添加行首图标，槽位内的 [COUI `Icon`](icons.md#基本显示)（以及启用 M3 适配时的 Material 3 `Icon`）省略 `tint` 自动继承选项行内容色与禁用态，显式传 `tint` 覆盖，传 `tint = Color.Unspecified` 保留原色。用 `enabled = false` 禁用该项；传 `selectedValue = null` 时初始无选中项。
- `actionRows` 可声明 0 至 4 行操作，每行至少一个按钮。默认省略底部操作区。需要点选即保存时，可在 `onItemSelected` 中保存并关闭。
- `onDismissRequest` 接收返回键和外点关闭请求。底部各按钮由自己的 `onClick` 决定行为，可复用同一个关闭回调。将组件留在组合中，用 `visible` 控制退场。
- API 33+ 且有窗口背景源时默认启用模糊材质。传 `material = null` 可使用纯色表面。

## 独立输入框与按钮

`InputDialog` 内部的下划线输入框与 `Dialog` 操作栏按钮已拆为独立组件，分别位于 `io.github.wfc35286.coui.textfield` 与 `io.github.wfc35286.coui.button`，可在普通页面或自定义弹层中直接组合使用。详见 [下划线输入框](text-field.md#下划线输入框) 与 [按钮](button.md)。

在 `Dialog` 的 `content` 槽位中自由组合 `UnderlinedTextField` 时，外层按 `CouiDialogDefaults.contentPadding`（`24.dp`）对齐水平边距，并给输入框传入水平 `0.dp` 的 `contentPadding`（无标题用 `PaddingValues(vertical = 15.dp)`，带 `title` 用 `PaddingValues(top = 10.dp, bottom = 11.dp)`）。**若输入框位于弹窗正文最底部、紧邻底部操作按钮，建议外层底部保留 `18.dp` 间距**（同 `InputDialog`），避免底线紧贴按钮：

~~~kotlin
var draft by rememberSaveable { mutableStateOf("") }
UnderlinedTextField(
    modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = CouiDialogDefaults.contentPadding)
        .padding(bottom = 18.dp),
    value = draft,
    onValueChange = { draft = it },
    contentPadding = PaddingValues(vertical = 15.dp),
    placeholder = nameHint,
)
~~~

独立使用 `Button`：

~~~kotlin
Button(
    text = saveLabel,
    onClick = { onSave(draft) },
    enabled = draft.isNotBlank(),
    style = CouiButtonStyle.Primary,
)
~~~

## 输入型弹窗

需要在弹窗中进行单行输入时使用 `InputDialog`。宿主通过 `TextFieldState` 持有草稿，可通过 `inputTransformation` 在实际编辑范围内过滤输入和粘贴。弹窗使用专用的输入排版与提示色。

下面的示例仅在输入非空时启用保存按钮。

~~~kotlin
@Composable
fun RenameDialogExample(
    modifier: Modifier = Modifier,
    visible: Boolean,
    dark: Boolean,
    accent: Color,
    title: String,
    message: String?,
    placeholder: String?,
    saveLabel: String,
    cancelLabel: String,
    clearLabel: String,
    onDismissRequest: () -> Unit,
    onSave: (String) -> Unit,
) {
    val editor = rememberTextFieldState()
    InputDialog(
        modifier = modifier,
        visible = visible,
        state = editor,
        onDismissRequest = onDismissRequest,
        dark = dark,
        accent = accent,
        title = title,
        message = message,
        placeholder = placeholder,
        clearContentDescription = clearLabel,
        confirmAction = CouiDialogAction(
            text = saveLabel,
            onClick = { onSave(editor.text.toString()) },
            enabled = editor.text.isNotBlank(),
        ),
        dismissAction = CouiDialogAction(cancelLabel, onDismissRequest),
    )
}
~~~

接入 `InputDialog` 时注意以下规则：

- 从值回调迁移时，用 `rememberTextFieldState(initialText = initialText)` 保存草稿，提交时读取 `state.text`。输入过滤移到 `inputTransformation`。
- **草稿生命周期与提交**：编辑不会自动保存或关闭弹窗。若将 `rememberTextFieldState()` 放在常驻组合的弹窗外层或内部，关闭后再次打开会保留上次输入；需要每次打开清空草稿时，可在打开时重置 `state`，或改用外层 `if (visible)` 包裹。
- **校验、计数与清除按钮**：长度限制、错误态（`counterIsError`）与 `counter` 文案均由宿主持有并传入。`clearContentDescription` 默认使用库内双语文案，显式传空白串会抛出异常；清除按钮仅在获焦且内容非空时出现，点击仅清空文本并保持焦点，不触发提交。程序性调用 `state.edit` 与清除操作不经过 `inputTransformation`。
- **焦点与键盘策略**：默认 `autoFocus = true`，窗口获焦后自动请求输入焦点并弹出软键盘；设为 `false` 时需用户手动点击输入区。传入 `visible` 时，卡片会随键盘展开和收起平滑移动并同步背景采样，关闭（`visible = false`）时立即释放焦点并收起键盘；省略 `visible` 时使用系统 `ADJUST_RESIZE` 避让键盘。两种方式均**不要**在弹窗内部叠加 `imePadding()`。

### 宿主页的键盘避让

输入弹窗打开后，宿主页仍可能收到键盘尺寸变化；若宿主页无条件叠加 `imePadding()`，页面会在弹窗键盘升起时跟着抬高并露出窗口底色。

宿主页优先在根容器外侧使用 `Modifier.background(bg).windowInsetsPadding(rememberCouiImeInsets())`（自动临时切换 `adjustResize`，并在弹窗夺焦时阻止本页占位增大，详见[宿主页面接入](../guide/secondary-pages.md#3-键盘避让ime)）；若宿主页面因自定义需求坚持使用原生 `imePadding()`，须仅在 `LocalWindowInfo.current.isWindowFocused` 为真时启用：

~~~kotlin
val imeInsets = rememberCouiImeInsets()
val pageModifier = Modifier.fillMaxSize().background(pageBackground).windowInsetsPadding(imeInsets)
~~~

## 显示加载弹窗

`LoadingDialog` 在屏幕中央显示循环转动的弧线和一行提示。把调用常驻留在组合中，由宿主在任务开始和结束时更新 `visible`：

~~~kotlin
@Composable
fun TaskLoadingDialogExample(
    modifier: Modifier = Modifier,
    isWorking: Boolean,
    loadingMessage: String,
    onDismissRequest: (() -> Unit)? = null,
) {
    LoadingDialog(
        modifier = modifier,
        visible = isWorking,
        message = loadingMessage,
        onDismissRequest = onDismissRequest,
    )
}
~~~

- **文案与交互**：提示过长时以省略号收尾。默认屏蔽点击遮罩关闭；传入 `onDismissRequest` 后，系统返回键可请求宿主关闭，若需点击外部也请求关闭请同时设置 `dismissOnClickOutside = true`。
- **状态归属**：宿主负责实际任务生命周期与关闭请求，通过 `visible` 控制窗口显隐。

## 使用背景材质

弹窗默认使用不透明表面。在 Android 13（API 33）及以上，可在宿主页外层使用 `ProvideCouiMenuBackdrop` 录制窗口背景，并向 `Dialog` 或 `InputDialog` 传入 `material` 与 `backdrop`：

~~~kotlin
@Composable
fun HostPageWithDialogExample(
    modifier: Modifier = Modifier,
    dialogVisible: Boolean,
    dark: Boolean,
    title: String,
    message: String,
    confirmLabel: String,
    cancelLabel: String,
    onConfirm: () -> Unit,
    onDismissRequest: () -> Unit,
    pageContent: @Composable () -> Unit,
) {
    ProvideCouiMenuBackdrop { windowSource ->
        Box(Modifier.fillMaxSize().then(windowSource)) {
            pageContent()
        }

        val backdrop = rememberCouiWindowBackdrop()
        val material = if (CouiDialogDefaults.isMaterialSupported() && backdrop != null) {
            CouiDialogDefaults.material(dark)
        } else {
            null
        }

        Dialog(
            modifier = modifier,
            visible = dialogVisible,
            onDismissRequest = onDismissRequest,
            dark = dark,
            title = title,
            message = message,
            confirmAction = CouiDialogAction(confirmLabel, onConfirm),
            dismissAction = CouiDialogAction(cancelLabel, onDismissRequest),
            material = material,
            backdrop = backdrop,
        )
    }
}
~~~

- **版本与背景源校验**：当 `material != null` 时，系统低于 API 33 或未通过 `backdrop` / `ProvideCouiMenuBackdrop` 提供有效背景源会直接抛出异常。不支持材质时传入 `material = null`，使用不透明表面。`InputDialog` 与 `LoadingDialog` 使用相同的材质接入方式。
- **背景源节点边界**：`Dialog` 必须放在 `windowSource` 修饰的页面内容节点之外，不能让弹窗自身进入背景源，也不要只在弹窗内部新建背景源来代替宿主背景。
- 启用材质时，`colors.dimAmount` 同时控制窗口遮罩与面板采样的压暗强度。面板先压暗采样，再做模糊。底图恢复到面板尺寸后，先按 `mix` 的 alpha 逐通道混合 RGB，再执行 `blendMode`；若 `themeTint` 非透明，则在最后按库内固定强度执行保亮度染色（`Color.Transparent` 关闭，仅 `material != null` 时生效，不透明表面、白光轮廓及文字按钮不参与染色）。模糊等级为 `0` 时直接混色。窗口外遮罩由系统独立淡入淡出。传入 `visible` 时，入场在窗口完成布局后开始，背景模糊采样与卡片当前帧位置、缩放实时同步。参见[外观与预设](../guide/appearance.md#背景材质染色)。

## 圆角与外观

- **配色（`colors`）**：默认使用 `CouiDialogDefaults.themeColors(dark)`，自定义时可基于 `themeColors(dark)` 或 `CouiDialogDefaults.colors(dark)` 复制调整；`dimAmount` 必须在 `0f..1f` 范围内。
- **圆角与轮廓（`shape`、`cornerRadius`）**：默认 `shape = CouiDialogDefaults.shape`（`CouiShape(45.dp, 3f)`），`cornerRadius = Dp.Unspecified` 表示自动从 `CouiShape` 解析圆角半径与权重。更换为其他 `CouiShape` 时保持 `cornerRadius = Dp.Unspecified`（或传入一致的半径）；若改用非 `CouiShape` 的自定义 `Shape` 且开启材质轮廓，必须显式传入有限非负的 `cornerRadius`（轮廓权重使用 `Dialog` 预设），未开启材质时仅用于裁剪。

## 参数与行为速查

| 参数 | 默认值 | 行为说明 |
| --- | --- | --- |
| `visible` | `null` | `Boolean?` 可选参数。传 `Boolean` 时常驻组合执行入退场动画并实时同步背景采样；省略（`null`）时由外层 `if (visible)` 控制，使用系统窗口动画。 |
| `onDismissRequest` | 必填 | 系统返回键或点击弹窗外遮罩时触发；不会自动关闭弹窗，需由宿主更新状态。 |
| `confirmAction` | 必填 | 确认按钮配置；`text` 不能为空白，使用 `Primary` 样式且省略 `colors` 时默认采用主题强调填色。 |
| `dismissAction` / `neutralAction` | `null` | 可选取消与第三操作；`neutralAction` 默认使用破坏性文字色。 |
| `placement` | `CouiDialogPlacement.Bottom` | 传 `CouiDialogPlacement.Center` 可[居中显示](#显示位置)。`LoadingDialog` 固定居中，无此参数。 |
| `material` / `backdrop` | `null` | API 33+ 背景材质配置与窗口背景源；`material` 非空时必须同时具备 API 33+ 与有效背景源。 |
| `themeTint` | `CouiTheme.materialTintFor(dark)` | 模糊材质染色基准色，采用库内固定染色强度；传 `Color.Transparent` 关闭染色。仅 `material != null` 时生效，`material == null` 忽略。 |
| `properties` | `usePlatformDefaultWidth = false` | `DialogProperties` 配置；`InputDialog` 额外要求保留 `decorFitsSystemWindows = true`。 |
| `autoFocus` | `true` | `InputDialog` 窗口获焦后自动请求输入焦点并弹出键盘（独立的 `UnderlinedTextField` 默认为 `false`）。 |

## 装配注意事项

- **自定义 `properties` 的保留项**：自定义 `DialogProperties` 时如需维持 COUI 弹窗宽度与外边距策略，请保留 `usePlatformDefaultWidth = false`；`InputDialog` 还**必须**保留 `decorFitsSystemWindows = true`，否则会抛出异常。
- **模糊半径语义**：`CouiDialogMaterial.blurRadius` 为 Fast Kawase 引擎等级（`0` 或不小于 `10`），并非高斯像素或 `sigma` 值。
- **无障碍触摸浏览**：开启系统 TalkBack 触摸浏览时，弹窗会自动禁用点击遮罩关闭（`dismissOnClickOutside`），用户可通过系统返回或无障碍操作关闭。
- **能力边界**：极小尺寸弹窗及推荐/AI 支付专用按钮暂不支持。

## 源码与完整示例

- **公开入口与预设** [Dialog.kt](../../coui/src/main/java/io/github/wfc35286/coui/dialog/Dialog.kt)、[SingleChoiceDialog.kt](../../coui/src/main/java/io/github/wfc35286/coui/dialog/SingleChoiceDialog.kt)、[InputDialog.kt](../../coui/src/main/java/io/github/wfc35286/coui/dialog/InputDialog.kt)、[LoadingDialog.kt](../../coui/src/main/java/io/github/wfc35286/coui/dialog/LoadingDialog.kt)、[CouiDialogDefaults.kt](../../coui/src/main/java/io/github/wfc35286/coui/dialog/CouiDialogDefaults.kt)（独立组件见 [Button.kt](../../coui/src/main/java/io/github/wfc35286/coui/button/Button.kt)、[UnderlinedTextField.kt](../../coui/src/main/java/io/github/wfc35286/coui/textfield/UnderlinedTextField.kt)）
- **Demo 完整示例**：[DemoDialogSamples.kt](../../demo/src/main/java/io/github/wfc35286/coui/demo/DemoDialogSamples.kt)、[DemoDialogInputSample.kt](../../demo/src/main/java/io/github/wfc35286/coui/demo/DemoDialogInputSample.kt)
