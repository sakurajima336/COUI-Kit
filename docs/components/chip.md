# Chip 文字标签

`Chip` 用于搜索历史等点按后立即执行的操作。每次点击都触发 `onClick`，组件不保留选中状态。需要单选分类时使用 [ChipTab](chip-tab.md)。

## 基本用法

支持 Android 12（API 31）及以上，无需背景采样。`label` 是尾随内容插槽，使用 `CouiTextKind.Chip` 可获得与 ChipTab 相同的 14 sp 中等字重、单行居中和末尾省略。

~~~kotlin
import androidx.compose.runtime.Composable
import io.github.wfc35286.coui.chip.Chip
import io.github.wfc35286.coui.text.CouiTextKind
import io.github.wfc35286.coui.text.Text

@Composable
fun SearchHistoryItem(query: String, onSearch: (String) -> Unit) {
    Chip(onClick = { onSearch(query) }) {
        Text(text = query, kind = CouiTextKind.Chip)
    }
}
~~~

按住标签拖动时，标签跟手形变并在松手后回弹。拖动达到系统触摸阈值后，标签取消本次点击并接管手势，直到抬手或取消。从标签外的空白处起手仍可滚动页面。

传入 `enabled = false` 可禁用点击、拖动和按压反馈。多个标签可用 Compose 的 `FlowRow` 排列，间距、顺序和历史记录由宿主管理。

## 尺寸、形状与前置图标

默认宽度随内容变化，范围为 **52–300 dp**，最小高度为 **32 dp**。左右内边距各 12 dp，`label` 插槽最大宽度为 **200 dp**。父布局或外部 `Modifier` 可以约束组件尺寸，给组件加宽不会放宽标签插槽的上限。

`shape` 默认为平滑胶囊 `CouiCapsuleShape`。自定义形状时直接传入 Compose `Shape`，背景、按压蒙层、内容裁剪和焦点描边会共用该轮廓。外层 `Modifier.clip` 可能裁掉焦点描边和拖动时的内容。

`icon` 使用 16 dp 的图标位，与标签间隔 4 dp。省略时不占空间。下例使用 8 dp 圆角矩形和可选的 [COUI 图标集](icons.md)，图标与文字共用一次点击。

~~~kotlin
Chip(
    onClick = { onSearch(query) },
    shape = RoundedCornerShape(8.dp),
    icon = { Icon(imageVector = CouiIcons.Filled.Wifi, contentDescription = null) },
) {
    Text(text = query, kind = CouiTextKind.Chip)
}
~~~

## 主题与插槽

与 [Group](group.md) 一样，`Chip` 从当前主题读取颜色。图标和文字默认继承同一内容色，底色使用低透明度的 `onSurface`。可通过 `CouiChipDefaults.colors().copy(container = backgroundColor)` 覆盖底色。

`Chip` 通过 `CouiChipDefaults.textStyle()` 提供默认排版。启用 [Material 3 适配](../guide/appearance.md) 后，M3 的 `Text` 和 `Icon` 也能继承插槽样式。需要自定义排版、行数或溢出方式时，在 `label` 内的文字组件上设置。

## 源码与示例

- [Chip 与 CouiChipDefaults](../../coui/src/main/java/io/github/wfc35286/coui/chip/Chip.kt)
- [Demo 的 ChipSample](../../demo/src/main/java/io/github/wfc35286/coui/demo/DemoChipSamples.kt)
