// Copyright © 2026 wfc35286-coui

package io.github.wfc35286.coui.demo

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.wfc35286.coui.backdrop.CouiBackdrop
import io.github.wfc35286.coui.backdrop.couiBackdrop
import io.github.wfc35286.coui.backdrop.rememberCouiBackdrop
import io.github.wfc35286.coui.effect.CouiFloatingRenderer
import io.github.wfc35286.coui.effect.LocalCouiContourGlowEnabled
import io.github.wfc35286.coui.floatingactionbutton.CouiFabColor
import io.github.wfc35286.coui.floatingactionbutton.CouiFabDefaults
import io.github.wfc35286.coui.floatingactionbutton.Fab
import io.github.wfc35286.coui.icon.Icon
import io.github.wfc35286.coui.icons.CouiIcons
import io.github.wfc35286.coui.layout.CouiPageDefaults
import io.github.wfc35286.coui.layout.Divider
import io.github.wfc35286.coui.layout.Group
import io.github.wfc35286.coui.motion.RowZoomDeferredContent
import io.github.wfc35286.coui.navigation.CouiNavigationBarAction
import io.github.wfc35286.coui.navigation.CouiNavigationBarDefaults
import io.github.wfc35286.coui.navigation.CouiNavigationItem
import io.github.wfc35286.coui.navigation.NavigationBar
import io.github.wfc35286.coui.text.CouiTextKind
import io.github.wfc35286.coui.text.rememberCouiTextStyle
import io.github.wfc35286.coui.theme.CouiTheme
import kotlinx.coroutines.launch

@Composable
internal fun ChromeDetail(page: String, dark: Boolean) {
    when (page) {
        "appbar" -> ToolbarSample()
        "search" -> SearchSamples(dark)
        "navigation" -> NavigationSample(dark)
    }
}

@Composable
private fun NavigationSample(dark: Boolean) {
    var left by rememberSaveable { mutableStateOf(false) }
    var right by rememberSaveable { mutableStateOf(true) }
    var haptics by rememberSaveable { mutableStateOf(true) }
    var indicator by rememberSaveable { mutableStateOf(false) }
    var showLabels by rememberSaveable { mutableStateOf(true) }
    val titles = listOf(stringResource(R.string.controls), stringResource(R.string.effects),
        stringResource(R.string.demo_settings))
    val pager = rememberPagerState { titles.size }

    Group {
        DemoSwitchPreference(title = stringResource(R.string.nav_left_visible), checked = left,
            onCheckedChange = { left = it })
        Divider()
        DemoSwitchPreference(title = stringResource(R.string.nav_right_visible), checked = right,
            onCheckedChange = { right = it })
        Divider()
        DemoSwitchPreference(title = stringResource(R.string.nav_drag_haptics), checked = haptics,
            onCheckedChange = { haptics = it })
        Divider()
        DemoSwitchPreference(title = stringResource(R.string.nav_selection_indicator), checked = indicator,
            onCheckedChange = { indicator = it })
        Divider()
        DemoSwitchPreference(title = stringResource(R.string.nav_show_labels), checked = showLabels,
            onCheckedChange = { showLabels = it })
    }
    Column(Modifier.fillMaxWidth().padding(top = CouiPageDefaults.categoryTopSpacing)) {
        Text(
            stringResource(R.string.catalog_navigation),
            Modifier.padding(horizontal = 32.dp, vertical = 8.dp).heightIn(min = 16.dp).semantics { heading() },
            style = rememberCouiTextStyle(CouiTextKind.GroupTitle),
            color = CouiTheme.colorScheme.onSurfaceVariant,
        )
        ChromePreview(Modifier.height(224.dp), background = {
            HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
                Box(Modifier.fillMaxSize().padding(bottom = 88.dp), contentAlignment = Alignment.Center) {
                    Text(titles[page], color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleLarge)
                }
            }
        }) { backdrop ->
            if (Build.VERSION.SDK_INT >= 34) {
                val rendering = remember { runCatching { CouiFloatingRenderer() } }
                val renderer = rendering.getOrElse { failure ->
                    Text(stringResource(R.string.renderer_error, failure.message ?: failure.javaClass.simpleName),
                        Modifier.align(Alignment.BottomCenter), color = MaterialTheme.colorScheme.error)
                    return@ChromePreview
                }
                val scope = rememberCoroutineScope()
                NavigationBar(Modifier.align(Alignment.BottomCenter), backdrop, renderer,
                    items = listOf(
                        CouiNavigationItem(title = titles[0], icon = CouiIcons.Filled.Grid),
                        CouiNavigationItem(title = titles[1], icon = DemoIcons.Effects, selectedIcon = DemoIcons.EffectsSelected),
                        CouiNavigationItem(title = titles[2], icon = DemoIcons.Settings, selectedIcon = DemoIcons.SettingsSelected)),
                    selectedIndex = pager.targetPage,
                    hapticFeedbackEnabled = haptics,
                    showSelectionIndicator = indicator,
                    pagerState = pager,
                    showLabels = showLabels,
                    onSelection = { scope.launch { pager.animateScrollToPage(it) } },
                    leftAction = CouiNavigationBarAction(
                        icon = CouiIcons.Filled.SettingDetail,
                        contentDescription = stringResource(R.string.nav_left_description),
                        visible = left,
                        style = CouiNavigationBarDefaults.coloredActionStyle(
                            containerColor = CouiFabDefaults.containerColor(CouiFabColor.Notes, dark),
                            dark = dark,
                        ),
                    ),
                    rightAction = CouiNavigationBarAction(
                        icon = CouiIcons.Filled.Add,
                        contentDescription = stringResource(R.string.nav_right_description),
                        visible = right,
                    ),
                    dark = dark,
                )
            }
        }
        if (Build.VERSION.SDK_INT < 34) Group {
            DemoPreference(title = stringResource(R.string.requires_api_34), enabled = false)
        }
    }
}

