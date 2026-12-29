// Copyright © 2026 wfc35286-coui

package io.github.wfc35286.coui.demo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import io.github.wfc35286.coui.layout.CouiPageDefaults
import io.github.wfc35286.coui.layout.rememberCouiImeInsets
import io.github.wfc35286.coui.motion.LocalCouiRowZoomHostState
import io.github.wfc35286.coui.motion.LocalCouiRowZoomPageActive
import io.github.wfc35286.coui.motion.RowZoomHost
import io.github.wfc35286.coui.motion.couiRowZoomSource
import io.github.wfc35286.coui.motion.couiRowZoomTitle

internal val LocalDemoPageActive get() = LocalCouiRowZoomPageActive
private val LocalDemoRowZoomOpen = staticCompositionLocalOf<((String) -> Unit)?> { null }

@Composable
internal fun DemoDestinationRow(
    modifier: Modifier = Modifier,
    route: String,
    first: Boolean,
    last: Boolean,
    title: String,
    onOpen: () -> Unit,
    enabled: Boolean = true,
    icon: (@Composable () -> Unit)? = null,
) {
    val open = LocalDemoRowZoomOpen.current
    DemoPreference(modifier.couiRowZoomSource(route, first, last), title = title, enabled = enabled,
        titleModifier = if (open == null) null else Modifier.couiRowZoomTitle(title, sourceKey = route),
        icon = icon,
        onClick = { if (open != null) open(route) else onOpen() })
}

@Composable
internal fun DemoRowZoomHost(dark: Boolean, preferences: DemoPreferences, home: @Composable () -> Unit) {
    // 切换转场预设时沿用原目录，保留当前页签、查询和滚动位置。
    val currentHome by rememberUpdatedState(home)
    val catalog = remember { movableContentOf { currentHome() } }
    if (preferences.transition != DemoTransition.RowZoom) {
        catalog()
        return
    }
    // 整行展开共用 Activity，保持窗口的 IME 调整模式，避免详情进出都触发窗口重排。
    // 每一页仍在自己的布局内消费键盘占位。
    rememberCouiImeInsets()
    var active by rememberSaveable { mutableStateOf<String?>(null) }
    RowZoomHost(
        activeKey = active,
        onDismissRequest = { active = null },
        backdropBlurEnabled = preferences.zoomBackdropBlur,
        thresholdHapticEnabled = preferences.zoomThresholdHaptic,
        tuning = preferences.zoomTuning,
        backgroundColor = CouiPageDefaults.themeColors(dark).background,
        home = {
            val host = checkNotNull(LocalCouiRowZoomHostState.current)
            val open = remember(host) {
                { route: String ->
                    host.open(route, route)
                    active = route
                }
            }
            CompositionLocalProvider(LocalDemoRowZoomOpen provides open, content = catalog)
        },
    ) { route ->
        DemoSecondaryPage(route, dark, preferences, back = { active = null })
    }
}
