# 按钮

`Button` 是 COUI 胶囊操作按钮，位于 `io.github.wfc35286.coui.button`，可直接用于页面、分组卡片或自定义容器（`Dialog` 操作栏内部也复用同一胶囊绘制与手势基础）。按钮自带平滑胶囊形状（等宽高呈正圆）、按压形变、跟手光与轮廓光，支持通过尾随 `RowScope` 内容槽放置文字、纯图标或图标加文字，业务点击回调和禁用条件由宿主持有。

- **系统版本要求**：默认普通填色（`backdrop = null`）支持库最低版本（**API 31+**），API 33+ 叠加白光轮廓与跟手光；传入 `backdrop` 启用按钮自身实时背景模糊材质要求 **Android 14（API 34）** 及以上。
- **核心特性**：提供 `CouiButtonStyle.Secondary`（默认）、`CouiButtonStyle.Primary` 与 `CouiButtonStyle.Transparent` 三档层级，最小尺寸 `44.dp × 44.dp`（等宽高自动呈圆形）；槽位自动提供启用/禁用态内容色与 `CouiButtonDefaults.textStyle()` 按钮排版（与 `CouiTextKind.Button` 同源）；按住拖拽越过触摸阈值时主动接管移动以完成形变，不带动父级可滚动页面。

## 基本用法

