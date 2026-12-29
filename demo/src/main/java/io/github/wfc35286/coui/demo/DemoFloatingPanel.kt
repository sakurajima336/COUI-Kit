package io.github.wfc35286.coui.demo

import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.wfc35286.coui.backdrop.couiBackdrop
import io.github.wfc35286.coui.backdrop.drawCouiBackdrop
import io.github.wfc35286.coui.backdrop.rememberCouiBackdrop
import io.github.wfc35286.coui.effect.CouiFloatingRenderer
import io.github.wfc35286.coui.effect.CouiGlassPanelDefaults
import io.github.wfc35286.coui.effect.couiGlassPanel
import io.github.wfc35286.coui.layout.Group
import io.github.wfc35286.coui.segmentbutton.SegmentedControl
import io.github.wfc35286.coui.theme.CouiTheme

/** 三档共用同一图案和轮廓，深色示例保留底图原色。 */
@RequiresApi(34)
@Composable
internal fun FloatingPanelSample(dark: Boolean) {
    var mode by rememberSaveable { mutableIntStateOf(0) }
    var solidAlpha by rememberSaveable { mutableFloatStateOf(1f) }
    var blurDp by rememberSaveable { mutableFloatStateOf(16f) }
    val labels = listOf(
        stringResource(R.string.glass_mode_solid),
        stringResource(R.string.glass_mode_blur),
        stringResource(R.string.glass_mode_glass),
    )
    val surface = CouiTheme.colorSchemeFor(dark).surface
    val panelShape = CouiGlassPanelDefaults.shape
    val backdrop = rememberCouiBackdrop()
    Group {
        Box(Modifier.fillMaxWidth().height(240.dp).clip(DemoShapes.item)) {
            // 独立采样源只包含图案, 其上的面板不能录入该源。
            Canvas(Modifier.fillMaxSize().couiBackdrop(backdrop)) {
                val palette = listOf(Color(0xFF7FB2E5), Color(0xFF9ED3A8), Color(0xFFF2C879), Color(0xFFE8A0B4))
                drawRect(palette[0])
                repeat(4) { index ->
                    drawRect(
                        palette[(index + 1) % palette.size],
                        Offset(index * size.width / 5f, 0f),
                        Size(size.width / 9f, size.height),
                    )
                }
                drawCircle(
                    palette[3],
                    radius = size.height * 0.3f,
                    center = Offset(size.width * 0.78f, size.height * 0.3f),
                )
                drawCircle(
                    palette[1],
                    radius = size.height * 0.2f,
                    center = Offset(size.width * 0.18f, size.height * 0.72f),
                )
            }
            val panelModifier = Modifier.align(Alignment.Center).padding(24.dp).fillMaxWidth().height(116.dp)
            when (mode) {
                2 -> {
                    val rendering = remember { runCatching { CouiFloatingRenderer.standalone() } }
                    val renderer = rendering.getOrNull()
                    val failure = rendering.exceptionOrNull()
                    Box(
                        if (renderer != null) {
                            panelModifier.couiGlassPanel(
                                backdrop = backdrop,
                                renderer = renderer,
                                dark = dark,
                                material = if (dark) CouiGlassPanelDefaults.material(dark, themeTint = Color.Transparent) else null,
                            )
                        } else {
                            panelModifier.background(surface, panelShape)
                        },
                        contentAlignment = Alignment.Center,
                    ) {
                        FloatingPanelContent(
                            if (failure != null) {
                                stringResource(R.string.renderer_error, failure.message ?: failure.javaClass.simpleName)
                            } else {
                                stringResource(R.string.floating_panel_preview)
                            },
                            error = failure != null,
                        )
                    }
                }
                1 -> Box(
                    panelModifier
                        .drawCouiBackdrop(
                            backdrop,
                            shape = { panelShape },
                            effects = { blur(blurDp.dp.toPx()) },
                            onDrawSurface = {
                                drawRect(surface.copy(alpha = 0.55f))
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    FloatingPanelContent(stringResource(R.string.floating_panel_preview), error = false)
                }
                else -> Box(
                    panelModifier
                        .clip(panelShape)
                        .background(surface.copy(alpha = solidAlpha)),
                    contentAlignment = Alignment.Center,
                ) {
                    FloatingPanelContent(stringResource(R.string.floating_panel_preview), error = false)
                }
            }
        }
    }
    Group {
        SegmentedControl(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            labels = labels,
            selectedIndex = mode,
            onSelected = { mode = it },
            dark = dark,
        )
    }
    when (mode) {
        0 -> Group {
            DemoSliderPreference(
                title = stringResource(R.string.glass_solid_opacity),
                value = solidAlpha,
                onValueChange = { solidAlpha = it },
                valueText = "${(solidAlpha * 100).toInt()}%",
            )
        }
        1 -> Group {
            DemoSliderPreference(
                title = stringResource(R.string.glass_blur_coefficient),
                value = blurDp,
                onValueChange = { blurDp = it },
                valueRange = 0f..32f,
                valueText = "${blurDp.toInt()} dp",
            )
        }
    }
}

@Composable
private fun FloatingPanelContent(text: String, error: Boolean) {
    Text(
        text,
        Modifier.padding(horizontal = 16.dp),
        color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        style = MaterialTheme.typography.bodyMedium,
    )
}
