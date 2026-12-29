// Copyright © 2026 wfc35286-coui

package io.github.wfc35286.coui.edittoolbar

import androidx.annotation.RequiresApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.wfc35286.coui.backdrop.CouiBackdrop
import io.github.wfc35286.coui.backdrop.LocalCouiBackdrop
import io.github.wfc35286.coui.scroll.couiHorizontalScroll
import io.github.wfc35286.coui.effect.CouiFloatingRenderer
import io.github.wfc35286.coui.effect.CouiFloatingSurface
import io.github.wfc35286.coui.effect.SpotlightPreset
import io.github.wfc35286.coui.effect.couiFloatingSurface
import io.github.wfc35286.coui.effect.couiToolbarFeedback
import io.github.wfc35286.coui.effect.rememberCouiSpotlight
import io.github.wfc35286.coui.icon.Icon
import io.github.wfc35286.coui.motion.couiPressMotion
import io.github.wfc35286.coui.motion.couiTouchMotion
import io.github.wfc35286.coui.motion.rememberCouiPressMotion
import io.github.wfc35286.coui.motion.rememberCouiTouchMotion
import io.github.wfc35286.coui.motion.rememberCouiScaleVisibility
import io.github.wfc35286.coui.theme.CouiText as Text
import io.github.wfc35286.coui.theme.ProvideCouiContent

/**
 * 编辑工具栏项。[value] 是稳定且唯一的业务标识，[label] 是本地化单行文字，[icon] 是 24dp 图标；
 * 整项的无障碍名称由 label 提供，图标自身不重复设 contentDescription。[enabled] 仅控制该项交互和禁用色，
 * 不禁用宿主回调。
 */
data class CouiEditToolbarItem<T : Any>(
    val value: T,
    val label: String,
    val icon: ImageVector,
    val enabled: Boolean = true,
)

private data class EditToolbarMetrics(val width: Int, val height: Int)

/**
 * 横向图片编辑工具栏：选中项只切换图标与文字颜色，不绘制独立的选中底块。
 * 放入 COUI `Scaffold.bottomBar` 可自动取得背景源；第三方容器应传入不含本栏的正文背景源。
 * 整栏 `visible` 显隐时保留组合以完成缩放退场，IME 避让仍由宿主处理。16dp 水平值是胶囊外边距，内部列表滚动视口铺满胶囊。
 *
 * [items] 为非空工具列表，每个 [CouiEditToolbarItem.value] 唯一且 [CouiEditToolbarItem.label] 非空白；[selectedValue]
 * 由宿主持有且必须属于当前列表。[onSelected] 在用户选择项目时提交新值；点击当前已选项同样提交该值，重复点击
 * 是否触发同一业务动作由宿主决定。
 *
 * [visible] = false 时保留节点完成退场并移除交互语义、禁用滚动；[enabled] 和单项 [CouiEditToolbarItem.enabled]
 * 只关闭对应选择、滚动和触摸反馈，不禁用宿主业务回调。[backdrop] 省略时读取 COUI Scaffold 栏位；它必须不含本栏，
 * 否则会产生自采样。[renderer] 必须是此节点独占的单主体渲染器，省略时由组件创建。[dark] 默认使用 Gallery 黑色
 * 编辑画布的交互分支，不跟随应用主题。[style] 覆盖胶囊材质、投影、颜色和边缘开关，省略时使用
 * [CouiEditToolbarDefaults.style]。
 *
 * 组件不处理 IME 避让。横向滚动由 `couiHorizontalScroll` 提供，支持滑到边界后的阻尼拖动、回弹，并在两侧确实还有
 * 被视口遮住的内容时渐隐 50dp；裁切与触摸位移/缩放由同一个胶囊图形层处理，预览留白由宿主提供。
 * [modifier] 应用于组件根布局；宽度、高度、内边距与裁剪由组件管理，宿主不要再为同一节点叠加静态裁剪或额外轮廓绘制。
 *
 * @throws IllegalArgumentException 当工具列表为空、包含重复值、标签为空白、选中值无效或 renderer 不是单主体时。
 * @throws IllegalStateException 当当前作用域没有可用背景源且未显式传入 [backdrop] 时。
 */
