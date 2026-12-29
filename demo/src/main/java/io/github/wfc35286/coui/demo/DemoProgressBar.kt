package io.github.wfc35286.coui.demo

import android.os.Build
import android.text.format.DateUtils
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.wfc35286.coui.layout.Divider
import io.github.wfc35286.coui.layout.Group
import io.github.wfc35286.coui.progressbar.CouiConicProgressRenderer
import io.github.wfc35286.coui.progressbar.CouiProgressBarDefaults
import io.github.wfc35286.coui.progressbar.ProgressBar
import io.github.wfc35286.coui.theme.CouiTheme
import kotlin.math.roundToInt

@Composable
internal fun ProgressBarSample() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        EffectText(stringResource(R.string.requires_api_33))
        return
    }
    val progress = rememberSaveable { mutableFloatStateOf(.35f) }
    var playing by rememberSaveable { mutableStateOf(true) }
    var seekable by rememberSaveable { mutableStateOf(true) }
    var conicLight by rememberSaveable { mutableStateOf(true) }
    var expandBackgroundOnPress by rememberSaveable { mutableStateOf(false) }
    var thickness by rememberSaveable { mutableFloatStateOf(CouiProgressBarDefaults.thickness.value) }
    var buffered by rememberSaveable { mutableFloatStateOf(.65f) }
    val title = stringResource(R.string.progress_bar_title)
    val durationSeconds = 180L
    LaunchedEffect(playing) {
        if (playing) {
            var previous = withFrameNanos { it }
            while (progress.floatValue < 1f) {
                val frame = withFrameNanos { it }
                progress.floatValue =
                    (progress.floatValue + (frame - previous) / (durationSeconds * 1_000_000_000f)).coerceAtMost(1f)
                previous = frame
            }
            playing = false
        }
    }
    ProgressBarCard(
        progress = { progress.floatValue },
        buffered = buffered,
        playing = playing,
        seekable = seekable,
        conicLight = conicLight,
        expandBackgroundOnPress = expandBackgroundOnPress,
        thickness = thickness.dp,
        title = title,
        durationSeconds = durationSeconds,
        onSeek = { progress.floatValue = it },
    )
    Group {
        DemoSwitchPreference(
            title = stringResource(R.string.glow_progress_playing),
            checked = playing,
            onCheckedChange = {
                if (it && progress.floatValue >= 1f) progress.floatValue = 0f
                playing = it
            },
        )
        Divider()
        DemoSwitchPreference(
            title = stringResource(R.string.glow_progress_seekable),
            checked = seekable,
            onCheckedChange = { seekable = it },
        )
        Divider()
        DemoSwitchPreference(
            title = stringResource(R.string.progress_bar_conic_light),
            checked = conicLight,
            onCheckedChange = { conicLight = it },
        )
        Divider()
        DemoSwitchPreference(
            title = stringResource(R.string.progress_bar_expand_background_on_press),
            checked = expandBackgroundOnPress,
            onCheckedChange = { expandBackgroundOnPress = it },
        )
    }
    Group {
        DemoSliderPreference(
            title = stringResource(R.string.progress_bar_track_height),
            value = thickness,
            onValueChange = { thickness = it },
            valueRange = 2f..20f,
            steps = 17,
            showTickMarks = false,
            valueText = "${thickness.roundToInt()} dp",
        )
        Divider()
        DemoSliderPreference(
            title = stringResource(R.string.progress_bar_buffered),
            value = buffered,
            onValueChange = { buffered = it },
            valueText = "${(buffered * 100).toInt()}%",
        )
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun ProgressBarCard(
    progress: () -> Float,
    buffered: Float,
    playing: Boolean,
    seekable: Boolean,
    conicLight: Boolean,
    expandBackgroundOnPress: Boolean,
    thickness: Dp,
    title: String,
    durationSeconds: Long,
    onSeek: (Float) -> Unit,
) {
    // 首次开启时创建，关闭后沿用同一绘制器完成收起动画。
    val conicRenderer = remember { lazy { CouiConicProgressRenderer() } }
    val renderer = remember(conicLight) {
        runCatching { if (conicLight || conicRenderer.isInitialized()) conicRenderer.value else null }
    }.getOrElse { failure ->
        EffectText(
            stringResource(R.string.renderer_error, failure.message ?: failure.javaClass.simpleName),
            color = MaterialTheme.colorScheme.error,
        )
        return
    }
    val dark = CouiTheme.isDark
    val durationText = remember(durationSeconds) { DateUtils.formatElapsedTime(durationSeconds) }
    Column(
        Modifier.padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(if (dark) Color(0xFF202343) else CouiTheme.colorScheme.card)
            .padding(horizontal = 20.dp, vertical = 7.dp),
    ) {
        ProgressBar(
            modifier = Modifier.fillMaxWidth().height(48.dp).semantics { contentDescription = title },
            progress = progress(),
            playing = playing,
            bufferedProgress = buffered,
            onSeek = if (seekable) onSeek else null,
            showConicLight = conicLight,
            expandBackgroundOnPress = expandBackgroundOnPress,
            renderer = renderer,
            thickness = thickness,
            color = if (dark) Color(0xFF81A2FF) else CouiTheme.colorScheme.controlAccent,
            elapsedText = { fraction -> DateUtils.formatElapsedTime((fraction * durationSeconds).toLong()) },
            durationText = durationText,
        )
    }
}
