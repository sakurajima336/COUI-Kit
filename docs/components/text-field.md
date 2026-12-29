# 输入框

`io.github.wfc35286.coui.textfield` 提供两种页面输入原语：无边框输入行 `TextField`（可搭配前置下拉触发器 `TextFieldSelector`）以及带焦点下划线、可选前置图标、清除按钮、输入计数与尾部槽位的输入框 `UnderlinedTextField`。组件本身不绘制卡片外壳，值、校验、展开与业务提交均由宿主持有。

- **系统版本要求**：支持库最低系统版本（API 31+），无需背景采样源与 Material 3。
- **选型建议**：常规分组表单、带前置选择器或无底线多行输入用 `TextField`；需要底部焦点展开线、清除按钮、字符计数或密码/尾部操作图标时用 `UnderlinedTextField`；需要完整输入弹窗请用 [InputDialog](dialog.md)，底部聊天输入请用 [消息输入栏](message-input-bar.md)。

## 基本用法

将 `TextField` 直接放进 `Group`，省略外观参数即可自动跟随当前 `CouiTheme`（含 `coui-material3` 配色与字体族）：

~~~kotlin
var location by rememberSaveable { mutableStateOf("") }

Group {
    TextField(
        modifier = Modifier.padding(vertical = 2.dp),
        value = location,
        onValueChange = { location = it },
        placeholder = "地点",
    )
}
~~~

`value` + `onValueChange` 适用于常规表单；需要编辑事务、撤销栈、选区控制或 `inputTransformation` / `outputTransformation` 时，改用 `state: TextFieldState` 重载。两套重载统一通过 `minLines` 与 `maxLines` 控制行数（默认均为 `1` 即单行；任一大于 `1` 自动进入多行）。

## 高频场景

### 同卡可展开多行输入

需要把多个关联字段放进同一张卡片（例如联系人姓名由单行展开为多行）时，在同一 [Group](group.md) 中组合多个 `TextField` 与 [Divider](divider.md)。带 `24.dp` 前导图标时，后续行传入等宽 `Spacer` 占位，分隔线使用 `CouiTextFieldDefaults.iconDividerIndent`（`52.dp`）与首行文字起边对齐。前导图标示例使用核心的 `io.github.wfc35286.coui.icon.Icon` 和可选的 [`CouiIcons`](icons.md)：

~~~kotlin
Group {
    Column(Modifier.padding(vertical = 2.dp)) {
        TextField(
            value = if (expanded) prefix else fullName,
            onValueChange = { if (expanded) prefix = it else fullName = it },
            placeholder = if (expanded) "名称前缀" else "姓名",
            leading = {
                Icon(
                    modifier = Modifier.size(CouiPageDefaults.iconSize),
                    imageVector = CouiIcons.Filled.UserCircle,
                    contentDescription = null,
                )
            },
            trailing = { expandToggleButton() },
        )
        AnimatedVisibility(visible = expanded) {
            Column {
                Divider(startIndent = CouiTextFieldDefaults.iconDividerIndent)
                TextField(
                    value = familyName,
                    onValueChange = { familyName = it },
                    placeholder = "姓氏",
                    leading = { Spacer(Modifier.size(CouiPageDefaults.iconSize)) },
                )
            }
        }
    }
}
~~~

原厂输入卡片无论单行或多行都在卡片上下固定留出 `2.dp`（单行卡高 `56.dp`，内部每行保持 `52.dp`）；由于 `TextField` 不带整行按压遮罩，直接在 `Group` 内用 `padding(vertical = 2.dp)` 包裹输入内容即可，展开或动态加行时首行零跳动。若卡片内同时混排可点击的 [Item](item.md)，仍按[多项分组首尾留白](group.md#多项分组的首尾留白)处理。

### 前置类型选择器

在 `prefix` 槽位放置 `TextFieldSelector`，由宿主配合 [Menu](menu.md) 持有选项与展开状态。整块文案与倒三角均可点击（按压与展开圆形遮罩仅落在倒三角图标上），点击选择器与尾部按钮会优先消费事件，不连带聚焦输入框；传入 `rememberCouiMenuAnchor(CouiPageDefaults.horizontalMargin)` 即可按原厂按钮锚点规则定位（横向以选择器居中并约束在 `16.dp` 卡片边距内，纵向距选择器 `8.dp` 且空间不足时自动上翻或回顶覆盖）：

~~~kotlin
val menuAnchor = rememberCouiMenuAnchor(CouiPageDefaults.horizontalMargin)

Group {
    TextField(
        modifier = Modifier.padding(vertical = 2.dp),
        value = phone,
        onValueChange = { phone = it },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        placeholder = "号码",
        leading = {
            Icon(
                modifier = Modifier.size(CouiPageDefaults.iconSize),
                imageVector = CouiIcons.Filled.Call,
                contentDescription = null,
            )
        },
        prefix = {
            Box {
                TextFieldSelector(
                    text = selectedLabel,
                    expanded = menuExpanded,
                    onClick = { menuExpanded = true },
                )
                Menu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    items = phoneTypeItems,
                    onItemClick = { item ->
                        selectedLabel = item.value
                        menuExpanded = false
                    },
                    anchor = menuAnchor,
                )
            }
        },
    )
}
~~~

