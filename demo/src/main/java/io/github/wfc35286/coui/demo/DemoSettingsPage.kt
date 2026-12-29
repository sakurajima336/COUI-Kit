// Copyright © 2026 wfc35286-coui

package io.github.wfc35286.coui.demo

import io.github.wfc35286.coui.icons.CouiIcons
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import io.github.wfc35286.coui.scroll.couiVerticalScroll
import io.github.wfc35286.coui.scroll.CouiOverscrollEffect
import io.github.wfc35286.coui.scroll.rememberCouiOverscrollEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.wfc35286.coui.effect.couiButtonFeedback
import io.github.wfc35286.coui.icon.Icon
import io.github.wfc35286.coui.motion.couiRowZoomTitle
import io.github.wfc35286.coui.shape.CouiShape
import io.github.wfc35286.coui.text.CouiTextKind
import io.github.wfc35286.coui.text.rememberCouiTextStyle
import io.github.wfc35286.coui.topappbar.LargeTopAppBar
import io.github.wfc35286.coui.topappbar.TopAppBarButton
import io.github.wfc35286.coui.topappbar.CouiTopAppBarButtonDefaults
import io.github.wfc35286.coui.topappbar.CouiTopAppBarDefaults
import io.github.wfc35286.coui.effect.LocalCouiContourGlowEnabled
import androidx.compose.ui.platform.LocalDensity
import android.os.Build

import io.github.wfc35286.coui.layout.*

/**
 * Demo 二级页统一使用大标题折叠顶栏。业务导航和返回拦截由宿主处理。
 * floatingAction 位于正文采样源之外，按页面安全区固定放置，不参与正文滚动。
 */
@Composable
internal fun DemoSettingsPage(
    modifier: Modifier = Modifier,
    title: String,
    backDescription: String,
    onBack: () -> Unit,
    dark: Boolean,
    colors: CouiPageColors,
    scrollState: ScrollState = rememberScrollState(),
    actions: @Composable () -> Unit = {},
    overscrollEffect: CouiOverscrollEffect? = rememberCouiOverscrollEffect(),
    floatingAction: (@Composable BoxScope.() -> Unit)? = null,
    bottomBar: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val density = LocalDensity.current.density
    val contour = LocalCouiContourGlowEnabled.current
    val behavior = CouiTopAppBarDefaults.exitUntilCollapsedScrollBehavior(
        canScroll = { scrollState.maxValue > 0 })
    val localDensity = LocalDensity.current
    // 使用 rememberCouiImeInsets 临时启用 adjustResize，避免与系统 ADJUST_PAN 双重上移并在菜单/弹窗夺焦时稳住占位。
    val imeInsets = rememberCouiImeInsets()
    Scaffold(modifier = modifier.fillMaxSize().background(colors.background)
        .windowInsetsPadding(imeInsets)
        .nestedScroll(behavior.nestedScrollConnection),
        containerColor = colors.background,
        floatingActionButton = floatingAction,
        bottomBar = bottomBar,
        topBar = {
            val navigation: @Composable () -> Unit = {
                    if (Build.VERSION.SDK_INT >= 34) {
                        // 返回按钮保留完整内光晕，投影仍使用圆形按钮的几何。
                        TopAppBarButton(onClick = onBack, style = CouiTopAppBarButtonDefaults.style(dark, search = true).copy(
                            contentColor = colors.title,
                            textStyle = rememberCouiTextStyle(CouiTextKind.TopBar), cursorColor = colors.accent,
                            shadow = { CouiTopAppBarButtonDefaults.shadow(dark, it, density, contour, alphaScale = 1f) },
                        )) {
                            Icon(modifier = Modifier.size(24.dp), imageVector = CouiIcons.Filled.Back,
                                contentDescription = backDescription)
                        }
                    } else Box(Modifier.size(48.dp).clip(CouiShape(24.dp, 2f))
                        .couiButtonFeedback(dark, source, true)
                        .clickable(source, indication = null, role = Role.Button, onClick = onBack)
                        .semantics { contentDescription = backDescription }, contentAlignment = Alignment.Center) {
                        DemoSettingsArrow(Modifier.size(24.dp), back = true, color = colors.title)
                    }
            }
            val barColors = CouiTopAppBarDefaults.colors(titleColor = colors.title, dark = dark)
            LargeTopAppBar(title = {
                androidx.compose.material3.Text(title, Modifier.couiRowZoomTitle(title),
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }, navigationIcon = navigation, actions = { actions() },
                scrollBehavior = behavior, dark = dark, colors = barColors)
    }) { innerPadding ->
        val contentPadding = remember(behavior, innerPadding, localDensity) {
            behavior.state.contentPadding(innerPadding, localDensity)
        }
        Column(Modifier.fillMaxSize().couiVerticalScroll(scrollState, overscrollEffect = overscrollEffect)
            .padding(contentPadding).consumeWindowInsets(innerPadding)
            .padding(bottom = CouiPageDefaults.groupSpacing), content = content)
    }
}