省略 `dark`、`colors` 与 `backdrop` 即可跟随当前 `CouiTheme`（含 `coui-material3` 的 `controlAccent` 与字体族）。槽位内的 [COUI `Icon`](icons.md#基本显示) 自动继承按钮内容色，文字可使用 `io.github.wfc35286.coui.text.Text(text = ..., kind = CouiTextKind.Button)`（自带居中与最多 2 行省略）。启用 Material 3 适配时，槽位内的 M3 `Text` / `Icon` 也可继承按钮内容色与文字排版：

~~~kotlin
// 默认次按钮
Button(onClick = onCancel) {
    Text(cancelLabel, maxLines = 2, overflow = TextOverflow.Ellipsis)
}

// 主题色主按钮
Button(
    modifier = Modifier.fillMaxWidth(),
    onClick = onSave,
    enabled = canSave,
    style = CouiButtonStyle.Primary,
) {
    Text(saveLabel, maxLines = 2, overflow = TextOverflow.Ellipsis)
}
~~~

## 高频场景

### 主次操作并排与短文字按钮

在 `Row` 中使用 `Modifier.weight(1f)` 等分宽度并排次操作与主操作；不设固定宽度且文案较短（如单个字符）时，默认 `44.dp × 44.dp` 会自动呈正圆形：

~~~kotlin
Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
) {
    Button(
        modifier = Modifier.weight(1f),
        onClick = onCancel,
        style = CouiButtonStyle.Secondary,
    ) {
        Text(cancelLabel, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
    Button(
        modifier = Modifier.weight(1f),
        onClick = onConfirm,
        enabled = canSubmit,
        style = CouiButtonStyle.Primary,
    ) {
        Text(confirmLabel, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
~~~

对于「重试」「启用」这类两字独立操作按钮（默认最小 `44.dp × 44.dp`、左右内边距各 `12.dp`，视觉偏窄），除非水平空间非常紧张，推荐通过 `Modifier.widthIn(min = 80.dp)` 设置最小宽度；更长的文案仍可在可用空间内自动撑宽，高度沿用组件默认值：

~~~kotlin
Button(
    modifier = Modifier.widthIn(min = 80.dp),
    onClick = onRetry,
    style = CouiButtonStyle.Primary,
) {
    Text(retryLabel, maxLines = 2, overflow = TextOverflow.Ellipsis)
}
~~~

### 纯图标正圆、胶囊与图标加文字

以下示例使用 `io.github.wfc35286.coui.icon.Icon`。纯图标正圆或紧凑胶囊按钮需传入 `contentPadding = PaddingValues(0.dp)`，避免默认水平 `12.dp` 内边距撑宽 `44.dp` 正圆或在更小尺寸下挤压图标，并为图标提供无障碍 `contentDescription`。图标与文字并排时将图标的 `contentDescription` 设为 `null`：

~~~kotlin
// 默认 44.dp × 44.dp 正圆纯图标按钮（传 PaddingValues(0.dp) 保持等宽高正圆）
Button(
    onClick = onToggle,
    style = if (active) CouiButtonStyle.Primary else CouiButtonStyle.Secondary,
    contentPadding = PaddingValues(0.dp),
) {
    Icon(modifier = Modifier.size(20.dp), imageVector = icon, contentDescription = label)
}

// 图标 + 文字组合按钮
Button(
    modifier = Modifier.fillMaxWidth(),
    onClick = onShare,
    style = CouiButtonStyle.Primary,
) {
    Icon(modifier = Modifier.size(18.dp), imageVector = shareIcon, contentDescription = null)
    Spacer(Modifier.width(6.dp))
    Text(shareLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
}
~~~

### 自定义强调色、警告色与透明按钮

优先通过 `CouiButtonDefaults.primaryColors`、`secondaryColors`、`transparentColors` 基于当前主题生成色板后再 `copy` 覆盖，避免手写全部 4 个启用/禁用角色：

~~~kotlin
// 自定义强调色 / 整颗警告色实心按钮（内容固定白色，禁用态自动按 77/255 透明）
Button(
    modifier = Modifier.fillMaxWidth(),
    onClick = onDeleteAll,
    style = CouiButtonStyle.Primary,
    colors = CouiButtonDefaults.primaryColors(errorColor),
) {
    Text(deleteAllLabel, maxLines = 2, overflow = TextOverflow.Ellipsis)
}

// 仅内容变色（警告色或自定义强调色）
Button(
    modifier = Modifier.fillMaxWidth(),
    onClick = onRemove,
    style = CouiButtonStyle.Secondary,
    colors = CouiButtonDefaults.secondaryColors().copy(
        content = errorColor,
        disabledContent = errorColor.copy(alpha = 0.38f),
    ),
) {
    Text(removeLabel, maxLines = 2, overflow = TextOverflow.Ellipsis)
}

// 普通透明按钮与透明警告色按钮
Button(
    modifier = Modifier.fillMaxWidth(),
    onClick = onSkip,
    style = CouiButtonStyle.Transparent,
) {
    Text(skipLabel, maxLines = 2, overflow = TextOverflow.Ellipsis)
}
Button(
    modifier = Modifier.fillMaxWidth(),
    onClick = onClear,
    style = CouiButtonStyle.Transparent,
    colors = CouiButtonDefaults.transparentColors().copy(
        content = errorColor,
        disabledContent = errorColor.copy(alpha = 0.38f),
    ),
) {
    Text(clearLabel, maxLines = 2, overflow = TextOverflow.Ellipsis)
}
~~~

### 按钮自身背景模糊材质（API 34+）

按钮直接浮在彩色底图或内容上方时，为底层兄弟节点挂 `.couiBackdrop(backdrop)`（参见[背景采样](../effects/backdrop.md)）并传入 `backdrop`，按钮自身会按原厂参数实时模糊后景并绘制胶囊轮廓光与内晕：

~~~kotlin
val backdrop = rememberCouiBackdrop()
val activeBackdrop = if (Build.VERSION.SDK_INT >= 34) backdrop else null

Box(Modifier.fillMaxWidth()) {
    Box(Modifier.matchParentSize().couiBackdrop(backdrop)) {
        // 不透明底图或正文内容（不能包含上方按钮）
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = onStart,
            backdrop = activeBackdrop,
            style = CouiButtonStyle.Primary,
        ) {
            Text(startLabel, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = onMore,
            backdrop = activeBackdrop,
            style = CouiButtonStyle.Secondary,
        ) {
            Text(moreLabel, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = onSkip,
            backdrop = activeBackdrop,
            style = CouiButtonStyle.Transparent,
        ) {
            Text(skipLabel, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}
~~~

- `Primary`：`10px` 模糊 + 约 `90%`（禁用 `30%`）的 `colors.surface` / `colors.disabledSurface` 强调色与微亮层，不受 `themeTint` 染色影响（自定义警告色/主题色同样透底生效）。
- `Secondary`：`25px` 模糊 + 原厂半透明白层（浅 `80%` 白 / 深 `20%` 白），受 `themeTint` 染色，内容色由 `colors` 控制。
- `Transparent`：`25px` 模糊 + 原厂双层玻璃混色，受 `themeTint` 染色，内容色由 `colors` 控制。
- 置于已开启模糊材质的 `Dialog` 内时，直接通过 [Dialog](dialog.md) 的 `CouiDialogAction` 声明按钮，避免双重模糊。

## 约束与避坑

- **入口校验**：API 31–33 传入非空 `backdrop` 会抛出 `IllegalStateException`；已弃用的 `Button(text = ..., onClick = ...)` 过渡重载要求 `text` 不能为空白，否则抛出 `IllegalArgumentException`。
- **纯图标正圆内边距与无障碍**：默认 `contentPadding` 为水平 `12.dp`、垂直 `4.dp`；纯图标按钮应传 `contentPadding = PaddingValues(0.dp)`（否则默认 `44.dp` 按钮放 `24.dp` 图标会被撑成 `48.dp × 44.dp` 失去正圆形态，或在更小固定尺寸下挤压图标），且必须给内部图标提供 `contentDescription`。
- **严禁自采样**：传入的 `backdrop` 必须是不含本按钮的不透明 SDR 兄弟节点，禁止把 `.couiBackdrop(backdrop)` 挂在包含按钮自身的父容器上。
- **与 M3 重名**：同文件同时使用 Material 3 的 `Button` 时，使用 `import io.github.wfc35286.coui.button.Button as CouiButton`。
- **外部裁剪与形变**：按钮按压拖拽时有轻微位移与缩放，放入带 `clip` 的容器时保留适当内边距，避免形变边缘被硬切。
- 按住按钮**拖动达到系统触摸阈值**后，按钮取消本次点击并接管手势，直到抬手或取消。中途停顿或松手时，页面保持原位。从按钮外的空白处起手仍可正常滚动。
- **自定义尺寸**：默认 `defaultMinSize(44.dp, 44.dp)`，显式传约束（如 `Modifier.widthIn(min = 80.dp)` 或 `Modifier.size(...)`）时服从外层约束。

## 源码与完整示例

- **组件实现**：[Button.kt](../../coui/src/main/java/io/github/wfc35286/coui/button/Button.kt)、[CouiButtonDefaults.kt](../../coui/src/main/java/io/github/wfc35286/coui/button/CouiButtonDefaults.kt)
- **Demo 完整示例**：[DemoButton.kt](../../demo/src/main/java/io/github/wfc35286/coui/demo/DemoButton.kt)
