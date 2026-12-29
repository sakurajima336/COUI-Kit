// Copyright © 2026 wfc35286-coui

package io.github.wfc35286.coui.motion

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import android.view.RoundedCorner
import android.view.WindowInsets
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import io.github.wfc35286.coui.effect.LocalCouiMaterialViewport
import io.github.wfc35286.coui.theme.CouiTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.pow

private val LocalZoom = compositionLocalOf<RowZoom?> { null }
private val LocalZoomDetail = compositionLocalOf<RowZoomPage?> { null }

/** 当前内容是否为最近一层 RowZoomHost 的前台页；后台页应关闭自身的系统返回处理器。 */
val LocalCouiRowZoomPageActive = compositionLocalOf { true }

/** 来源目录切换 Tab 等导致退场落点失效时，调用此函数立即释放已退出的动画页。 */
val LocalCouiRowZoomDiscardExitedPages = compositionLocalOf<() -> Unit> { {} }

/**
 * 由 [RowZoomHost] 向 home 内提供的同步展开入口。
 *
 * 来源行的 onClick 必须先调用 [open]，再修改宿主持有的 `activeKey`。这样 Host 在点击事件中
 * 就建立窗口并开始弹簧，第一段先绘制来源行，再装配详情，避免等到
 * `SideEffect` 才创建页面而出现“突然展开”。调用方必须随后同步更新 `activeKey`；不要把
 * [open] 当作独立的导航栈，它不会替宿主执行页面切换。
 */
@Stable
class CouiRowZoomHostState internal constructor() {
    internal var openImpl: ((activeKey: Any, sourceKey: Any) -> Unit)? = null

    /**
     * 在点击回调内同步开始展开；调用后立即把 Host 的 `activeKey` 修改为同一个 [activeKey]。
     * [sourceKey] 是 `couiRowZoomSource` 注册的行 key；两者不能混用，否则 Host 会按无来源
     * 全屏页处理，或在下一次 `SideEffect` 重建页面。
     */
    fun open(activeKey: Any, sourceKey: Any) {
        openImpl?.invoke(activeKey, sourceKey)
    }
}

/** 当前最近一层 [RowZoomHost] 的同步展开入口；不在 Host 内时为 null。 */
val LocalCouiRowZoomHostState = staticCompositionLocalOf<CouiRowZoomHostState?> { null }

/** 来源坐标与录制层只属于当前 Host；首尾由来源列表的可见顺序提供。 */
private class RowAnchor(val first: Boolean, val last: Boolean) {
    var coordinates: LayoutCoordinates? = null
    var layer: GraphicsLayer? = null
}

// 只调整打开窗口的局部时钟。首次装配耗时不能折算成已经展示过的动画。
// 两轴共享同一帧时间，同一帧的第二次读取不重复推进，正常刷新率下沿用原始间隔。
private class OpeningFrameClock(private val parent: MonotonicFrameClock) : MonotonicFrameClock {
    private var previous = Long.MIN_VALUE
    private var elapsed = 0L

    override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R =
        parent.withFrameNanos { now ->
            if (previous == Long.MIN_VALUE) elapsed = now
            else elapsed += (now - previous).coerceIn(0L, CouiRowZoomDefaults.MaxOpeningFrameNanos)
            previous = now
            onFrame(elapsed)
        }
}

internal class RowZoomPage(val key: Any, var sourceKey: Any, source: Rect?, restored: Boolean = false) {
    val rowTitle = RowZoomTitle()
    val pageTitle = RowZoomTitle()
    var origin by mutableStateOf(source)
    private val x = Animatable(if (restored) 1f else 0f)
    private val y = Animatable(if (restored) 1f else 0f)
    private val preview = Animatable(0f)
    private var side by mutableFloatStateOf(1f)
    private var motion: Job? = null
    var tuning by mutableStateOf(CouiRowZoomDefaults.tuning)
    // 等两轴实际结束。低阻尼弹簧可能提前越过 1，侧滑预览也会临时离开全屏。
    private var expanded by mutableStateOf(restored)
    val fullscreen get() = expanded && preview.value == 0f

