package com.itos.coui.demo

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import android.os.Build
import android.view.RoundedCorner
import android.view.View
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.zIndex
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.itos.coui.layout.CouiPageDefaults
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.pow

private val LocalZoom = compositionLocalOf<RowZoom?> { null }
// 转场完全展开时的目录模糊半径（px）；关闭过程随 depth 线性减小。
private const val BackdropBlurRadiusPx = 24f
// 模糊在窗口收放到这个进度前归零，比卡片更早结束。
private const val BackdropBlurSettle = .55f
// 内容透明度的起止进度：只在贴近来源行的末端淡出，其余行程保持不透明。
private const val ContentFadeStart = .04f
private const val ContentFadeEnd = .13f
// 侧滑进度到达这里时给一次触觉提示；是否收回仍由系统的预测返回判定决定。
private const val ZoomCommitThreshold = .42f
internal val LocalDemoPageActive = compositionLocalOf { true }
internal val LocalDiscardExitedDemoPages = compositionLocalOf<() -> Unit> { {} }

private class RowAnchor(val first: Boolean, val last: Boolean) {
    var coordinates: LayoutCoordinates? = null
    var layer: GraphicsLayer? = null
}

private class ZoomPage(val route: String, source: Rect?, restored: Boolean = false) {
    var origin by mutableStateOf(source)
    private val x = Animatable(if (restored) 1f else 0f)
    private val y = Animatable(if (restored) 1f else 0f)
    private val preview = Animatable(0f)
    private var side by mutableFloatStateOf(1f)
    private var motion: Job? = null
    var tuning by mutableStateOf(ZoomTuning())

    // 圆角按方向使用不同速度：打开时尽快到目标圆角，退回时保持到贴近来源行才收。
    var opening by mutableStateOf(!restored)
    val progress get() = y.value.coerceIn(0f, 1f)
    val depth get() = progress * (1f - .07f * preview.value)
    val previewBackdrop get() = (preview.value * 4f).coerceIn(0f, 1f) * progress
    val interactive get() = preview.value == 0f && progress > .2f
    var generation = 0
        private set
    /** 该页正在收回；再次打开同一行时新建一层，让旧页把收回动画播完。 */
    var closing = false

    fun discard() {
        generation++
        motion?.cancel()
        motion = null
    }

    fun move(scope: CoroutineScope, open: Boolean, finished: () -> Unit = {}) {
        // 同一条目改变方向时，旧任务不能在新一轮打开后移除页面。
        val ticket = ++generation
        closing = !open
        val vx = x.velocity
        val vy = y.velocity
        motion?.cancel()
        opening = open
        val target = if (open) 1f else 0f
        val settings = tuning
        motion = scope.launch {
            coroutineScope {
                launch { x.animateTo(target, spring(settings.damping, settings.xStiffness, .001f), vx) }
                launch { y.animateTo(target, spring(settings.damping, settings.yStiffness, .001f), vy) }
                if (preview.value != 0f) launch {
                    preview.animateTo(0f, spring(1f, 420f, .001f))
                }
            }
            if (ticket == generation) finished()
        }
    }

    /** 模糊进度：收敛得比窗口快，动画结束时目录已经清晰。 */
    val blurProgress get() = (progress / BackdropBlurSettle).coerceIn(0f, 1f)

    suspend fun drag(event: BackEventCompat) {
        side = if (event.swipeEdge == BackEventCompat.EDGE_RIGHT) -1f else 1f
        val remaining = 1f - event.progress.coerceIn(0f, 1f)
        preview.snapTo(1f - remaining * remaining * remaining)
    }

    // 侧滑阶段只做整页等比缩放和侧移。提交后，手势变换随窗口一起收回。
    // source 让退场页跟住来源行的当前布局；缺省时使用打开或关闭瞬间的落点。
    fun bounds(size: Size, source: Rect? = origin): Rect {
        val p = progress
        val rect = source?.let { windowBounds(it, size, x.value.coerceIn(0f, 1f), p, tuning) }
            ?: Rect(0f, 0f, size.width, size.height)
        val drag = preview.value * p
        val dx = rect.width * .05f * drag
        val dy = rect.height * .05f * drag
        val shift = side * rect.width * .031f * drag
        val down = rect.height * .005f * drag
        return Rect(rect.left + dx + shift, rect.top + dy + down,
            rect.right - dx + shift, rect.bottom - dy + down)
    }

