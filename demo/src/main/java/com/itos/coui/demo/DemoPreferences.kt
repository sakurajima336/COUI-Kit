package com.itos.coui.demo

import android.content.Context
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

internal enum class DemoTransition { RowZoom, Aosp, ChatGpt }

internal data class ZoomTuning(
    val damping: Float = 1f,
    val xStiffness: Float = 200f,
    val yStiffness: Float = 200f,
    val xCurve: Float = 1f,
    val yCurve: Float = 1f,
)

/** 应用状态由宿主持有；同任务的多个 Activity 共享，进程重建从本地偏好恢复。 */
@Stable
internal class DemoPreferences private constructor(context: Context) {
    private val store = context.applicationContext.getSharedPreferences("demo-settings", Context.MODE_PRIVATE)
    var darkOverride by mutableStateOf(if (store.contains("dark")) store.getBoolean("dark", false) else null)
        private set
    var materialTheme by mutableStateOf(store.getBoolean("materialTheme", false))
        private set
    fun materialTheme(value: Boolean) { materialTheme = value; store.edit().putBoolean("materialTheme", value).apply() }
    var contour by mutableStateOf(store.getBoolean("contour", true))
        private set
    var composeProgressiveBlur by mutableStateOf(store.getBoolean("composeProgressiveBlur", true))
        private set
    var transition by mutableStateOf(
        DemoTransition.entries.firstOrNull { it.name == store.getString("transition", null) }
            ?: when {
                !store.contains("aospBackPreview") -> DemoTransition.RowZoom
                store.getBoolean("aospBackPreview", false) -> DemoTransition.Aosp
                else -> DemoTransition.ChatGpt
            }
    )
        private set
    private val defaults = ZoomTuning()
    var zoomTuning by mutableStateOf(parseTuning())
        private set

    fun saveZoom(value: ZoomTuning) {
        zoomTuning = value
        store.edit().putFloat("zoomDamping", value.damping)
            .putFloat("zoomXStiffness", value.xStiffness).putFloat("zoomYStiffness", value.yStiffness)
            .putFloat("zoomXCurve", value.xCurve).putFloat("zoomYCurve", value.yCurve).apply()
    }

    var zoomBackdropBlur by mutableStateOf(store.getBoolean("zoomBackdropBlur", true))
        private set

    fun zoomBackdropBlur(value: Boolean) {
        zoomBackdropBlur = value
        store.edit().putBoolean("zoomBackdropBlur", value).apply()
    }

    var zoomThresholdHaptic by mutableStateOf(store.getBoolean("zoomThresholdHaptic", true))
        private set

    fun zoomThresholdHaptic(value: Boolean) {
        zoomThresholdHaptic = value
        store.edit().putBoolean("zoomThresholdHaptic", value).apply()
    }

    private fun parseTuning(): ZoomTuning {
        // 旧版本写下的刚度按当时范围仍可读；非法值回落到当前默认，避免弹簧收到越界参数。
        fun read(key: String, fallback: Float, range: ClosedFloatingPointRange<Float>): Float {
            val stored = store.getFloat(key, fallback)
            return if (stored.isFinite() && stored in range) stored else fallback
        }
        return ZoomTuning(
            damping = read("zoomDamping", defaults.damping, .5f..1.5f),
            xStiffness = read("zoomXStiffness", defaults.xStiffness, 100f..1000f),
            yStiffness = read("zoomYStiffness", defaults.yStiffness, 100f..1000f),
            xCurve = read("zoomXCurve", defaults.xCurve, .5f..2f),
            yCurve = read("zoomYCurve", defaults.yCurve, .5f..2f),
        )
    }

    var messageInputCamera by mutableStateOf(store.getBoolean("messageInputCamera", true))
        private set
    var messageInputMore by mutableStateOf(store.getBoolean("messageInputMore", true))
        private set
    var messageInputSend by mutableStateOf(store.getBoolean("messageInputSend", true))
        private set

    fun messageInputCamera(value: Boolean) {
        messageInputCamera = value
        store.edit().putBoolean("messageInputCamera", value).apply()
    }

    fun messageInputMore(value: Boolean) {
        messageInputMore = value
        store.edit().putBoolean("messageInputMore", value).apply()
    }

    fun messageInputSend(value: Boolean) {
        messageInputSend = value
        store.edit().putBoolean("messageInputSend", value).apply()
    }

    fun dark(value: Boolean) { darkOverride = value; store.edit().putBoolean("dark", value).apply() }
    fun contour(value: Boolean) { contour = value; store.edit().putBoolean("contour", value).apply() }
    fun composeProgressiveBlur(value: Boolean) {
        composeProgressiveBlur = value
        store.edit().putBoolean("composeProgressiveBlur", value).apply()
    }
    fun setTransitionPreset(value: DemoTransition) {
        transition = value
        store.edit().putString("transition", value.name).apply()
    }
    fun reset() { materialTheme(false); contour(true); composeProgressiveBlur(true); setTransitionPreset(DemoTransition.RowZoom); zoomBackdropBlur(true); zoomThresholdHaptic(true); saveZoom(defaults) }

    companion object {
        private var instance: DemoPreferences? = null
        fun get(context: Context): DemoPreferences = instance ?: DemoPreferences(context).also { instance = it }
    }
}