@Composable
internal fun FabSample(preset: CouiFabColor, onPresetChange: (CouiFabColor) -> Unit,
    rounded: Boolean, onRoundedChange: (Boolean) -> Unit) {
    Group(title = stringResource(R.string.fab_shape)) {
        Column(Modifier.selectableGroup()) {
            DemoSelectPreference(title = stringResource(R.string.fab_circle), selected = !rounded,
                onSelect = { onRoundedChange(false) })
            Divider()
            DemoSelectPreference(title = stringResource(R.string.fab_rounded_square), selected = rounded,
                onSelect = { onRoundedChange(true) })
        }
    }
    Group(title = stringResource(R.string.presets_title)) {
        Column(Modifier.selectableGroup()) {
            CouiFabColor.entries.forEachIndexed { index, option ->
                val label = stringResource(when (option) {
                    CouiFabColor.Notes -> R.string.preset_notes
                    CouiFabColor.Phone -> R.string.preset_phone
                    CouiFabColor.InfraredRemote -> R.string.preset_remote
                    CouiFabColor.Recorder -> R.string.preset_recorder
                })
                DemoSelectPreference(title = label, selected = preset == option, onSelect = { onPresetChange(option) })
                if (index < CouiFabColor.entries.lastIndex) Divider()
            }
        }
    }
    if (Build.VERSION.SDK_INT < 34) DemoPreference(title = stringResource(R.string.requires_api_34), enabled = false)
    // 固定按钮上方保留滚动余量，窄屏横向布局下末项仍能完整露出。
    if (Build.VERSION.SDK_INT >= 34) Spacer(Modifier.height(80.dp))
}

@Composable
internal fun FabSampleButton(modifier: Modifier = Modifier, dark: Boolean, preset: CouiFabColor, rounded: Boolean) {
    if (Build.VERSION.SDK_INT >= 34) {
        val rendering = remember { runCatching { CouiFloatingRenderer.standalone() } }
        val renderer = rendering.getOrNull()
        if (renderer != null) {
            val color = CouiFabDefaults.containerColor(preset, dark)
            Fab(modifier, renderer = renderer, onClick = {}, dark = dark,
                shape = if (rounded) CouiFabDefaults.roundedSquareShape else CouiFabDefaults.circleShape,
                material = CouiFabDefaults.material(color, dark),
                shadow = CouiFabDefaults.shadow(color, LocalDensity.current.density,
                    LocalCouiContourGlowEnabled.current)) {
                Icon(modifier = Modifier.size(24.dp), imageVector = CouiIcons.Filled.Add,
                    contentDescription = stringResource(R.string.catalog_fab))
            }
        }
        rendering.exceptionOrNull()?.let { error ->
            Text(stringResource(R.string.renderer_error, error.message ?: error.javaClass.simpleName),
                modifier, color = MaterialTheme.colorScheme.error)
        }
    }
}

/** 浮动组件的多彩预览背景, 让玻璃材质有可采样的内容；传入 [backdrop] 时同时录入采样源。 */
@Composable
internal fun BoxScope.ChromePreviewGradient(
    dark: Boolean = CouiTheme.isDark,
    backdrop: CouiBackdrop? = null,
) {
    Box(
        Modifier.matchParentSize()
            .then(if (backdrop != null) Modifier.couiBackdrop(backdrop) else Modifier)
            .background(Brush.linearGradient(
                if (dark) listOf(Color(0xFF152D40), Color(0xFF49313D), Color(0xFF343B2B))
                else listOf(Color(0xFFD7EDF9), Color(0xFFF9DFDC), Color(0xFFEAF1D2)),
            )),
    )
}

/** 预览背景独立录入采样源；浮动组件不被录入自己的 Backdrop。 */
@Composable
internal fun ChromePreview(
    modifier: Modifier = Modifier,
    background: @Composable BoxScope.() -> Unit = {
        Text(stringResource(R.string.settings_preview), Modifier.padding(18.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = rememberCouiTextStyle(CouiTextKind.ItemSummary))
    },
    content: @Composable BoxScope.(CouiBackdrop) -> Unit,
) {
    RowZoomDeferredContent(modifier.fillMaxWidth().clip(CouiPageDefaults.shape)) {
        val backdrop = rememberCouiBackdrop()
        Box(Modifier.matchParentSize().couiBackdrop(backdrop).background(MaterialTheme.colorScheme.background),
            content = background)
        content(backdrop)
    }
}
