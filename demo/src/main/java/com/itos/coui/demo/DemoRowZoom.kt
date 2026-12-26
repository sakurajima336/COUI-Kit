package com.itos.coui.demo

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.itos.coui.layout.CouiPageDefaults
import androidx.compose.runtime.LaunchedEffect
import com.itos.coui.motion.LocalCouiRowZoomPageActive
import com.itos.coui.motion.RowZoomHost
import com.itos.coui.motion.couiRowZoomSource
import androidx.activity.compose.BackHandler

internal val LocalDemoPageActive get() = LocalCouiRowZoomPageActive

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
    DemoPreference(modifier.couiRowZoomSource(route, first, last), title = title, enabled = enabled,
        icon = icon, onClick = onOpen)
}

@Composable
internal fun DemoRowZoomHost(dark: Boolean, preferences: DemoPreferences, home: @Composable () -> Unit) {
    var active by rememberSaveable { mutableStateOf<String?>(null) }
    val colors = CouiPageDefaults.themeColors(dark)
    Box(Modifier.fillMaxSize()) {
        val enabled = preferences.transition == DemoTransition.RowZoom
        BackHandler(enabled = active != null && !enabled) { active = null }
        if (enabled) {
            RowZoomHost(
                activeKey = active,
                onDismissRequest = { active = null },
                backdropBlurEnabled = preferences.zoomBackdropBlur,
                thresholdHapticEnabled = preferences.zoomThresholdHaptic,
                tuning = preferences.zoomTuning,
                backgroundColor = colors.background,
                home = home,
            ) { route ->
                DemoSecondaryPage(route, dark, preferences, back = { active = null })
            }
            LaunchedEffect(enabled) { if (!enabled) active = null }
        } else {
            CompositionLocalProvider(LocalDemoPageActive provides true) { home() }
        }
    }
}