    // 外角跟随行的真实边界。起点保持行自己的圆角，屏幕圆角只在接近全屏时才接管，
    // 因此终点不会归零，也不会让页面一出现就像一张已经很大的卡片。
    fun radius(density: Density, size: Size, screen: Float, source: Rect? = origin): Float {
        val p = progress
        val rect = bounds(size, source)
        val limit = minOf(rect.minDimension / 2f, screen)
        val shape = with(density) {
            track(p, 24.dp.toPx(), 26.dp.toPx(), 34.dp.toPx(), 37.dp.toPx())
        }
        return minOf(rect.minDimension / 2f, maxOf(shape, limit * p * p))
    }

    // 内容在整段行程里保持清晰，只在贴近来源行的首尾极短一段淡入淡出。
    // 单调映射，反向不会跳变；中段不含透明度变化，打开和收回都能看清动画本身。
    fun contentAlpha(): Float {
        val t = ((progress - ContentFadeStart) / (ContentFadeEnd - ContentFadeStart)).coerceIn(0f, 1f)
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
        return if (opening) (1f - progress / .245f).coerceIn(0f, 1f) else (1f - progress / .16f).coerceIn(0f, 1f)
    }

    /** 卡片底色与内容同一节奏，避免关闭时留下空白色块。 */
    fun bodyAlpha(): Float = contentAlpha()
}

private class RowZoom(val open: (String, Rect) -> Unit) {
    var root: LayoutCoordinates? = null
    var activeRoute: String? = null
    val rows = mutableMapOf<String, RowAnchor>()
    val pages = mutableStateListOf<ZoomPage>()
    val depth get() = pages.maxOfOrNull { it.depth } ?: 0f
    // 多页并行时取“当前最模糊那层”，任何一层还在展开都不会提前变清晰。
    val blur get() = pages.maxOfOrNull { it.blurProgress } ?: 0f

    fun discardExitedPages() {
        pages.toList().filter { it.route != activeRoute }.forEach { page ->
            page.discard()
            pages.remove(page)
        }
    }

    fun bounds(route: String): Rect? {
        val parent = root?.takeIf { it.isAttached } ?: return null
        val row = rows[route]?.coordinates?.takeIf { it.isAttached } ?: return null
        return parent.localBoundingBoxOf(row, clipBounds = false).takeUnless { it.isEmpty }
    }
}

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
    val zoom = LocalZoom.current
    val anchor = remember(route, first, last) { RowAnchor(first, last) }
    if (zoom != null) DisposableEffect(zoom, route, anchor) {
        zoom.rows[route] = anchor
        onDispose { zoom.rows.remove(route, anchor) }
    }
    val moving = zoom?.pages?.any { it.route == route } == true
    val source = modifier.onGloballyPositioned { anchor.coordinates = it }
    val row = if (moving) {
        val layer = rememberGraphicsLayer()
        DisposableEffect(anchor, layer) {
            anchor.layer = layer
            onDispose { anchor.layer = null }
        }
        source.drawWithContent { layer.record { this@drawWithContent.drawContent() } }
    } else source
    DemoPreference(row, title = title, enabled = enabled, icon = icon, onClick = {
        val rect = zoom?.bounds(route)
        if (zoom != null && rect != null) zoom.open(route, rect) else onOpen()
    })
}