@RequiresApi(34)
@Composable
fun <T : Any> EditToolbar(
    modifier: Modifier = Modifier,
    items: List<CouiEditToolbarItem<T>>,
    selectedValue: T,
    onSelected: (T) -> Unit,
    visible: Boolean = true,
    enabled: Boolean = true,
    backdrop: CouiBackdrop = checkNotNull(LocalCouiBackdrop.current) {
        "编辑工具栏需要显式 backdrop 或 COUI Scaffold 的独立栏位"
    },
    renderer: CouiFloatingRenderer = remember { CouiFloatingRenderer.standalone() },
    dark: Boolean = true,
    style: CouiEditToolbarStyle = CouiEditToolbarDefaults.style(dark),
) {
    require(items.isNotEmpty()) { "编辑工具栏至少需要一个工具项" }
    require(items.map { it.value }.distinct().size == items.size) { "编辑工具栏的 value 必须唯一" }
    require(items.all { it.label.isNotBlank() }) { "编辑工具栏的 label 不能为空" }
    require(items.any { it.value == selectedValue }) { "当前选中值必须属于编辑工具栏 items" }
    require(renderer.standalone) { "编辑工具栏需要单主体 CouiFloatingRenderer.standalone()" }

    val density = LocalDensity.current
    val bottomMargin = if (WindowInsets.tappableElement.getBottom(density) > 0) 0.dp else 8.dp
    val visibility = rememberCouiScaleVisibility(visible)
    val (lightInput, drawLight) = rememberCouiSpotlight(
        interactive = visible && enabled,
        preset = SpotlightPreset.OpaqueSmall2,
        dark = style.dark,
        color = style.lightColor,
    )
    val contentLayer = rememberGraphicsLayer()
    val scrollState = rememberScrollState()
    val motion = rememberCouiTouchMotion(visible && enabled)
    val press = rememberCouiPressMotion()
    val onSelect by rememberUpdatedState(onSelected)
    val selectedIndex = items.indexOfFirst { it.value == selectedValue }
    var metrics by remember { mutableStateOf(EditToolbarMetrics(0, 0)) }

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth()
            .windowInsetsPadding(WindowInsets.tappableElement.only(WindowInsetsSides.Bottom))
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp + bottomMargin),
        contentAlignment = Alignment.Center,
    ) {
        val slotStep = CouiEditToolbarDefaults.itemWidth + CouiEditToolbarDefaults.itemSpacing
        val naturalWidth =
            CouiEditToolbarDefaults.itemWidth * items.size + CouiEditToolbarDefaults.itemSpacing * (items.size - 1)
        val pillWidth = minOf(maxWidth, CouiEditToolbarDefaults.maximumWidth, naturalWidth)
        val viewportWidthPx = with(density) { pillWidth.roundToPx() }
        val itemWidthPx = with(density) { CouiEditToolbarDefaults.itemWidth.roundToPx() }
        val slotStepPx = with(density) { slotStep.roundToPx() }
        val rowSemantics = if (enabled) {
            Modifier.selectableGroup()
        } else {
            Modifier.selectableGroup().semantics { disabled() }
        }
        val hiddenSemantics = if (visible) Modifier else {
            Modifier.clearAndSetSemantics {}.focusProperties { canFocus = false }
        }
        LaunchedEffect(selectedIndex, viewportWidthPx, itemWidthPx, slotStepPx, items.size, scrollState.maxValue) {
            val itemStart = selectedIndex * slotStepPx
            val itemEnd = itemStart + itemWidthPx
            val target = when {
                itemStart < scrollState.value -> itemStart
                itemEnd > scrollState.value + viewportWidthPx -> itemEnd - viewportWidthPx
                else -> scrollState.value
            }.coerceIn(0, scrollState.maxValue)
            if (target != scrollState.value) scrollState.animateScrollTo(target)
        }

        Box(
            Modifier.width(pillWidth).height(CouiEditToolbarDefaults.height)
                // Material SDF 保持圆角；外观裁剪在下方随 motion 平移缩放，不能用未动画的父边界裁掉绘制余量。
                .couiFloatingSurface(
                    backdrop = backdrop,
                    renderer = renderer,
                    material = style.material,
                    shadow = style.shadow,
                    shape = CouiEditToolbarDefaults.shape,
                    contentLayer = contentLayer,
                    contourGlowEnabled = style.contourGlowEnabled,
                    foregroundComposition = true,
                    beforeContent = null,
                    useMenuLightEdge = false,
                    sampleDrawnSurfaces = true,
                ) {
                    val width = metrics.width.toFloat()
                    val height = metrics.height.toFloat()
                    CouiFloatingSurface(
                        bounds = Rect(Offset(motion.translationX.value, motion.translationY.value),
                            Size(width, height)),
                        scaleX = (motion.scaleX.value + press.scale.value - 1f) * visibility.scale.value,
                        scaleY = (motion.scaleY.value + press.scale.value - 1f) * visibility.scale.value,
                        cornerWeight = 2f,
                        cornerRadius = height * 0.5f,
                        alpha = visibility.alpha.value.coerceIn(0f, 1f),
                        visible = visibility.isPresent && width > 0f,
                    )
                }
                .onSizeChanged { metrics = EditToolbarMetrics(it.width, it.height) },
        ) {
            Box(
                Modifier.fillMaxSize()
                    .graphicsLayer {
                        transformOrigin = TransformOrigin.Center
                        translationX = motion.translationX.value
                        translationY = motion.translationY.value
                        scaleX = (motion.scaleX.value + press.scale.value - 1f) * visibility.scale.value
                        scaleY = (motion.scaleY.value + press.scale.value - 1f) * visibility.scale.value
                        shape = CouiEditToolbarDefaults.shape
                        clip = true
                    }
                    .couiTouchMotion(motion, visible && enabled, cancelOnConsumedMove = false, consumeDrag = false)
                    .couiPressMotion(press, visible && enabled, cancelOnConsumedMove = false)
                    .then(hiddenSemantics)
                    .then(lightInput)
                    .drawWithContent {
                        contentLayer.pivotOffset = Offset(metrics.width / 2f, metrics.height / 2f)
                        contentLayer.renderEffect = visibility.foregroundBlurEffect
                        contentLayer.record { this@drawWithContent.drawContent() }
                    }
            ) {
                Box(
                    Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            if (visible && enabled) {
                                // Gallery EditorLinearListView: 50dp edge fade only when that edge hides content.
                                val fade = 50.dp.toPx().coerceAtMost(size.width / 2f)
                                if (fade > 0f && size.width > 0f) {
                                    val fadeLeft = scrollState.value > 0
                                    val fadeRight = scrollState.value < scrollState.maxValue
                                    if (fadeLeft || fadeRight) {
                                        val left = if (fadeLeft) Color.Transparent else Color.Black
                                        val right = if (fadeRight) Color.Transparent else Color.Black
                                        drawRect(
                                            brush = Brush.horizontalGradient(
                                                0f to left, fade / size.width to Color.Black,
                                                (size.width - fade) / size.width to Color.Black, 1f to right,
                                            ),
                                            blendMode = BlendMode.DstIn,
                                        )
                                    }
                                }
                            }
                        },
                ) {
                Row(
                    Modifier.fillMaxSize()
                        .couiHorizontalScroll(scrollState, enabled = visible && enabled)
                        .then(rowSemantics),
                    horizontalArrangement = Arrangement.spacedBy(CouiEditToolbarDefaults.itemSpacing),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items.forEachIndexed { index, item ->
                        key(item.value) {
                            EditToolbarItemNode(
                                item = item,
                                selected = index == selectedIndex,
                                visible = visible,
                                enabled = enabled,
                                dark = style.dark,
                                selectedColor = style.colors.selected,
                                contentColor = style.colors.content,
                                disabledColor = style.colors.disabledContent,
                                onClick = { onSelect(item.value) },
                            )
                        }
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun <T : Any> EditToolbarItemNode(
    item: CouiEditToolbarItem<T>,
    selected: Boolean,
    visible: Boolean,
    enabled: Boolean,
    dark: Boolean,
    selectedColor: Color,
    contentColor: Color,
    disabledColor: Color,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val itemEnabled = enabled && item.enabled
    val color = when {
        !itemEnabled -> disabledColor
        selected -> selectedColor
        else -> contentColor
    }
    val selection = if (visible) {
        Modifier.couiToolbarFeedback(dark, interactionSource, enabled = itemEnabled, pressFeedback = true)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                enabled = itemEnabled,
                role = Role.Tab,
                onClick = onClick,
            )
    } else {
        Modifier.clearAndSetSemantics {}.focusProperties { canFocus = false }
    }
    Column(
        Modifier.width(CouiEditToolbarDefaults.itemWidth).fillMaxHeight().then(selection),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.width(CouiEditToolbarDefaults.iconFrameWidth).height(CouiEditToolbarDefaults.iconFrameHeight),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                modifier = Modifier.size(CouiEditToolbarDefaults.iconSize),
                imageVector = item.icon,
                contentDescription = null,
                tint = color,
            )
        }
        Spacer(Modifier.height(CouiEditToolbarDefaults.labelSpacing))
        ProvideCouiContent(color = color) {
            Text(
                modifier = Modifier.width(CouiEditToolbarDefaults.labelWidth),
                text = item.label,
                color = color,
                fontSize = CouiEditToolbarDefaults.labelSize,
                lineHeight = CouiEditToolbarDefaults.labelLineHeight,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