`TextFieldSelector` 不绑定 `Menu` 或背景源，文案限宽 `37.dp..105.dp` 单行省略，右侧自带 `400ms` 旋转倒三角与 `1.dp × 14.dp` 竖向分隔线（`showDivider = false` 可隐藏竖线）。需要「自定义标签」入口时，可在菜单回调中打开 [InputDialog](dialog.md)。

### 多行输入与宿主状态

两套重载均可直接传入 `minLines` 与 `maxLines`（`maxLines` 默认等于 `minLines`），例如固定双行传 `minLines = 2, maxLines = 2`，随内容增长并限制上限传 `maxLines = 5`；超出上限后在输入区内部滚动，槽位与首行顶部对齐。复杂多行编辑推荐使用 `TextFieldState` 重载：

~~~kotlin
val note = rememberTextFieldState()

Group(title = "备注") {
    TextField(
        modifier = Modifier.padding(vertical = 2.dp),
        state = note,
        minLines = 2,
        maxLines = 5,
        placeholder = "添加备注",
    )
}
~~~

### 带小标题的分组表单

需要每行带有固定顶部小标题（例如属性编辑卡、VPN/代理配置或静态 IP 配置）时，直接给 `TextField` 或 `UnderlinedTextField` 传入 `title`。标题使用 `16sp` Medium 排版，下方输入正文与占位提示同步切至 `15sp` Regular（对齐原厂 `COUIInputPreference` / `COUIInputView` 层级），点击标题区域同样聚焦下方输入框，禁用时自动切换禁用色；省略 `contentPadding` 时自动启用 `CouiTextFieldDefaults.titledContentPadding`（上 `10.dp`、标题与输入区间距 `4.dp`、下 `11.dp`）：

~~~kotlin
Group {
    Column(Modifier.padding(vertical = 2.dp)) {
        TextField(value = name, onValueChange = { name = it }, title = "名字", placeholder = "-")
        Divider()
        TextField(value = author, onValueChange = { author = it }, title = "作者", placeholder = "-")
    }
}
~~~

### 密码与校验错误

- **密码输入**：使用 `PasswordVisualTransformation()` 与 `KeyboardType.Password`，密码值与明文开关应使用 `remember`（而非 `rememberSaveable`）限制在当前组合存活。
- **校验错误**：组件不内置错误态；需要提示时在 `colors` 上 `copy(cursor = errorColor)`，并在卡片外通过 [Footer](footer.md) 展示错误文案（自动按 `32.dp` 对齐输入区起始边）。

## 下划线输入框

需要焦点下划线、可选顶部小标题、前置图标、清除按钮、输入计数或尾部操作按钮（如密码显隐开关）时，使用同包下的 `UnderlinedTextField`（`InputDialog` 内部也复用该组件）。它默认采用原厂 `COUIInputView` / `COUIInputPreference` 的 `15sp` 正文排版、中性提示色与 `16.dp` 水平内边距（可直接放入 `Group` 与其他分组项对齐），提供 `String` + `onValueChange` 与 `TextFieldState` 两套重载，并支持 `title`、`minLines` / `maxLines`、`leading`、`clearable`、`trailing`、`contentPadding`、`readOnly`、`autoFocus`、`keyboardOptions`、`keyboardActions` / `onKeyboardAction` 与 `visualTransformation` / `inputTransformation` / `outputTransformation`（不提供 `prefix` 下拉选择器）：

~~~kotlin
var draft by rememberSaveable { mutableStateOf("") }
var password by remember { mutableStateOf("") }
var passwordVisible by remember { mutableStateOf(false) }

Group {
    Column(Modifier.padding(top = 2.dp, bottom = 8.dp)) {
        UnderlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = draft,
            onValueChange = { draft = it },
            placeholder = "输入名称",
            counter = "${draft.length}/20",
            counterIsError = draft.length > 20,
            leading = {
                Icon(
                    modifier = Modifier.size(CouiPageDefaults.iconSize),
                    imageVector = CouiIcons.Filled.UserCircle,
                    contentDescription = null,
                )
            },
        )
        UnderlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = password,
            onValueChange = { password = it },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            visualTransformation = if (passwordVisible) VisualTransformation.None
            else PasswordVisualTransformation(),
            placeholder = "输入密码",
            trailing = { passwordVisibilityButton() },
        )
    }
}
~~~