@Composable
internal fun DemoRowZoomHost(dark: Boolean, preferences: DemoPreferences, home: @Composable () -> Unit) {
    var active by rememberSaveable { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val zoom = remember {
        lateinit var host: RowZoom
        host = RowZoom { route, rect ->
            if (active == route) return@RowZoom
            // 目录里点另一行时，上一页就地开始收回，新页同时展开：两层并行，互不等待。
            active?.let { previous ->
                host.pages.firstOrNull { it.route == previous && !it.closing }?.let { old ->
                    host.bounds(previous)?.let { old.origin = it }
                    old.move(scope, false) { host.pages.remove(old) }
                }
            }
            // 连点同一行只保留一层：先清掉该路由的其他层，再让存活层反向续播，
            // 不新建从 0 淡入的窗口，否则会闪一下再展开。
            val page = host.pages.firstOrNull { it.route == route } ?: ZoomPage(route, rect)
            host.pages.removeAll { it.route == route && it !== page }
            host.pages.remove(page)
            host.pages.add(page)
            host.activeRoute = route
            active = route
            focus.clearFocus(force = true)
            page.tuning = preferences.zoomTuning
            page.move(scope, true)
        }
        host.activeRoute = active
        active?.let { host.pages.add(ZoomPage(it, null, restored = true).apply { tuning = preferences.zoomTuning }) }
        host
    }
    val discardExitedPages = remember(zoom) { { zoom.discardExitedPages() } }
    // 返回到目录即释放输入权：先让目录立即可点，收回动画继续在后台播完。
    fun close(page: ZoomPage) {
        if (active != page.route) return
        zoom.bounds(page.route)?.let { page.origin = it }
        active = null
        zoom.activeRoute = null
        focus.clearFocus(force = true)
        page.move(scope, false) { zoom.pages.remove(page) }
    }
    val colors = CouiPageDefaults.themeColors(dark)
    val enabled = preferences.transition == DemoTransition.RowZoom
    Box(Modifier.fillMaxSize().background(colors.background).clipToBounds()) {
        Box(Modifier.matchParentSize().graphicsLayer {
            // 可选模糊：只在转场进行时作用在目录上，静止时保持清晰。
            val blur = if (preferences.zoomBackdropBlur) zoom.blur else 0f
            renderEffect = if (blur > 0f) {
                BlurEffect(null, blur * BackdropBlurRadiusPx, blur * BackdropBlurRadiusPx, TileMode.Clamp)
            } else null
        }.drawWithContent {
            // 返回刚提交时目录仍在回弹。保持行的命中位置，连续点同一坐标也能重开。
            val factor = track(zoom.depth, 1f, .968f, .907f, .88f)
            scale(factor, factor) { this@drawWithContent.drawContent() }
        }) {
            Box(Modifier.fillMaxSize().onGloballyPositioned { zoom.root = it }
                .then(if (active == null) Modifier else Modifier.clearAndSetSemantics {})) {
                CompositionLocalProvider(LocalZoom provides if (enabled) zoom else null,
                    LocalDemoPageActive provides (active == null),
                    LocalDiscardExitedDemoPages provides discardExitedPages) { home() }
            }
        }
        if (zoom.pages.isNotEmpty()) {
            Box(Modifier.matchParentSize().drawWithContent {
                val cover = zoom.pages.maxOfOrNull { it.previewBackdrop } ?: 0f
                if (cover > 0f) drawRect(colors.background, alpha = cover)
                drawRect(Color.Black, alpha = track(zoom.depth, 0f, .09f, .265f, .30f))
            })
        }
        for (page in zoom.pages) key(page.route) {
            val foreground = active == page.route
            // 是否提交交回系统预测返回的默认判定：取消即回原位，完成即收回。
            // 振动只做提示，在系统认可的这个进度点触发，不改变手势结论。
            val haptic = LocalHapticFeedback.current
            PredictiveBackHandler(enabled = foreground) { events ->
                val ticket = page.generation
                fun ownsGesture() = active == page.route && ticket == page.generation
                var crossed = false
                try {
                    events.collect { event ->
                        if (!ownsGesture()) return@collect
                        page.drag(event)
                        if (!crossed && event.progress >= ZoomCommitThreshold) {
                            crossed = true
                            if (preferences.zoomThresholdHaptic) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                        }
                    }
                    if (ownsGesture()) close(page)
                } catch (cancelled: CancellationException) {
                    if (ownsGesture()) page.move(scope, true)
                    throw cancelled
                }
            }
            ZoomWindow(page, zoom, foreground, colors.background) {
                CompositionLocalProvider(LocalDemoPageActive provides foreground) {
                    DemoSecondaryPage(page.route, dark, preferences, back = { close(page) })
                }
            }
        }
    }
}

@Composable
private fun BoxScope.ZoomWindow(page: ZoomPage, zoom: RowZoom, foreground: Boolean,
    background: Color, content: @Composable () -> Unit) {
    val path = remember { Path() }
    // 退回时重放该页最后一张画面，避免它的控件继续占用触摸。
    val frame = rememberGraphicsLayer()
    // 窗口圆角不能小于屏幕圆角，读取失败时按 16dp 处理。
    val view = LocalView.current
    val fallbackCorner = with(LocalDensity.current) { 16.dp.toPx() }
    val screenCorner = remember(view, view.rootWindowInsets) { deviceCornerRadiusPx(view) } ?: fallbackCorner
    // 目录滚动时来源行会移动。窗口每帧读取行的当前布局，退回动画才会跟着列表走；
    // 行已注销时沿用关闭瞬间的落点。
    fun live() = zoom.bounds(page.route) ?: page.origin
    // 退场页画在目录上方，但完全不接管触摸：卡片缩回期间目录必须立刻能点、能滚。
    // 输入只由前台页持有，退场页关闭语义与焦点，避免误触发它自己的控件。
    val input = if (foreground) Modifier.zIndex(2f).pointerInput(page) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val visible = page.bounds(size.toSize(), live())
                event.changes.forEach { change ->
                    // 只有手势进行中才吞掉触摸；平时卡片外的点击要交给下面的目录行。
                    if (!page.interactive) change.consume()
                }
            }
        }
    } else Modifier.zIndex(2f).clearAndSetSemantics {}.focusProperties { canFocus = false }
    Box(Modifier.matchParentSize().then(input)) {
        Box(Modifier.matchParentSize().drawWithContent {
            val p = page.progress
            if (page.origin == null && p < 1f) {
                drawContent()
            } else {
                val rect = page.bounds(size, live())
                val anchor = zoom.rows[page.route]
                val radius = page.radius(this, size, screenCorner, live())
                // 组内非首尾的行起点没有外侧圆角：角度随展开一起长大，退回时保持到末段才收直。
                val inner = page.innerRadius(radius, screenCorner)
                val top = CornerRadius(if (anchor?.first == true) radius else inner)
                val bottom = CornerRadius(if (anchor?.last == true) radius else inner)
                path.reset()
                path.addRoundRect(RoundRect(rect, top, top, bottom, bottom))
                clipPath(path) {
                    // 卡片底色和详情内容同步进出；退回时两者一起让位给来源行画面。
                    val body = page.bodyAlpha()
                    if (body > 0f) drawRect(background.copy(alpha = body))
                    this@drawWithContent.drawContent()
                    // 来源行画面叠在最上层：关闭过程先看到行本身，页面移除时不会再跳。
                    val row = anchor?.layer
                    val handoff = page.rowHandoff(row)
                    if (handoff > 0f && row != null) {
                        row.alpha = handoff
                        row.translationX = rect.left
                        row.translationY = rect.top
                        drawLayer(row)
                    }
                }
            }
        }) {
            Box(Modifier.matchParentSize().graphicsLayer {
                val rect = page.bounds(size, live())
                transformOrigin = TransformOrigin(0f, 0f)
                // 两轴独立时，较快的高度弹簧可能先到达全屏，内容必须仍覆盖整个裁剪框。
                // 按宽度等比绘制，另由窗口裁剪控制可见高度，中间帧不会被拉宽。
                scaleX = if (size.width > 0f && size.height > 0f) rect.width / size.width else 1f
                scaleY = scaleX
                translationX = rect.center.x - size.width * scaleX / 2f
                translationY = rect.top
                alpha = page.contentAlpha()
            }) {
                Box(Modifier.matchParentSize().drawWithContent {
                    // 按全屏尺寸记录该页画面，再交给外层缩放/裁剪，截图不带变换。
                    // 收回期间内容已停止组合，只重放最后一张截图，页面控件不再占用触摸。
                    if (page.closing) {
                        if (frame.size.width > 0) drawLayer(frame)
                    } else {
                        frame.record { this@drawWithContent.drawContent() }
                        drawLayer(frame)
                    }
                }) { if (!page.closing) content() }
            }
        }
    }
}

