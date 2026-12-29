// Copyright © 2026 wfc35286-coui

package io.github.wfc35286.coui.motion

import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.suspendCancellableCoroutine
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** JVM state/geometry checks for the extracted public component; not a GPU or device test. */
class RowZoomHostTest {
    private lateinit var clock: ManualFrameClock
    private lateinit var scope: CoroutineScope
    private val source = Rect(24f, 300f, 1056f, 452f)
    private val screen = Size(1080f, 2400f)

    @Before fun setUp() {
        clock = ManualFrameClock()
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined + clock)
    }
    @After fun tearDown() { scope.cancel() }

    @Test fun geometryStartsAtSourceAndEndsFullscreen() {
        assertEquals(source, rowZoomWindowBounds(source, screen, 0f, 0f, CouiRowZoomDefaults.tuning))
        assertEquals(Rect(0f, 0f, 1080f, 2400f),
            rowZoomWindowBounds(source, screen, 1f, 1f, CouiRowZoomDefaults.tuning))
    }

    @Test fun geometryRetainsDemoKeyframe() {
        val rect = rowZoomWindowBounds(source, screen, .21f, .21f, CouiRowZoomDefaults.tuning)
        assertEquals(source.left * (1f - .093f), rect.left, .001f)
        assertEquals(source.top * (1f - .2183f), rect.top, .001f)
        assertEquals(source.right + (screen.width - source.right) * .093f, rect.right, .001f)
        assertEquals(source.bottom + (screen.height - source.bottom) * .1835f, rect.bottom, .001f)
    }

    @Test fun geometryStaysMonotonic() {
        var previous = source
        for (frame in 0..100) {
            val p = frame / 100f
            val rect = rowZoomWindowBounds(source, screen, p, p, CouiRowZoomDefaults.tuning)
            assertTrue(rect.left <= previous.left + .001f)
            assertTrue(rect.top <= previous.top + .001f)
            assertTrue(rect.right >= previous.right - .001f)
            assertTrue(rect.bottom >= previous.bottom - .001f)
            assertTrue(rect.width > 0f && rect.height > 0f)
            previous = rect
        }
    }

    @Test fun reversalKeepsCurrentProgressAndInvalidatesClose() {
        val page = RowZoomPage("theme", "theme", null, restored = true)
        var removed = false
        page.move(scope, false) { removed = true }
        clock.advanceFrames(10)
        val before = page.progress
        val ticket = page.generation
        page.move(scope, true)
        assertEquals(before, page.progress, 0f)
        assertTrue(page.generation > ticket)
        clock.advanceFrames(180)
        assertFalse(removed)
        assertEquals(1f, page.progress, .001f)
    }

    @Test fun axesAdvanceIndependently() {
        val page = RowZoomPage("theme", "theme", source).apply {
            tuning = CouiRowZoomTuning(xStiffness = 100f, yStiffness = 1000f)
        }
        page.move(scope, true)
        clock.advanceFrames(8)
        val rect = page.bounds(screen)
        val horizontal = (rect.width - source.width) / (screen.width - source.width)
        assertTrue(horizontal < page.progress)
        assertTrue(rect.width > 0f && rect.height > 0f)
    }

    @Test fun cancelledBackReturnsToFullscreen() {
        val page = RowZoomPage("theme", "theme", source, restored = true)
        runBlocking { page.drag(androidx.activity.BackEventCompat(0f, 0f, .5f, androidx.activity.BackEventCompat.EDGE_LEFT)) }
        assertTrue(page.bounds(screen).width < screen.width)
        assertFalse(page.interactive)
        page.move(scope, true)
        clock.advanceFrames(180)
        assertEquals(Rect(0f, 0f, screen.width, screen.height), page.bounds(screen))
        assertTrue(page.interactive)
    }

    @Test fun restoreStartsFullscreen() {
        val page = RowZoomPage("theme", "theme", null, restored = true)
        assertEquals(1f, page.progress, 0f)
        assertFalse(page.closing)
        assertTrue(page.interactive)
    }

    @Test fun closingPageRemainsInHostUntilRemoval() {
        // 从全屏位置开始退回；若起点就是来源行（progress=0），弹簧没有行程可走。
        val page = RowZoomPage("theme", "theme", source, restored = true)
        var removed = false
        page.move(scope, false) { removed = true }
        assertTrue(page.closing)
        clock.advanceFrames(8)
        assertFalse(removed)
        clock.advanceFrames(180)
        assertTrue(removed)
    }

    @Test fun fullscreenRadiusConvergesToScreenCornerOrZero() {
        // 全屏时页面必须铺到设备屏幕边缘；系统未报告圆角（0）时保持直角，
        // 不能停留在 37dp 的固定圆角而露出四角被压暗的底色。
        val page = RowZoomPage("theme", "theme", null, restored = true)
        assertEquals(0f, page.radius(Density(1f), screen, 0f), .001f)
        assertEquals(60f, page.radius(Density(1f), screen, 60f), .001f)
        assertEquals(540f, page.radius(Density(1f), screen, 900f), .001f)
    }

    @Test fun sourceRadiusStartsAtRowShape() {
        // 起点保持来源行的圆角，不因屏幕圆角下限而一开始就像大卡片。
        val page = RowZoomPage("theme", "theme", source)
        assertEquals(24f, page.radius(Density(1f), screen, 60f), .001f)
    }

    @Test fun tuningRejectsNonFiniteOrNonPositiveValues() {
        assertThrowsIllegalArgument { CouiRowZoomTuning(damping = Float.NaN) }
        assertThrowsIllegalArgument { CouiRowZoomTuning(xStiffness = 0f) }
        assertThrowsIllegalArgument { CouiRowZoomTuning(yCurve = -1f) }
        assertThrowsIllegalArgument { CouiRowZoomTuning(yStiffness = Float.POSITIVE_INFINITY) }
    }

    private fun assertThrowsIllegalArgument(block: () -> Unit) {
        try { block() } catch (_: IllegalArgumentException) { return }
        throw AssertionError("Expected IllegalArgumentException")
    }
}

/** Broadcast each virtual frame to both axis springs without wall-clock sleeps. */
private class ManualFrameClock : MonotonicFrameClock {
    private var time = 0L
    private val awaiters = mutableListOf<(Long) -> Unit>()

    override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R =
        suspendCancellableCoroutine { continuation ->
            val resume: (Long) -> Unit = { frame -> continuation.resumeWith(runCatching { onFrame(frame) }) }
            awaiters.add(resume)
            continuation.invokeOnCancellation { awaiters.remove(resume) }
        }

    fun advanceFrames(count: Int) {
        repeat(count) {
            time += 16_666_667L
            val frame = awaiters.toList()
            awaiters.clear()
            frame.forEach { it(time) }
        }
    }
}
