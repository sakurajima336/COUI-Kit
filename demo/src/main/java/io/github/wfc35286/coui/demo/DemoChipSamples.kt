// Copyright © 2026 wfc35286-coui

package io.github.wfc35286.coui.demo

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.wfc35286.coui.backdrop.couiBackdrop
import io.github.wfc35286.coui.backdrop.rememberCouiBackdrop
import io.github.wfc35286.coui.chip.Chip
import io.github.wfc35286.coui.layout.Group
import io.github.wfc35286.coui.layout.Divider
import io.github.wfc35286.coui.chip.ChipTabButton
import io.github.wfc35286.coui.chip.CouiChipTabItem
import io.github.wfc35286.coui.chip.ChipTabRow
import io.github.wfc35286.coui.effect.CouiFloatingRenderer
import io.github.wfc35286.coui.icon.Icon
import io.github.wfc35286.coui.icons.CouiIcons
import io.github.wfc35286.coui.menu.Menu
import io.github.wfc35286.coui.menu.CouiMenuItem
import io.github.wfc35286.coui.menu.couiMenuAnchor
import io.github.wfc35286.coui.menu.rememberCouiMenuAnchor
import io.github.wfc35286.coui.motion.RowZoomDeferredContent
import io.github.wfc35286.coui.shape.CouiCapsuleShape
import io.github.wfc35286.coui.text.CouiTextKind
import io.github.wfc35286.coui.text.Text as CouiText

@Composable
internal fun ChipSample() {
    var enabled by rememberSaveable { mutableStateOf(true) }
    var rounded by rememberSaveable { mutableStateOf(false) }
    var clicks by rememberSaveable { mutableIntStateOf(0) }
    val shape = if (rounded) RoundedCornerShape(8.dp) else CouiCapsuleShape
    Group {
        DemoSwitchPreference(title = stringResource(R.string.chip_enabled), checked = enabled,
            onCheckedChange = { enabled = it })
        Divider()
        DemoSwitchPreference(title = stringResource(R.string.chip_rounded_rectangle), checked = rounded,
            onCheckedChange = { rounded = it })
    }
    Group(title = stringResource(R.string.chip_history), footer = stringResource(R.string.sample_press_count, clicks)) {
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Chip(
                onClick = { clicks++ },
                enabled = enabled,
                shape = shape,
                icon = { Icon(imageVector = CouiIcons.Filled.Wifi, contentDescription = null) },
            ) {
                CouiText(text = stringResource(R.string.menu_row_option_one), kind = CouiTextKind.Chip)
            }
            listOf(R.string.settings_privacy, R.string.settings_font,
                R.string.settings_sound, R.string.chip_long_label).forEach { id ->
                key(id) {
                    Chip(onClick = { clicks++ }, enabled = enabled, shape = shape) {
                        CouiText(text = stringResource(id), kind = CouiTextKind.Chip)
                    }
                }
            }
        }
    }
}

@Composable
internal fun ChipTabSample(dark: Boolean) {
    if (Build.VERSION.SDK_INT >= 34) ChipTabMaterialSample(dark)
    else Text(stringResource(R.string.requires_api_34), color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@RequiresApi(34)
@Composable
private fun ChipTabMaterialSample(dark: Boolean) {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    var enabled by rememberSaveable { mutableStateOf(true) }
    var compact by rememberSaveable { mutableStateOf(false) }
    var showIconButton by rememberSaveable { mutableStateOf(false) }
    var solidBackground by rememberSaveable { mutableStateOf(true) }
    var categoriesOpen by rememberSaveable { mutableStateOf(false) }
    val labels = listOf(
        R.string.chip_category_recent, R.string.chip_category_favorites,
        R.string.chip_category_media, R.string.chip_category_notes,
        R.string.chip_category_archive, R.string.chip_category_shared,
        R.string.chip_category_all,
    ).map { stringResource(it) }
    val compactKeys = listOf(labels.lastIndex, 0, 1)
    val categoryKeys = if (compact) compactKeys else labels.indices.toList()
    val backgroundColor = if (solidBackground) {
        if (dark) Color.Black else Color.White
    } else if (dark) MaterialTheme.colorScheme.surfaceBright else MaterialTheme.colorScheme.background
    Group {
        DemoSwitchPreference(title = stringResource(R.string.chip_enable), checked = enabled, onCheckedChange = { enabled = it })
        Divider()
        DemoSwitchPreference(title = stringResource(R.string.chip_compact_categories), checked = compact, onCheckedChange = {
            compact = it
            if (it && selected !in compactKeys) selected = compactKeys.first()
        })
        Divider()
        DemoSwitchPreference(title = stringResource(R.string.chip_show_icon_button), checked = showIconButton, onCheckedChange = { showIconButton = it })
        Divider()
        DemoSwitchPreference(title = stringResource(R.string.chip_solid_background), checked = solidBackground, onCheckedChange = { solidBackground = it })
    }
    // 先录制设置项和预览底色，下一帧再组合整条分类栏，保留完整投影空间。
    Group {
        RowZoomDeferredContent(Modifier.fillMaxWidth().height(120.dp).background(backgroundColor)) {
            val buttonRendering = remember { runCatching { CouiFloatingRenderer.standalone() } }
            val backdrop = rememberCouiBackdrop()
            val anchor = rememberCouiMenuAnchor()
            val buttonRenderer = buttonRendering.getOrElse { failure ->
                Text(stringResource(R.string.renderer_error, failure.message ?: failure.javaClass.simpleName),
                    color = MaterialTheme.colorScheme.error)
                return@RowZoomDeferredContent
            }
            Box(Modifier.matchParentSize().couiBackdrop(backdrop).background(backgroundColor))
            ChipTabRow(
                modifier = Modifier.fillMaxWidth().align(Alignment.Center),
                items = categoryKeys.map { key -> CouiChipTabItem(key, labels[key]) },
                selectedKey = selected, onSelectedKeyChange = { selected = it as Int }, backdrop = backdrop, dark = dark,
                enabled = enabled, itemSpacing = 8.dp,
                leadingActionVisible = showIconButton,
                leadingAction = {
                    Box {
                        ChipTabButton(modifier = Modifier.couiMenuAnchor(anchor),
                            onClick = { anchor.open { categoriesOpen = true } },
                            contentDescription = stringResource(R.string.chip_categories), backdrop = backdrop,
                            dark = dark, enabled = enabled && showIconButton, renderer = buttonRenderer) {
                            Icon(imageVector = DemoIcons.Tune, contentDescription = null)
                        }
                        Menu(expanded = categoriesOpen, onDismissRequest = { categoriesOpen = false },
                            anchor = anchor, style = demoMenuStyle(dark), headerText = stringResource(R.string.chip_categories),
                            items = categoryKeys.map { key -> CouiMenuItem(key, labels[key], selected = selected == key) },
                            onItemClick = { item -> selected = item.value; categoriesOpen = false })
                    }
                },
            )
        }
    }
}