    // 圆角按方向使用不同速度：打开时尽快到目标圆角，退回时保持到贴近来源行才收。
    var opening by mutableStateOf(!restored)
    val progress get() = y.value.coerceIn(0f, 1f)
    val titleProgress get() = rowZoomTopProgress(progress.pow(tuning.yCurve))
    val depth get() = progress * (1f - .07f * preview.value)
    val previewBackdrop get() = (preview.value * 4f).coerceIn(0f, 1f) * progress
    val interactive get() = preview.value == 0f && progress > .2f && (!hasTitles || detailAlpha() > .5f)
    var generation = 0
        private set
    /**
     * 该页正在收回；同 key 再次打开时由 Host 接续此实例。
     * 必须是可观察状态：Hook 通过 hostState.open 同步续播时，宿主 activeKey 要到下一轮
     * 重组才更新，若 closing 不可观察，ZoomWindow 不会立即重组恢复详情与录制，打断失效。
     */
    var closing by mutableStateOf(false)
    // 先让来源行实际动起来，再让复杂页面参与首轮测量和绘制。恢复与反向不重新等待。
    var detailRequested by mutableStateOf(restored || source == null)
        private set
    // 就绪标记与退场画面同寿命。同一窗口反向时仍然就绪，完全移除后重开则是新窗口。
    var detailFrameReady by mutableStateOf(restored || source == null)
        private set
    private var reattaching by mutableStateOf(false)
    val replayTitle get() = closing || reattaching

    fun onWindowDrawn() {
        if (!detailRequested && !closing && progress > 0f) detailRequested = true
    }

    fun onDetailRecorded() {
        detailFrameReady = true
        if (reattaching) reattaching = false
    }

    fun discard() {
        generation++
        motion?.cancel()
        motion = null
    }

    fun move(scope: CoroutineScope, open: Boolean, finished: () -> Unit = {}) {
        // 同一条目改变方向时，旧任务不能在新一轮打开后移除页面。
        val ticket = ++generation
        if (open && closing) reattaching = detailRequested
        closing = !open
        if (!open) expanded = false
        // 保留当前速度交接给反向弹簧，与 Demo 一致；瞬间清零会让打断失去惯性。
        val vx = x.velocity
        val vy = y.velocity
        motion?.cancel()
        opening = open
        val target = if (open) 1f else 0f
        val settings = tuning
        motion = scope.launch {
            val clock = coroutineContext[MonotonicFrameClock]
            val localClock = if (open && clock != null) OpeningFrameClock(clock) else kotlin.coroutines.EmptyCoroutineContext
            withContext(localClock) {
                launch { x.animateTo(target, spring(settings.damping, settings.xStiffness, .001f), vx) }
                launch { y.animateTo(target, spring(settings.damping, settings.yStiffness, .001f), vy) }
                if (preview.value != 0f) launch {
                    preview.animateTo(0f, spring(1f, 420f, .001f))
                }
            }
            if (ticket == generation) {
                expanded = open
                // 系统关闭动画时可能直接到达终点，不再等待下一次窗口绘制。
                if (open) detailRequested = true
                finished()
            }
        }
    }

    /** 模糊进度：收敛得比窗口快，动画结束时目录已经清晰。 */
    val blurProgress get() = (progress / CouiRowZoomDefaults.BackdropBlurSettle).coerceIn(0f, 1f)

    suspend fun drag(event: BackEventCompat) {
        side = if (event.swipeEdge == BackEventCompat.EDGE_RIGHT) -1f else 1f
        val remaining = 1f - event.progress.coerceIn(0f, 1f)
        preview.snapTo(1f - remaining * remaining * remaining)
    }

    // 侧滑阶段只做整页等比缩放和侧移。提交后，手势变换随窗口一起收回。
    // source 让退场页跟住来源行的当前布局；缺省时使用打开或关闭瞬间的落点。
    fun bounds(size: Size, source: Rect? = origin): Rect {
        val p = progress
        val rect = source?.let { rowZoomWindowBounds(it, size, x.value.coerceIn(0f, 1f), p, tuning) }
            ?: Rect(0f, 0f, size.width, size.height)
        val drag = preview.value * p
        if (drag == 0f) return rect
        val dx = rect.width * .05f * drag
        val dy = rect.height * .05f * drag
        val shift = side * rect.width * .031f * drag
        val down = rect.height * .005f * drag
        return Rect(rect.left + dx + shift, rect.top + dy + down,
            rect.right - dx + shift, rect.bottom - dy + down)
    }

    // 过渡末段与屏幕圆角衔接。动画完成后由系统窗口接管，详情本身不保留圆角裁剪。
    fun radius(density: Density, size: Size, screen: Float, source: Rect? = origin): Float =
        radiusForBounds(density, bounds(size, source), screen)

    fun radiusForBounds(density: Density, rect: Rect, screen: Float): Float {
        val p = progress
        val limit = minOf(rect.minDimension / 2f, screen)
        val shape = with(density) {
            rowZoomTrack(p, 24.dp.toPx(), 26.dp.toPx(), 34.dp.toPx(), 37.dp.toPx())
        }
        val current = maxOf(shape, limit * p * p)
        val t = p * p * p
        return minOf(rect.minDimension / 2f, current * (1f - t) + limit * t)
    }