// 进度是空间比例。X / Y 曲线以 1 为基准，按调节值调整中段速度。
private fun windowBounds(from: Rect, screen: Size, x: Float, y: Float, tuning: ZoomTuning): Rect {
    val horizontal = track(x.pow(tuning.xCurve), 0f, .093f, .814f, 1f)
    val vertical = y.pow(tuning.yCurve)
    val top = track(vertical, 0f, .2183f, .7828f, 1f)
    val bottom = track(vertical, 0f, .1835f, .759f, 1f)
    return Rect(from.left * (1f - horizontal), from.top * (1f - top),
        from.right + (screen.width - from.right) * horizontal,
        from.bottom + (screen.height - from.bottom) * bottom)
}

/** 读取窗口圆角；未报告时返回 null，由调用方套用统一回退。 */
private fun deviceCornerRadiusPx(view: View): Float? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    val insets = view.rootWindowInsets ?: return null
    val radius = insets.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius
        ?: insets.getRoundedCorner(RoundedCorner.POSITION_TOP_RIGHT)?.radius
        ?: insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_LEFT)?.radius
        ?: insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_RIGHT)?.radius
        ?: 0
    return radius.takeIf { it > 0 }?.toFloat()
}

private fun track(p: Float, a: Float, b: Float, c: Float, d: Float): Float {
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
