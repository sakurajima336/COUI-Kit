// Copyright © 2026 wfc35286-coui

package io.github.wfc35286.coui.motion

import androidx.compose.runtime.Immutable

/**
 * 整行展开的双轴弹簧与空间曲线配置；全部参数必须为有限正数。
 * [xStiffness] / [yStiffness] 使用 Compose spring 的刚度单位；曲线指数以 1 为基准。
 * 配置在每次打开时读取，正在退出的页面保留原配置。
 */
@Immutable
data class CouiRowZoomTuning(
    val damping: Float = 1f,
    val xStiffness: Float = 200f,
    val yStiffness: Float = 200f,
    val xCurve: Float = 1f,
    val yCurve: Float = 1f,
) {
    init {
        require(listOf(damping, xStiffness, yStiffness, xCurve, yCurve).all { it.isFinite() && it > 0f }) {
            "整行展开的阻尼、刚度与曲线指数必须为有限正数"
        }
    }
}

/** Kit Demo 整行展开预设；不代表 COUI/Oplus 原厂默认窗口动画。 */
object CouiRowZoomDefaults {
    val tuning = CouiRowZoomTuning()

    internal const val StyleChangeStart = .08f
    internal const val StyleChangeEnd = .32f
    internal const val RowFadeEnd = .23f
    // 返回时将详情淡出限制在接近来源行的末段，避免窗口仍有多行高度时画面发虚。
    internal const val DetailFadeStart = .03f
    internal const val DetailFadeEnd = .12f
    internal const val MaxOpeningFrameNanos = 24_000_000L
    internal const val TitleChangeStart = .36f
    internal const val TitleChangeEnd = .64f

    internal const val BackdropBlurRadiusPx = 24f
    internal const val BackdropBlurSettle = .55f
    internal const val ContentFadeStart = .02f
    internal const val ContentFadeEnd = .08f
    internal const val ZoomCommitThreshold = .42f
}
