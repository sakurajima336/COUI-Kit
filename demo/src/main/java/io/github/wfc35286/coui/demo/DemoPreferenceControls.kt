package io.github.wfc35286.coui.demo

import io.github.wfc35286.coui.layout.*
import io.github.wfc35286.coui.icons.CouiIcons
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.wfc35286.coui.effect.couiButtonFeedback
import io.github.wfc35286.coui.icon.Icon
import io.github.wfc35286.coui.menu.Menu
import io.github.wfc35286.coui.menu.CouiMenuItem
import io.github.wfc35286.coui.menu.CouiMenuStyle
import io.github.wfc35286.coui.menu.couiMenuAnchor
import io.github.wfc35286.coui.menu.rememberCouiMenuAnchor
import io.github.wfc35286.coui.slider.Slider
import io.github.wfc35286.coui.text.CouiTextKind
import io.github.wfc35286.coui.text.rememberCouiTextStyle
import io.github.wfc35286.coui.theme.CouiTheme
import io.github.wfc35286.coui.shape.CouiCapsuleShape

/** Menu 的设置行装配预设；展开期间锁住行蒙层，菜单选择和退场仍由同一个 Menu 持有。 */
@Composable
internal fun <T> DemoPopupPreference(
    modifier: Modifier = Modifier,
    title: String,
    value: String?,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    items: List<CouiMenuItem<T>>,
    onItemClick: (CouiMenuItem<T>) -> Unit,
    menuStyle: CouiMenuStyle,
    summary: String? = null,
    enabled: Boolean = true,
    icon: (@Composable () -> Unit)? = null,
    menuModifier: Modifier = Modifier,
    headerText: String? = null,
    headerTextAlign: TextAlign = TextAlign.Center,
    showSelectionCheckmark: Boolean = false,
    closeOnItemClick: (CouiMenuItem<T>) -> Boolean = { true },
) {
    val dark = CouiTheme.isDark
    val colors = CouiPageDefaults.themeColors(dark)
    val source = remember { MutableInteractionSource() }
    val anchor = rememberCouiMenuAnchor()
    Box(modifier) {
        DemoPreferenceRow(Modifier.couiMenuAnchor(anchor)
            .couiButtonFeedback(dark, source, enabled, list = true, hoverLocked = expanded)
            .clickable(source, null, enabled, role = Role.Button) { anchor.open { onExpandedChange(true) } },
            title, summary, enabled, icon) {
            if (value != null) {
                BasicText(value, Modifier.padding(start = 16.dp), maxLines = 2,
                    style = rememberCouiTextStyle(CouiTextKind.ItemValue).copy(color = colors.summary, textAlign = TextAlign.End))
            }
            Icon(
                modifier = Modifier.padding(start = 4.dp).size(14.dp, 24.dp),
                imageVector = CouiIcons.Outlined.Popup,
                contentDescription = null,
                tint = Color(if (dark) 0x4DFFFFFF else 0x42000000),
            )
        }
        Menu(modifier = menuModifier, expanded = expanded, onDismissRequest = { onExpandedChange(false) }, items = items,
            onItemClick = { item ->
                onItemClick(item)
                if (closeOnItemClick(item)) onExpandedChange(false)
            }, style = menuStyle, anchor = anchor, headerText = headerText, headerTextAlign = headerTextAlign,
            showSelectionCheckmark = showSelectionCheckmark)
    }
}

/** 设置滑条行：标题/右值独立于滑条，48dp 触摸槽始终以自身中线绘制。 */
@Composable
internal fun DemoSliderPreference(
    modifier: Modifier = Modifier,
    title: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueText: String? = null,
    summary: String? = null,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    showTickMarks: Boolean = steps > 0,
    enabled: Boolean = true,
    onValueChangeFinished: () -> Unit = {},
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val dark = CouiTheme.isDark
    Column(modifier.fillMaxWidth()) {
        DemoPreference(title = title, summary = summary, value = valueText, enabled = enabled)
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            leading?.invoke()
            Slider(Modifier.weight(1f).semantics { contentDescription = title }, value, onValueChange,
                dark = dark, enabled = enabled,
                shape = CouiCapsuleShape,
                valueRange = valueRange, steps = steps, showTickMarks = showTickMarks,
                onValueChangeFinished = onValueChangeFinished)
            trailing?.invoke()
        }
    }
}
