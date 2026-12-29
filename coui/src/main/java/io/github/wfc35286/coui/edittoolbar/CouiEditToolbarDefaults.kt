// Copyright © 2026 wfc35286-coui

package io.github.wfc35286.coui.edittoolbar

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.wfc35286.coui.effect.CouiFloatingMaterial
import io.github.wfc35286.coui.effect.CouiFloatingShadow
import io.github.wfc35286.coui.effect.LocalCouiContourGlowEnabled
import io.github.wfc35286.coui.floatingtoolbar.CouiFloatingToolbarDefaults

/** 编辑工具栏项颜色；由宿主可复制并通过 [CouiEditToolbarDefaults.style] 或 [CouiEditToolbarStyle] 覆盖。 */
data class CouiEditToolbarColors(
    val selected: Color,
    val content: Color,
    val disabledContent: Color,
)

/** 编辑工具栏胶囊外观及其逐项前景色；胶囊尺寸由 [CouiEditToolbarDefaults] 固定。 */
data class CouiEditToolbarStyle(
    val dark: Boolean,
    val material: CouiFloatingMaterial,
    val shadow: CouiFloatingShadow,
    val colors: CouiEditToolbarColors,
    val lightColor: Color,
    val contourGlowEnabled: Boolean,
)

/** Gallery 编辑工具栏的固定布局与浮动表面预设。 */
object CouiEditToolbarDefaults {
    /** 原厂竖屏工具栏项高，也是胶囊高度。 */
    val height = 56.dp

    /** 原厂 `Outline.setRoundRect` 的 28dp 四角半径。 */
    internal val shape = RoundedCornerShape(height / 2)

    /** 原厂胶囊的最大边长；竖屏模式限制宽度。 */
    val maximumWidth = 460.dp

    internal val itemWidth = 51.dp
    internal val itemSpacing = 8.dp
    internal val iconFrameWidth = 48.dp
    internal val iconFrameHeight = 24.dp
    internal val iconSize = 24.dp
    internal val labelWidth = 49.dp
    internal val labelSpacing = 1.dp
    internal val labelSize = 8.sp
    internal val labelLineHeight = 14.sp

    /** 原厂深色编辑画布上的选中黄与白色 alpha 前景色；各项由宿主可复制后传给 [style] 覆盖。 */
    fun colors(): CouiEditToolbarColors = CouiEditToolbarColors(
        selected = Color(0xFFFFB200),
        content = Color(0x73FFFFFF),
        disabledContent = Color(0x33FFFFFF),
    )

    /**
     * Gallery capsule stroke 参数装配到公开浮动材质；阴影投影关闭，原生私有描边器不在库内调用。
     * [dark] 选择 Gallery 深/浅色边缘参数；[colors] 覆盖选中、普通和禁用前景。
     */
    @Composable
    fun style(
        dark: Boolean = true,
        colors: CouiEditToolbarColors = CouiEditToolbarDefaults.colors(),
    ): CouiEditToolbarStyle {
        val surface = CouiFloatingToolbarDefaults.style(
            dark = dark,
            containerColor = Color(0xFF232323),
        )
        val galleryMaterial = surface.material.copy(
            edgeAlpha = if (dark) 0.8f else 0.25f,
            edgeWidthDp = 2.5f,
            innerGlowAlpha = if (dark) 0.03f else 0.1f,
            strokeType = 1,
        )
        return CouiEditToolbarStyle(
            dark = dark,
            material = galleryMaterial,
            shadow = surface.shadow.copy(
                elevation = 0f,
                color = Color.Transparent,
                causticColor = Color.Transparent,
            ),
            colors = colors,
            lightColor = surface.lightColor,
            contourGlowEnabled = LocalCouiContourGlowEnabled.current,
        )
    }
}
