// Copyright © 2026 wfc35286-coui

package io.github.wfc35286.coui.demo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import io.github.wfc35286.coui.layout.Divider
import io.github.wfc35286.coui.layout.Group
import kotlin.math.roundToInt

@Composable
internal fun ZoomControls(preferences: DemoPreferences) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val values = preferences.zoomTuning
    Group {
        DemoSwitchPreference(title = stringResource(R.string.zoom_backdrop_blur),
            summary = stringResource(R.string.zoom_backdrop_blur_summary),
            checked = preferences.zoomBackdropBlur,
            onCheckedChange = { preferences.zoomBackdropBlur(it) })
        DemoSwitchPreference(title = stringResource(R.string.zoom_threshold_haptic),
            summary = stringResource(R.string.zoom_threshold_haptic_summary),
            checked = preferences.zoomThresholdHaptic,
            onCheckedChange = { preferences.zoomThresholdHaptic(it) })
        Divider()
        DemoPreference(title = stringResource(R.string.zoom_tuning),
            value = stringResource(if (expanded) R.string.zoom_collapse else R.string.zoom_expand),
            onClick = { expanded = !expanded }, showChevron = false)
        if (expanded) {
            Divider()
            DemoSliderPreference(title = stringResource(R.string.zoom_damping),
                value = values.damping, valueRange = .5f..1.5f, valueText = "%.2f".format(values.damping),
                steps = 19, showTickMarks = false,
                onValueChange = { preferences.saveZoom(preferences.zoomTuning.copy(damping = it)) })
            DemoSliderPreference(title = stringResource(R.string.zoom_sx),
                value = values.xStiffness, valueRange = 100f..1000f, valueText = values.xStiffness.roundToInt().toString(),
                steps = 35, showTickMarks = false,
                onValueChange = { preferences.saveZoom(preferences.zoomTuning.copy(xStiffness = it)) })
            DemoSliderPreference(title = stringResource(R.string.zoom_sy),
                value = values.yStiffness, valueRange = 100f..1000f, valueText = values.yStiffness.roundToInt().toString(),
                steps = 35, showTickMarks = false,
                onValueChange = { preferences.saveZoom(preferences.zoomTuning.copy(yStiffness = it)) })
            DemoSliderPreference(title = stringResource(R.string.zoom_cx),
                value = values.xCurve, valueRange = .5f..2f, valueText = "%.2f".format(values.xCurve),
                steps = 29, showTickMarks = false, summary = stringResource(R.string.zoom_tip),
                onValueChange = { preferences.saveZoom(preferences.zoomTuning.copy(xCurve = it)) })
            DemoSliderPreference(title = stringResource(R.string.zoom_cy),
                value = values.yCurve, valueRange = .5f..2f, valueText = "%.2f".format(values.yCurve),
                steps = 29, showTickMarks = false,
                onValueChange = { preferences.saveZoom(preferences.zoomTuning.copy(yCurve = it)) })
            Divider()
            DemoPreference(title = stringResource(R.string.zoom_reset), showChevron = false,
                onClick = { preferences.saveZoom(ZoomTuning()) })
        }
    }
}
