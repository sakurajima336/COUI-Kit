// Copyright © 2026 wfc35286-coui

package io.github.wfc35286.coui.demo

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.Brightness6
import androidx.compose.material.icons.outlined.BrandingWatermark
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.FilterBAndW
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Rotate90DegreesCw
import androidx.compose.material.icons.outlined.RotateLeft
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.wfc35286.coui.effect.CouiFloatingRenderer
import io.github.wfc35286.coui.edittoolbar.CouiEditToolbarItem
import io.github.wfc35286.coui.edittoolbar.EditToolbar
import io.github.wfc35286.coui.layout.Group

@Composable
internal fun EditToolbarSample() {
    if (Build.VERSION.SDK_INT >= 34) EditToolbarContent()
    else Text(stringResource(R.string.requires_api_34), color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@RequiresApi(34)
@Composable
private fun EditToolbarContent() {
    var selected by rememberSaveable { mutableStateOf("transform") }
    var visible by rememberSaveable { mutableStateOf(true) }
    var enabled by rememberSaveable { mutableStateOf(true) }
    val actions = listOf(
        CouiEditAction("ai", stringResource(R.string.edit_toolbar_ai), Icons.Outlined.AutoFixHigh),
        CouiEditAction("transform", stringResource(R.string.edit_toolbar_transform), Icons.Outlined.Crop),
        CouiEditAction("adjust", stringResource(R.string.edit_toolbar_adjust), Icons.Outlined.Tune),
        CouiEditAction("filter", stringResource(R.string.edit_toolbar_filter), Icons.Outlined.FilterBAndW),
        CouiEditAction("watermark", stringResource(R.string.edit_toolbar_watermark), Icons.Outlined.BrandingWatermark),
        CouiEditAction("mark", stringResource(R.string.edit_toolbar_mark), Icons.Outlined.Draw),
        CouiEditAction("rotate", stringResource(R.string.edit_toolbar_rotate), Icons.Outlined.Rotate90DegreesCw),
        CouiEditAction("flip", stringResource(R.string.edit_toolbar_flip), Icons.Outlined.Flip),
        CouiEditAction("brightness", stringResource(R.string.edit_toolbar_brightness), Icons.Outlined.Brightness6),
        CouiEditAction("contrast", stringResource(R.string.edit_toolbar_contrast), Icons.Outlined.Contrast),
        CouiEditAction("blur", stringResource(R.string.edit_toolbar_blur), Icons.Outlined.BlurOn),
        CouiEditAction("text", stringResource(R.string.edit_toolbar_text), Icons.Outlined.TextFields),
    )
    Group(title = stringResource(R.string.catalog_edit_toolbar)) {
        EditToolbarPreview(actions, selected, visible, enabled) { selected = it }
    }
    Group {
        DemoSwitchPreference(
            title = stringResource(R.string.edit_toolbar_visible),
            checked = visible,
            onCheckedChange = { visible = it },
        )
        DemoSwitchPreference(
            title = stringResource(R.string.edit_toolbar_enabled),
            checked = enabled,
            onCheckedChange = { enabled = it },
        )
    }
}

private data class CouiEditAction(
    val value: String,
    val label: String,
    val icon: ImageVector,
)

@RequiresApi(34)
@Composable
private fun EditToolbarPreview(
    actions: List<CouiEditAction>,
    selected: String,
    visible: Boolean,
    enabled: Boolean,
    onSelected: (String) -> Unit,
) {
    val rendering = remember { runCatching { CouiFloatingRenderer.standalone() } }
    val renderer = rendering.getOrNull()
    ChromePreview(
        modifier = Modifier.height(208.dp),
        background = {
            Box(Modifier.fillMaxSize().background(Color(0xFF101010)))
        },
    ) { backdrop ->
        if (renderer != null) {
            EditToolbar(
                modifier = Modifier.align(Alignment.Center),
                items = actions.map {
                    CouiEditToolbarItem(it.value, it.label, it.icon)
                },
                selectedValue = selected,
                onSelected = onSelected,
                visible = visible,
                enabled = enabled,
                backdrop = backdrop,
                renderer = renderer,
                dark = true,
            )
        } else {
            val failure = checkNotNull(rendering.exceptionOrNull())
            Text(
                stringResource(R.string.renderer_error, failure.message ?: failure.javaClass.simpleName),
                Modifier.align(Alignment.Center),
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}
