// Copyright © 2026 wfc35286-coui

package io.github.wfc35286.coui.motion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.util.lerp

/** 只保存相对行或详情根节点的局部坐标，不把窗口自身的缩放再算一次。 */
internal class RowZoomTitle {
    var layer: GraphicsLayer? = null
    var root: LayoutCoordinates? = null
    var node: LayoutCoordinates? = null
    var text by mutableStateOf("")
        private set
    var placed by mutableStateOf(false)
    var lastBounds by mutableStateOf<Rect?>(null)
        private set
    var recorded by mutableStateOf(false)
        private set

    fun position(parent: LayoutCoordinates? = root) {
        val child = node?.takeIf { it.isAttached } ?: return
        if (parent == null || !parent.isAttached) return
        val rect = parent.localBoundingBoxOf(child, clipBounds = false)
        if (!rect.isEmpty) lastBounds = rect
    }

    fun bounds(parent: LayoutCoordinates? = root): Rect? {
        position(parent)
        return lastBounds
    }

    fun captured(value: String) {
        text = value
        recorded = true
    }

    fun clear() {
        layer = null
        node = null
        root = null
        placed = false
        recorded = false
        text = ""
        lastBounds = null
    }
}

@Composable
internal fun Modifier.captureRowZoomTitle(slot: RowZoomTitle, text: String): Modifier {
    DisposableEffect(slot) {
        onDispose {
            // 关闭时保留窗口持有的最后一帧及局部落点，不保留详情节点。
            slot.node = null
            slot.placed = false
        }
    }
    return onGloballyPositioned {
        slot.node = it
        slot.placed = it.size.width > 0 && it.size.height > 0
        slot.position()
    }.drawWithContent {
        val layer = slot.layer
        if (layer == null || size.isEmpty()) {
            drawContent()
        } else {
            // 直接录制实际排版，保留字体回退、字号、字重、颜色与省略号。
            layer.record { this@drawWithContent.drawContent() }
            slot.captured(text)
        }
    }
}

internal fun rowZoomEase(progress: Float, start: Float, end: Float): Float {
    val u = ((progress - start) / (end - start)).coerceIn(0f, 1f)
    return u * u * (3f - 2f * u)
}

private fun DrawScope.paintTitle(title: RowZoomTitle, x: Float, centerY: Float,
    width: Float, height: Float, opacity: Float) {
    val layer = title.layer ?: return
    if (!title.recorded || opacity <= 0f || width <= 0f || height <= 0f || layer.size.width == 0 || layer.size.height == 0) return
    layer.alpha = opacity
    withTransform({
        translate(x, centerY - height / 2f)
        scale(width / layer.size.width, height / layer.size.height, Offset.Zero)
    }) { drawLayer(layer) }
}

/** 详情先解除组合，标题轨迹仍由同一对端点和同一弹簧驱动。 */
internal fun DrawScope.drawRowZoomTitles(page: RowZoomPage, window: Rect,
    row: LayoutCoordinates?, handoff: Float) {
    val start = page.rowTitle
    val end = page.pageTitle
    val to = if (end.placed || page.replayTitle) end.bounds() else null
    if (page.fullscreen) {
        if (to != null) paintTitle(end, to.left, to.center.y, to.width, to.height, 1f)
        return
    }
    val from = if (start.placed || page.replayTitle) start.bounds(row) else null
    val scale = if (size.width > 0f) window.width / size.width else 1f
    if (from == null || to == null) {
        // 只标一端或首帧尚未录完时，让这一端跟随原本所属的图层。
        if (from != null) paintTitle(start, window.left + from.left, window.top + from.center.y,
            from.width, from.height, if (!page.detailRequested && !page.closing) 1f else handoff)
        if (to != null) paintTitle(end, window.left + to.left * scale, window.top + to.center.y * scale,
            to.width * scale, to.height * scale, page.detailAlpha())
        return
    }
    val t = page.titleProgress
    val rtl = layoutDirection == LayoutDirection.Rtl
    val origin = if (rtl) window.right else window.left
    val sourceX = if (rtl) from.right - (row?.size?.width?.toFloat() ?: page.origin?.width ?: window.width)
        else from.left
    val targetX = if (rtl) to.right - size.width else to.left
    val x = origin + lerp(sourceX, targetX * scale, t)
    val y = window.top + lerp(from.center.y, to.center.y * scale, t)
    val height = lerp(from.height, to.height * scale, t)
    // 父层为透明时系统可能延后录制，首帧只交给已就绪的文字，避免提前淡空。
    // 长文一端被截断时，两层即使原文相同也不能强行拉成相同宽度。
    val aspect = (from.width / from.height) / (to.width / to.height)
    val same = start.text == end.text && aspect in .8f..1.25f
    val change = when {
        !end.recorded -> 0f
        !start.recorded -> 1f
        same -> rowZoomEase(t, CouiRowZoomDefaults.StyleChangeStart, CouiRowZoomDefaults.StyleChangeEnd)
        else -> rowZoomEase(t, CouiRowZoomDefaults.TitleChangeStart, CouiRowZoomDefaults.TitleChangeEnd)
    }
    val width = lerp(from.width, to.width * scale, t)
    // 两端文案长短不同时保持字形比例，沿起始边对齐，不把短标题横向拉满。
    val available = if (rtl) x - window.left else window.right - x
    val sourceWidth = if (same) width else minOf(available, from.width * height / from.height)
    val targetWidth = if (same) width else minOf(available, to.width * height / to.height)
    val startHeight = if (same) height else sourceWidth * from.height / from.width
    val endHeight = if (same) height else targetWidth * to.height / to.width
    // 同名笔画叠合时，先让新字完全显现再撤掉原字，防止中间帧发灰。
    val oldAlpha = if (same) (2f - 2f * change).coerceAtMost(1f) else 1f - change
    val newAlpha = if (same) (2f * change).coerceAtMost(1f) else change
    paintTitle(start, if (rtl) x - sourceWidth else x, y, sourceWidth, startHeight, oldAlpha)
    paintTitle(end, if (rtl) x - targetWidth else x, y, targetWidth, endHeight, newAlpha)
}