- **内边距、顶部小标题与前置图标**：未传 `title` 时默认 `contentPadding` 为 `CouiTextFieldDefaults.underlinedContentPadding`（水平 `16.dp`、垂直 `15.dp`），传非空 `title` 时自动切为 `CouiTextFieldDefaults.titledContentPadding`（上 `10.dp`、下 `11.dp`），底部下划线绘制在水平内边距之内；外层容器已自带水平边距（如在 `Dialog` 的 `content` 槽位中自由组合）时，可显式传水平 `0.dp` 的 `contentPadding`（无标题用 `PaddingValues(vertical = 15.dp)`，带 `title` 用 `PaddingValues(top = 10.dp, bottom = 11.dp)`）。若在 `Dialog` 中作为正文最底部元素紧邻弹窗按钮，建议外层底部保留 `18.dp` 间距（同 `InputDialog`），避免下划线紧贴操作按钮。传入 `leading` 时图标位于左侧（距输入区 `16.dp`），底部下划线从输入区起边开始，不延伸至前置图标下方。
- **多行、清除按钮、计数与尾部槽位**：右侧依次排布 `counter`、`×` 清除按钮与 `trailing`，共用输入区底部焦点下划线；多行模式（`minLines > 1` 或 `maxLines > 1`）下右侧槽位与前置图标保持垂直居中。清除按钮在 `clearable = true`（默认）且启用、非只读、获焦、内容非空时显示，点击清空输入并保留焦点；设 `clearable = false` 可隐藏清除按钮。`clearContentDescription` 默认使用库内双语文案，`clearable = true` 时显式传入空白串会抛 `IllegalArgumentException`。计数文案与 `counterIsError` 均由宿主持有。
- **配色覆盖**：使用独立配色类 `CouiUnderlinedTextFieldColors`，通过 `CouiTextFieldDefaults.underlinedColors(dark)` 获取主题色板后再 `copy` 调整（未聚焦底线跟随主题 `outlineVariant`，设为 `Color.Transparent` 可仅在聚焦时显示强调线；校验错误可覆写 `cursor`、`indicator` 与 `focusedIndicator`）。

## 约束与避坑

- **卡片外壳归属**：`TextField` 与 `UnderlinedTextField` 均默认透明无圆角，常规表单应放进 `Group`；需要脱离 `Group` 并排卡片时，在 `modifier` 上显式应用 `clip(CouiPageDefaults.shape).background(CouiTheme.colorScheme.card)`。
- **行数合法性**：`TextField` 与 `UnderlinedTextField` 两套重载均须满足 `minLines > 0` 且 `maxLines >= minLines`，否则在入口抛出 `IllegalArgumentException`。两者均为 `1` 时自动单行横向滚动；任一大于 `1` 自动进入多行模式，`placeholder` 受 `maxLines` 限制并末尾省略。
- **空态判定与变换**：`VisualTransformation` 或 `OutputTransformation` 产生非空显示文本时会自动隐藏 `placeholder`；`outputTransformation` 可能在绘制与空态判断时分别调用，应只修改传入缓冲区。
- **排版与槽位着色**：`textStyle` 合并覆盖默认正文排版（无标题 `TextField` 为 `16sp`，带 `title` 的 `TextField` 与 `UnderlinedTextField` 为 `15sp`），文字颜色始终由 `colors` 决定；组件不创建局部主题作用域，也不自动改写 `leading` / `trailing` 内图标的颜色与禁用态（禁用输入行时若含 `TextFieldSelector` 或自定义槽位按钮，需同步处理禁用态）。
- **自动聚焦、禁用与只读**：两者均支持 `autoFocus = true`，会在启用且非只读、所属窗口获焦后自动聚焦并弹起键盘（同一页面至多开启一处）。`enabled = false` 停止输入、收起键盘、清除已有焦点并切为禁用色；`readOnly = true` 仍可聚焦、选择与复制（`UnderlinedTextField` 在只读态下隐藏清除按钮）。
- **键盘避让**：组件不安装滚动、不消费系统栏 Insets；含输入框的边到边 Activity 页面应在滚动容器或 `Scaffold` 外侧使用 `Modifier.background(bg).windowInsetsPadding(rememberCouiImeInsets())`（自动临时切换 `adjustResize` 并在 `Menu` / `Dialog` 夺焦时稳住占位，避免未配 `adjustResize` 时 `ADJUST_PAN` 与 `imePadding()` 叠加导致键盘上方空白带），详见[宿主页面接入](../guide/secondary-pages.md#3-键盘避让ime)。

## 源码与完整示例

- **组件实现**：[TextField.kt](../../coui/src/main/java/io/github/wfc35286/coui/textfield/TextField.kt)、[UnderlinedTextField.kt](../../coui/src/main/java/io/github/wfc35286/coui/textfield/UnderlinedTextField.kt)、[TextFieldSelector.kt](../../coui/src/main/java/io/github/wfc35286/coui/textfield/TextFieldSelector.kt)、[CouiTextFieldDefaults.kt](../../coui/src/main/java/io/github/wfc35286/coui/textfield/CouiTextFieldDefaults.kt)
- **Demo 完整示例**：[DemoTextField.kt](../../demo/src/main/java/io/github/wfc35286/coui/demo/DemoTextField.kt)
