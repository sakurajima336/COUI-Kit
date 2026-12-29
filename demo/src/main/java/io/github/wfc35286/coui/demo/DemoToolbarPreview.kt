// Copyright © 2026 wfc35286-coui

package io.github.wfc35286.coui.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.wfc35286.coui.icon.Icon
import io.github.wfc35286.coui.icons.CouiIcons
import io.github.wfc35286.coui.layout.CouiPageDefaults
import io.github.wfc35286.coui.layout.Divider
import io.github.wfc35286.coui.layout.Group

@Composable
internal fun ToolbarPreviewList(query: String) {
    val titles = stringArrayResource(R.array.toolbar_preview_titles)
    val summaries = stringArrayResource(R.array.toolbar_preview_summaries)
    val values = stringArrayResource(R.array.toolbar_preview_values)
    // 预览内沿用 COUI 的惯性与回弹。六行已覆盖两种视口，屏外行分帧补齐。
    var loaded by remember { mutableIntStateOf(6) }
    if (loaded < titles.size) {
        LaunchedEffect(titles.size) {
            while (loaded < titles.size) {
                withFrameNanos { }
                loaded = minOf(loaded + 2, titles.size)
            }
        }
    }
    val needle = query.trim()
    val matches = titles.indices.filter { index ->
        titles[index].contains(needle, ignoreCase = true) ||
            summaries[index].contains(needle, ignoreCase = true) ||
            values[index].contains(needle, ignoreCase = true)
    }
    Group {
        if (matches.isEmpty()) {
            DemoPreference(title = stringResource(R.string.toolbar_search_empty))
        } else matches.forEachIndexed { position, index -> key(index) {
            val height = if (summaries[index].isEmpty()) 56.dp else 72.dp
            if (needle.isEmpty() && position >= loaded) {
                Spacer(Modifier.height(height))
            } else DemoPreference(Modifier.heightIn(min = height),
                title = titles[index], summary = summaries[index].takeIf { it.isNotEmpty() },
                value = values[index].takeIf { it.isNotEmpty() },
                icon = {
                    val color = Color(PreviewColors[index])
                    Box(Modifier.size(CouiPageDefaults.iconSize)
                        .background(color.copy(alpha = .16f), if (index % 2 == 0) DemoShapes.capsule else DemoShapes.checkbox),
                        contentAlignment = Alignment.Center) {
                        Icon(modifier = Modifier.size(18.dp), imageVector = previewIcon(index),
                            contentDescription = null, tint = Color.Unspecified)
                    }
                })
            if (position < matches.lastIndex) Divider(startIndent =
                CouiPageDefaults.rowPadding + CouiPageDefaults.iconSize + CouiPageDefaults.iconSpacing)
        } }
    }
}

private val PreviewColors = longArrayOf(
    0xFF1A8CFF, 0xFF6366F1, 0xFFFF9B35, 0xFF34B978, 0xFFF0667B,
    0xFFA884E7, 0xFF45B6AE, 0xFF1A8CFF, 0xFF34B978, 0xFFFF9B35,
)

// 在实际行内解析图标，过滤掉的条目不创建资源上下文或解析矢量路径。
@Composable
private fun previewIcon(index: Int): ImageVector = when (index) {
    0 -> CouiIcons.Filled.Transfer
    1, 5 -> CouiIcons.Filled.Volume
    2 -> CouiIcons.Filled.Bell
    3 -> CouiIcons.Filled.Sun
    4 -> CouiIcons.Filled.Health
    6 -> CouiIcons.Filled.MultiPhone
    7 -> CouiIcons.Filled.Grid
    8 -> CouiIcons.Filled.Phone
    9 -> CouiIcons.Filled.Foldable
    else -> error("预览条目缺少图标：$index")
}