    // 内容在整段行程里保持清晰，只在贴近来源行的首尾极短一段淡入淡出。
    // 单调映射，反向不会跳变；中段不含透明度变化，打开和收回都能看清动画本身。
    fun contentAlpha(): Float {
        val start = if (closing) CouiRowZoomDefaults.BackContentFadeStart
            else CouiRowZoomDefaults.ContentFadeStart
        val end = if (closing) CouiRowZoomDefaults.BackContentFadeEnd
            else CouiRowZoomDefaults.ContentFadeEnd
        val t = ((progress - start) / (end - start)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    /** 组内行的上下角：打开时随展开长大，退回时保持到最后一小段才收成直角。 */
    fun innerRadius(radius: Float, screen: Float): Float {
        val p = progress
        val full = maxOf(radius, screen)
        return if (opening) p * full else full * (p / .2f).coerceIn(0f, 1f)
    }

    /**
     * 来源行画面接管窗口的比例：打开时先露出行，退回时卡片底色和内容一起交给该行。
     * 退回阶段窗口里留下的必须先是行自己的画面，而不是一块只有底色的卡片。
     */
    fun rowHandoff(layer: GraphicsLayer?): Float {
        if (layer == null || layer.size.width <= 0f) return 0f
        // 收回时让来源行与详情使用互补透明度，避免两层同时变淡而露出模糊的目录底色。
        // 打开时保留原有来源行先接管的首帧节奏。
        if (closing) return (1f - detailAlpha()).coerceIn(0f, 1f)
        if (!hasTitles) {
            return if (opening) (1f - progress / .245f).coerceIn(0f, 1f) else (1f - progress / .16f).coerceIn(0f, 1f)
        }
        return 1f - rowZoomEase(titleProgress, 0f, CouiRowZoomDefaults.RowFadeEnd)
    }

    // 退场和同一行重开之间仍使用上一帧的标题，避免突然切回无标题的透明度曲线。
    private val hasTitles get() = (rowTitle.placed || replayTitle && rowTitle.recorded) &&
        (pageTitle.placed || replayTitle && pageTitle.recorded)

    // 正文与共享标题采用同一个纵向偏移，保留顶栏返回按钮和标题之间的相对位置。
    fun detailOffsetY(scale: Float): Float {
        if (!hasTitles) return 0f
        val from = rowTitle.lastBounds ?: return 0f
        val to = pageTitle.lastBounds ?: return 0f
        return (from.center.y - to.center.y * scale) * (1f - titleProgress)
    }

    fun detailAlpha(): Float = if (hasTitles) {
        val start = if (closing) CouiRowZoomDefaults.BackDetailFadeStart
            else CouiRowZoomDefaults.DetailFadeStart
        val end = if (closing) CouiRowZoomDefaults.BackDetailFadeEnd
            else CouiRowZoomDefaults.DetailFadeEnd
        rowZoomEase(titleProgress, start, end)
    } else contentAlpha()

    /** 打开时让底色随窗口出现，收回时保持实色直到来源行完成接管。 */
    fun bodyAlpha(): Float = if (closing) {
        1f
    } else if (hasTitles) {
        rowZoomEase(titleProgress, 0f, CouiRowZoomDefaults.ContentFadeEnd)
    } else contentAlpha()
}

private class RowZoom(initialKey: Any?, initialSourceKey: Any?) {
    var root: LayoutCoordinates? = null
    var activeKey by mutableStateOf(initialKey)
        private set
    val rows = mutableMapOf<Any, RowAnchor>()
    val pages = mutableStateListOf<RowZoomPage>().apply {
        if (initialKey != null && initialSourceKey != null) {
            add(RowZoomPage(initialKey, initialSourceKey, null, restored = true))
        }
    }
    val depth get() = pages.maxOfOrNull { it.depth } ?: 0f
    // 模糊达到上限后不再跟着窗口的每个弹簧帧更新。
    val blur by derivedStateOf { pages.maxOfOrNull { it.blurProgress } ?: 0f }
    val covered by derivedStateOf {
        pages.lastOrNull()?.let { it.fullscreen && it.detailFrameReady } == true
    }

    fun update(key: Any?, sourceKey: Any?, scope: CoroutineScope, tuning: CouiRowZoomTuning,
        clearFocus: () -> Unit) {
        if (key == activeKey) return
        activeKey?.let { previous ->
            pages.firstOrNull { it.key == previous && !it.closing }?.let { old ->
                bounds(old.sourceKey)?.let { old.origin = it }
                old.move(scope, false) { pages.remove(old) }
            }
        }
        activeKey = key
        clearFocus()
        if (key == null || sourceKey == null) return
        val rect = bounds(sourceKey)
        val page = pages.firstOrNull { it.key == key }
            ?: RowZoomPage(key, sourceKey, rect, restored = rect == null)
        page.sourceKey = sourceKey
        if (rect != null) page.origin = rect
        pages.removeAll { it.key == key && it !== page }
        pages.remove(page)
        pages.add(page)
        page.tuning = tuning
        page.move(scope, true)
    }

    fun discardExitedPages() {
        pages.toList().filter { it.key != activeKey }.forEach { page ->
            page.discard()
            pages.remove(page)
        }
    }

    fun dispose() {
        pages.forEach { it.discard() }
        rows.clear()
        root = null
    }

    fun bounds(key: Any): Rect? {
        val parent = root?.takeIf { it.isAttached } ?: return null
        val row = rows[key]?.coordinates?.takeIf { it.isAttached } ?: return null
        return parent.localBoundingBoxOf(row, clipBounds = false).takeUnless { it.isEmpty }
    }
}

/**
 * 标记 [RowZoomHost] 的来源行，不安装点击、导航或额外布局。
 *
 * [key] 必须在最近的 Host 内稳定且唯一；通常与 Host 的 activeKey 相同，
 * 否则由 Host.sourceKey 映射。`activeKey` 与来源 key 不一致时必须提供映射，
 * 否则找不到来源会直接以全屏页打开，关闭时也没有可交接的来源画面。
 * 放在行的背景、内容和按压绘制之前才能录制完整来源画面；来源层的父卡片背景、
 * 圆角和按压层不会自动被录制。不要把本 Modifier 只挂在文字/内容子节点上。
 * [first] / [last] 表示筛选后同组的首尾；单独一行保留默认值。
 * 不在 Host.home 内时原样返回。录制层随当前节点释放，禁止跨节点复用返回的 Modifier。
 */
@Composable
fun Modifier.couiRowZoomSource(key: Any, first: Boolean = true, last: Boolean = true): Modifier {
    val zoom = LocalZoom.current ?: return this
    val anchor = remember(key, first, last) { RowAnchor(first, last) }
    DisposableEffect(zoom, key, anchor) {
        check(zoom.rows[key] == null || zoom.rows[key] === anchor) {
            "RowZoomHost 内的来源 key 必须唯一：$key"
        }
        zoom.rows[key] = anchor
        onDispose { zoom.rows.remove(key, anchor) }
    }
    // 窗口增减时只让对应行切换录制，避免首次展开同时重组整份目录。
    val moving by remember(zoom, key) { derivedStateOf { zoom.pages.any { it.sourceKey == key } } }
    val source = onGloballyPositioned { anchor.coordinates = it }
    return if (moving) {
        val layer = rememberGraphicsLayer()
        DisposableEffect(anchor, layer) {
            anchor.layer = layer
            onDispose { anchor.layer = null }
        }
        source.drawWithContent { layer.record { this@drawWithContent.drawContent() } }
    } else source
}

/**
 * 将目录行和详情页的单行标题交给同一个 [RowZoomHost] 绘制。
 * 目录标题的 [sourceKey] 与 [couiRowZoomSource] 相同，详情标题省略此参数。
 * [text] 传当前显示的文字，用于区分同名和异名。两端各标记一个实际文字节点，
 * 内边距、背景和图标应放在标记之外。未参与转场时保留原有布局、点击和语义。
 */
@Composable
fun Modifier.couiRowZoomTitle(text: String, sourceKey: Any? = null): Modifier {
    if (text.isBlank()) return this
    val slot = if (sourceKey != null) {
        val zoom = LocalZoom.current ?: return this
        remember(zoom, sourceKey) {
            derivedStateOf { zoom.pages.lastOrNull { it.sourceKey == sourceKey }?.rowTitle }
        }.value
    } else LocalZoomDetail.current?.pageTitle
    return if (slot == null) this else captureRowZoomTitle(slot, text)
}

/**
 * 在 [RowZoomHost] 的详情页首帧录制后再组合次要内容，例如首组控件下方的复杂预览。
 * [modifier] 应预留实际尺寸，避免内容出现时引起布局跳动。标题、首屏操作和导航不放在这里。
 * 同一窗口中途重开、全屏恢复、无来源或不在详情页时直接显示 [content]。
 */
@Composable
fun RowZoomDeferredContent(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) = RowZoomDeferredContent(modifier, frameOffset = 0, content = content)

/**
 * 多个独立内容块可通过 [frameOffset] 错开首次组合。0 表示紧随详情首帧，
 * 正数表示额外等待的帧数。仅对首帧前已在场的内容块生效，已显示的内容不会重新隐藏。
 */
@Composable
fun RowZoomDeferredContent(
    modifier: Modifier = Modifier,
    frameOffset: Int,
    content: @Composable BoxScope.() -> Unit,
) {
    require(frameOffset >= 0) { "额外等待帧数不能为负数" }
    val page = LocalZoomDetail.current
    val ready = page == null || page.detailFrameReady || page.fullscreen
    val visible = if (frameOffset == 0) ready else {
        // 已录制的窗口重新装配、滚动后新增的内容都无需额外等待。
        var shown by remember(page) { mutableStateOf(ready) }
        if (ready && !shown) LaunchedEffect(page, frameOffset) {
            repeat(frameOffset) { withFrameNanos { } }
            shown = true
        }
        shown
    }
    Box(modifier) {
        if (visible) content()
    }
}

/**
 * 同一窗口内从来源行展开到详情的受控动画容器，最低 API 31。
 *
 * [activeKey] 由宿主持有；null 显示 [home]，非 null 显示对应 [content]。
 * [onDismissRequest] 仅请求返回，不直接修改宿主状态；详情内的返回按钮也应修改同一状态。
 * Host 必须常驻且获得有限宽高。来源行放在 home 中，用 [couiRowZoomSource] 注册，
 * [sourceKey] 默认直接使用 activeKey；允许宿主将页面身份映射到不依赖文案的来源身份。
 * [sourceKey] 在页面打开时用于查找来源行；同 key 反向只接续当前页，不重建起点。
 *
 * 首次组合或没有有效来源布局时直接呈现全屏，不虚构展开起点；如果点击后页面突然
 * 全屏出现，先检查 [sourceKey] 是否与 [couiRowZoomSource] 的 key 一致、来源行是否仍在
 * [home] 中且已完成布局。不要把页面身份字符串直接当作来源 key，也不要先卸载来源页再切页。
 * 更早发生的原因通常是点击回调只修改了 `activeKey`，没有在点击事件内通过
 * [LocalCouiRowZoomHostState] 调用 [CouiRowZoomHostState.open]：页面要到下一轮
 * `SideEffect` 才创建，来源图层晚一帧录制，画面会像突然展开。
 * 收起时 home 立即恢复输入，退场窗口保留 Demo 的裁剪/缩放/圆角路径；同 key 反向接续
 * 现有位置和速度。关闭期间 [home] 及其来源行必须保持组合和父级背景，不能在 [activeKey]
 * 变为 null 的同一帧切换页面分支，否则来源层被释放，画面会只剩浅色圆角外壳（白壳）。
 * 关闭期间来源页 `home` 及其父级背景要保留组合；详情子树必须卸载，只重放已录制的
 * GraphicsLayer（不做 `toImageBitmap` 像素回读，避免关闭起始帧顿挫），退场窗口不设
 * pointerInput，否则详情 clickable 或外层输入拦截都会吞掉来源行点击，使退场动画无法打断。
 * [content] 必须在 `activeKey` 清空后仍能按 page key 渲染已退出的详情页；若宿主只查当前
 * 返回栈并返回空内容，窗口会变成纯白。
 * 背景色必须绘制在随目录缩放的 graphicsLayer 内部，不能留在外层根
 * Box；否则背景下沉时会在顶部露出一条固定底色的边。
 * 多级导航可在 content 中嵌套 Host，每层分别持有来源页，不接管返回栈、业务状态或保存策略。
 * [LocalCouiRowZoomPageActive] 可用于关闭后台页面自己的返回处理器。
 * 动画末段逐角对齐系统窗口，完成后解除转场裁剪。仅在不透明的 [backgroundColor] 完全覆盖
 * 目录后跳过目录与蒙层的绘制，目录仍保留在组合中。
 * 此效果来自 Kit Demo 的项目动效，不代表 COUI/Oplus 原厂默认窗口动画。
 * 来源层是 GraphicsLayer 录制而非像素快照；不要通过重放已释放的层来掩盖组合生命周期问题。
 */
@Composable
fun <T : Any> RowZoomHost(
    modifier: Modifier = Modifier,
    activeKey: T?,
    onDismissRequest: () -> Unit,
    backdropBlurEnabled: Boolean = true,
    thresholdHapticEnabled: Boolean = true,
    sourceKey: (T) -> Any = { it },
    tuning: CouiRowZoomTuning = CouiRowZoomDefaults.tuning,
    backgroundColor: Color = CouiTheme.colorScheme.background,
    home: @Composable () -> Unit,
    content: @Composable (T) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val parentActive = LocalCouiRowZoomPageActive.current
    val latestActiveKey by rememberUpdatedState(activeKey)
    val latestDismiss by rememberUpdatedState(onDismissRequest)
    val zoom = remember { RowZoom(activeKey, activeKey?.let(sourceKey)) }
    val discardExitedPages = remember(zoom) { { zoom.discardExitedPages() } }
    val hostState = remember { CouiRowZoomHostState() }
    val sourceKeyState = rememberUpdatedState(sourceKey)
    val tuningState = rememberUpdatedState(tuning)
    DisposableEffect(zoom, hostState) {
        hostState.openImpl = { active, source ->
            // activeKey 和来源 key 必须分别传入：activeKey 由宿主持有并用于 content(page.key)，
            // source 用于查找来源行。调用方紧接着更新 activeKey，SideEffect 不会重建页面。
            zoom.update(active, source, scope, tuningState.value) {
                focus.clearFocus(force = true)
            }
        }
        onDispose { hostState.openImpl = null }
    }
    LaunchedEffect(zoom) {
        zoom.update(activeKey, activeKey?.let(sourceKeyState.value), scope, tuningState.value) {
            focus.clearFocus(force = true)
        }
    }
    SideEffect {
        zoom.update(activeKey, activeKey?.let(sourceKeyState.value), scope, tuningState.value) {
            focus.clearFocus(force = true)
        }
    }
    DisposableEffect(zoom) { onDispose { zoom.dispose() } }
    // 详情已完全遮住目录时停止提交目录与遮罩，保留组合、位置和来源行供返回使用。
    val hidden by remember(zoom, backgroundColor) {
        derivedStateOf { backgroundColor.alpha == 1f && zoom.covered }
    }
    val fullBlur = remember {
        val radius = CouiRowZoomDefaults.BackdropBlurRadiusPx
        BlurEffect(null, radius, radius, TileMode.Clamp)
    }
    Box(modifier.fillMaxSize().clipToBounds()) {
        Box(Modifier.matchParentSize().graphicsLayer {
            val blur = if (backdropBlurEnabled && !hidden) zoom.blur else 0f
            renderEffect = when {
                blur <= 0f -> null
                blur >= 1f -> fullBlur
                else -> {
                    val radius = blur * CouiRowZoomDefaults.BackdropBlurRadiusPx
                    BlurEffect(null, radius, radius, TileMode.Clamp)
                }
            }
        }.drawWithContent {
            if (hidden) return@drawWithContent
            drawRect(backgroundColor)
            val factor = rowZoomTrack(zoom.depth, 1f, .968f, .907f, .88f)
            scale(factor, factor) { this@drawWithContent.drawContent() }
        }) {
            // 目录绘制指令单独录制，外层缩放只重放图层。保留画布缩放，避免改变
            // 来源行的布局坐标、返回时的命中范围以及模糊所需的整窗底色。
            Box(Modifier.fillMaxSize().graphicsLayer {}.onGloballyPositioned { zoom.root = it }
                .then(if (activeKey == null && parentActive) Modifier else Modifier.clearAndSetSemantics {})) {
                CompositionLocalProvider(
                    LocalZoom provides zoom,
                    LocalZoomDetail provides null,
                    LocalCouiRowZoomHostState provides hostState,
                    LocalCouiRowZoomPageActive provides (parentActive && activeKey == null),
                    LocalCouiRowZoomDiscardExitedPages provides discardExitedPages,
                ) { home() }
            }
        }
        if (zoom.pages.isNotEmpty()) {
            Box(Modifier.matchParentSize().graphicsLayer {}.drawWithContent {
                if (hidden) return@drawWithContent
                val cover = zoom.pages.maxOfOrNull { it.previewBackdrop } ?: 0f
                if (cover > 0f) drawRect(backgroundColor, alpha = cover)
                drawRect(Color.Black, alpha = rowZoomTrack(zoom.depth, 0f, .09f, .265f, .30f))
            })
        }
        for (page in zoom.pages) key(page.key) {
            val foreground = parentActive && activeKey == page.key && zoom.activeKey == page.key
            val haptic = LocalHapticFeedback.current
            PredictiveBackHandler(enabled = foreground) { events ->
                val ticket = page.generation
                fun ownsGesture() = latestActiveKey == page.key && ticket == page.generation
                var crossed = false
                try {
                    events.collect { event ->
                        if (!ownsGesture()) return@collect
                        page.drag(event)
                        if (!crossed && event.progress >= CouiRowZoomDefaults.ZoomCommitThreshold) {
                            crossed = true
                            if (thresholdHapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    }
                    if (ownsGesture()) {
                        latestDismiss()
                        // 宿主可以拒绝返回；未改变目标时复位预览。接受时 update 会接管同一弹簧。
                        page.move(scope, true)
                    }
                } catch (cancelled: CancellationException) {
                    if (ownsGesture()) page.move(scope, true)
                    throw cancelled
                }
            }
            ZoomWindow(page, zoom, foreground, backgroundColor) {
                CompositionLocalProvider(
                    LocalCouiRowZoomPageActive provides foreground,
                    LocalZoomDetail provides page,
                    LocalZoom provides null,
                    LocalCouiRowZoomHostState provides null,
                ) {
                    @Suppress("UNCHECKED_CAST")
                    content(page.key as T)
                }
            }
        }
    }
}

@Composable
private fun BoxScope.ZoomWindow(page: RowZoomPage, zoom: RowZoom, foreground: Boolean,
    background: Color, content: @Composable () -> Unit) {
    // 图层归窗口持有。退场时详情节点先卸载，标题与最后一帧一起保留到窗口释放。
    val rowTitleLayer = rememberGraphicsLayer()
    val pageTitleLayer = rememberGraphicsLayer()
    DisposableEffect(page, rowTitleLayer, pageTitleLayer) {
        page.rowTitle.layer = rowTitleLayer
        page.pageTitle.layer = pageTitleLayer
        onDispose {
            page.rowTitle.clear()
            page.pageTitle.clear()
        }
    }
    // 与 Demo 相同：关闭期间卸载详情子树，只重放已录制的 GraphicsLayer，
    // 退场窗口完全不设 pointerInput，来源行可立即点击打断。
    val frame = rememberGraphicsLayer()
    val viewport = remember(page) { mutableStateOf<LayoutCoordinates?>(null) }
    val insets = LocalView.current.rootWindowInsets
    val corners = remember(insets) { WindowCorners(insets) }
    // 目录滚动时来源行会移动。窗口每帧读取行的当前布局，退回动画才会跟着列表走；
    // 行已注销时沿用关闭瞬间的落点。
    fun windowBounds(size: Size) = if (page.fullscreen) Rect(0f, 0f, size.width, size.height)
        else page.bounds(size, zoom.bounds(page.sourceKey) ?: page.origin)
    // 退场页画在目录上方，但完全不接管触摸：卡片缩回期间目录必须立刻能点、能滚。
    // 输入只由前台页持有，退场页关闭语义与焦点，避免误触发它自己的控件。
    val showDetail = page.detailRequested && !page.closing
    val input = if (foreground) Modifier.zIndex(2f).pointerInput(page) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                event.changes.forEach { change ->
                    // 正文尚不可见或正在侧滑预览时，避免触发隐藏控件。
                    if (!page.interactive) change.consume()
                }
            }
        }
    } else Modifier.zIndex(2f).clearAndSetSemantics {}.focusProperties { canFocus = false }
    // 裁剪只属于转场。沿用同一个图层，铺满后关闭 clip，返回预览时重新使用窗口轮廓。
    Box(Modifier.matchParentSize().then(input).graphicsLayer {
        clip = !page.fullscreen && (page.origin != null || page.progress == 1f)
        if (clip) {
            val anchor = zoom.rows[page.sourceKey]
            shape = corners.shape(page, windowBounds(size), this, anchor)
        }
    }) {
        Box(Modifier.matchParentSize().drawWithContent {
            if (page.origin == null && page.progress < 1f) {
                drawContent()
                drawRowZoomTitles(page, page.bounds(size), null, 0f)
            } else {
                val rect = windowBounds(size)
                val anchor = if (page.fullscreen) null else zoom.rows[page.sourceKey]
                val body = if (page.fullscreen) 1f else page.bodyAlpha()
                if (body > 0f) drawRect(background, alpha = body)
                drawContent()
                // 来源行画面叠在最上层：关闭过程先看到行本身，页面移除时不会再跳。
                val row = anchor?.layer
                val handoff = page.rowHandoff(row)
                if (handoff > 0f && row != null) {
                    row.alpha = handoff
                    row.translationX = rect.left
                    row.translationY = rect.top
                    drawLayer(row)
                }
                drawRowZoomTitles(page, rect, anchor?.coordinates, handoff)
                page.onWindowDrawn()
            }
        }) {
            Box(Modifier.matchParentSize().graphicsLayer {
                val rect = windowBounds(size)
                transformOrigin = TransformOrigin(0f, 0f)
                // 在外层更新透明度，避免为了渐显而反复录制整页。
                // 首帧也让子树参与绘制，目标文字才能在正文出现前完成录制。
                frame.alpha = if (page.fullscreen) 1f else page.detailAlpha()
                // 两轴独立时，较快的高度弹簧可能先到达全屏，内容必须仍覆盖整个裁剪框。
                // 按宽度等比绘制，另由窗口裁剪控制可见高度，中间帧不会被拉宽。
                scaleX = if (size.width > 0f && size.height > 0f) rect.width / size.width else 1f
                scaleY = scaleX
                translationX = rect.center.x - size.width * scaleX / 2f
                translationY = if (page.fullscreen) 0f else rect.top + page.detailOffsetY(scaleY)
            }) {
                // 子节点首次定位前提供页内坐标，首帧即按完整页面裁剪材质。
                Box(Modifier.matchParentSize().onPlaced {
                    page.pageTitle.root = it
                    viewport.value = it
                }.drawWithContent {
                    // 与 Demo 相同：收回期间只重放最后一张图层，不重放失效 RenderNode，
                    // 也不做像素回读；重开同帧继续录制，不额外等重组。
                    if (showDetail) {
                        frame.record { this@drawWithContent.drawContent() }
                        page.onDetailRecorded()
                    }
                    if (frame.size.width > 0) drawLayer(frame)
                }) {
                    if (showDetail) CompositionLocalProvider(LocalCouiMaterialViewport provides viewport, content = content)
                }
            }
        }
    }
}

// 进度是空间比例。X / Y 曲线以 1 为基准，按调节值调整中段速度。
internal fun rowZoomWindowBounds(from: Rect, screen: Size, x: Float, y: Float, tuning: CouiRowZoomTuning): Rect {
    val horizontal = rowZoomTrack(x.pow(tuning.xCurve), 0f, .093f, .814f, 1f)
    val vertical = y.pow(tuning.yCurve)
    val top = rowZoomTopProgress(vertical)
    val bottom = rowZoomTrack(vertical, 0f, .1835f, .759f, 1f)
    return Rect(from.left * (1f - horizontal), from.top * (1f - top),
        from.right + (screen.width - from.right) * horizontal,
        from.bottom + (screen.height - from.bottom) * bottom)
}

// 分屏窗口可能只覆盖部分屏幕圆角。各角沿用系统上报的物理位置，不随 RTL 互换。
private class WindowCorners(insets: WindowInsets?) {
    private val topLeft = insets?.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius ?: 0
    private val topRight = insets?.getRoundedCorner(RoundedCorner.POSITION_TOP_RIGHT)?.radius ?: 0
    private val bottomRight = insets?.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_RIGHT)?.radius ?: 0
    private val bottomLeft = insets?.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_LEFT)?.radius ?: 0

    fun shape(page: RowZoomPage, rect: Rect, density: Density, anchor: RowAnchor?): Shape {
        fun corner(px: Int, outer: Boolean): CornerRadius {
            val screen = px.toFloat()
            val radius = page.radiusForBounds(density, rect, screen)
            return CornerRadius(if (outer) radius else page.innerRadius(radius, screen))
        }
        val first = anchor?.first == true
        val last = anchor?.last == true
        val tl = corner(topLeft, first)
        val tr = if (topRight == topLeft) tl else corner(topRight, first)
        val bl = if (bottomLeft == topLeft && first == last) tl else corner(bottomLeft, last)
        val br = if (bottomRight == bottomLeft) bl else corner(bottomRight, last)
        return WindowShape(RoundRect(rect, tl, tr, br, bl))
    }
}

private class WindowShape(val bounds: RoundRect) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) =
        Outline.Rounded(bounds)
}

internal fun rowZoomTopProgress(vertical: Float) = rowZoomTrack(vertical, 0f, .2183f, .7828f, 1f)

internal fun rowZoomTrack(p: Float, a: Float, b: Float, c: Float, d: Float): Float {
    fun join(u: Float, v: Float) = if (u * v <= 0f) 0f else 2f * u * v / (u + v)
    val m0 = (b - a) / .21f
    val m1 = (c - b) / .565f
    val m2 = (d - c) / .225f
    val u = join(m0, m1)
    val v = join(m1, m2)
    fun segment(t: Float, len: Float, left: Float, right: Float, l: Float, r: Float): Float =
        left + (right - left) * t * t * (3f - 2f * t) + len * t * (1f - t) * ((1f - t) * l - t * r)
    return when {
        p <= 0f -> a
        p >= 1f -> d
        p < .21f -> segment(p / .21f, .21f, a, b, m0, u)
        p < .775f -> segment((p - .21f) / .565f, .565f, b, c, u, v)
        else -> segment((p - .775f) / .225f, .225f, c, d, v, m2)
    }
}
