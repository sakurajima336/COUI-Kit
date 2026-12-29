// Copyright © 2026 wfc35286-coui

package io.github.wfc35286.coui.demo

import io.github.wfc35286.coui.icons.CouiIcons
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import io.github.wfc35286.coui.scroll.couiVerticalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import io.github.wfc35286.coui.effect.CouiFloatingRenderer
import io.github.wfc35286.coui.effect.LocalCouiContourGlowEnabled
import io.github.wfc35286.coui.effect.couiNavigationFeedback
import io.github.wfc35286.coui.floatingactionbutton.CouiFabColor
import io.github.wfc35286.coui.floatingactionbutton.CouiFabDefaults
import io.github.wfc35286.coui.icon.Icon
import io.github.wfc35286.coui.navigation.NavigationBar
import io.github.wfc35286.coui.navigation.CouiNavigationBarAction
import io.github.wfc35286.coui.navigation.CouiNavigationBarDefaults
import io.github.wfc35286.coui.navigation.CouiNavigationItem
import io.github.wfc35286.coui.search.SearchBar
import io.github.wfc35286.coui.search.rememberCouiSearchBarState
import io.github.wfc35286.coui.layout.CouiPageDefaults
import io.github.wfc35286.coui.motion.LocalCouiRowZoomDiscardExitedPages
import io.github.wfc35286.coui.menu.CouiMenuItem
import io.github.wfc35286.coui.layout.Group
import io.github.wfc35286.coui.layout.Scaffold
import io.github.wfc35286.coui.motion.couiScaleVisibility
import io.github.wfc35286.coui.motion.rememberCouiScaleVisibility
import io.github.wfc35286.coui.navigation3.CouiBackPreset
import io.github.wfc35286.coui.navigation3.PredictiveBackNavDisplay
import io.github.wfc35286.coui.topappbar.CollapsingTopAppBar
import io.github.wfc35286.coui.topappbar.CouiTopAppBarDefaults
import io.github.wfc35286.coui.topappbar.LargeTopAppBar

@RequiresApi(34)
private class DemoRenderers {
    val bottom = CouiFloatingRenderer()
}

@Composable
internal fun DemoApp(dark: Boolean, preferences: DemoPreferences, onToggleTheme: () -> Unit, openPage: (String) -> Unit) {
    var effectPage by rememberSaveable { mutableStateOf<String?>(null) }
    val home by rememberUpdatedState<@Composable () -> Unit> {
        DemoHome(dark, preferences, onToggleTheme, openPage, openEffect = { effectPage = it })
    }
    val effectDetail by rememberUpdatedState<@Composable (String) -> Unit> { route ->
        DemoSecondaryPage(route, dark, preferences, back = { effectPage = null })
    }
    val entries = rememberDecoratedNavEntries(
        backStack = listOfNotNull("home", effectPage),
        entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator<String>()),
    ) { route ->
        NavEntry(route) { if (route == "home") home() else effectDetail(route) }
    }
    val transition = preferences.transition
    DemoRowZoomHost(dark, preferences) {
        val effectiveTransition = rememberUpdatedState(transition)
        val back = rememberUpdatedState { effectPage = null }
        PredictiveBackNavDisplay(
            entries = entries,
            preset = if (effectiveTransition.value == DemoTransition.Aosp) CouiBackPreset.AOSP else CouiBackPreset.CHATGPT,
            backHandlerEnabled = effectiveTransition.value != DemoTransition.RowZoom,
            onBack = { back.value() },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DemoHome(dark: Boolean, preferences: DemoPreferences, onToggleTheme: () -> Unit,
    openPage: (String) -> Unit, openEffect: (String) -> Unit) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    val contour = preferences.contour
    var leftAccessory by rememberSaveable { mutableStateOf(true) }
    var rightAccessory by rememberSaveable { mutableStateOf(true) }
    var query by rememberSaveable { mutableStateOf("") }
    var searching by rememberSaveable { mutableStateOf(false) }
    val rendering = remember { if (Build.VERSION.SDK_INT >= 34) runCatching { DemoRenderers() } else null }
    val renderers = rendering?.getOrNull()
    val titles = listOf(stringResource(R.string.controls), stringResource(R.string.effects), stringResource(R.string.demo_settings))
    val navigation = listOf(CouiIcons.Filled.Grid, DemoIcons.Effects, DemoIcons.Settings)
    val selectedNavigation = listOf(CouiIcons.Filled.Grid, DemoIcons.EffectsSelected, DemoIcons.SettingsSelected)
    val discardExitedPages = LocalCouiRowZoomDiscardExitedPages.current
    val selectPage: (Int) -> Unit = { target ->
        if (target != page) {
            discardExitedPages()
            page = target
            query = ""
            searching = false
        }
    }
    val pageState = rememberSaveableStateHolder()
    val scrolls = List(3) { rememberScrollState() }
    val componentSearchScroll = rememberScrollState()
    LaunchedEffect(query) { componentSearchScroll.scrollTo(0) }
    val headers = List(3) { index -> CouiTopAppBarDefaults.exitUntilCollapsedScrollBehavior(scrolls[index]) }
    val colors = MaterialTheme.colorScheme
    val background = CouiPageDefaults.themeColors(dark).background
    // 目录不在搜索时，无需为详情打开和退场重新组合整个首页。
    BackHandler(page == 0 && searching && LocalDemoPageActive.current) { searching = false; query = "" }
    CompositionLocalProvider(LocalCouiContourGlowEnabled provides contour) {
        val contentScroll = if (page == 0 && query.isNotBlank()) componentSearchScroll else scrolls[page]
        val behavior = headers[page]
        val header = behavior.state
        val search = key(page) { rememberCouiSearchBarState(page == 0 && searching) }
        val density = LocalDensity.current
        // 输入法以目标高度通知显隐，让底栏从键盘开始收起的那一帧就在原处回弹。
        val bottomBarVisible = !(page == 0 && searching && WindowInsets.imeAnimationTarget.getBottom(density) > 0)
        val imePadding = if (LocalWindowInfo.current.isWindowFocused) Modifier.imePadding() else Modifier
        Scaffold(modifier = Modifier.fillMaxSize()
            .nestedScroll(behavior.nestedScrollConnection), containerColor = background,
            topBar = {
                if (page == 0) {
                    CollapsingTopAppBar(state = header, searchState = search, title = titles[page],
                        color = colors.onSurface, dark = dark) {
                            SearchBar(state = search, query = query, onQueryChange = { query = it },
                                onExpandedChange = { searching = it; if (!it) query = "" },
                                placeholder = stringResource(R.string.catalog_search_hint),
                                cancelText = stringResource(R.string.catalog_search_cancel),
                                clearDescription = stringResource(R.string.catalog_search_clear),
                                dark = dark, shadowProgress = header.collapsedFraction)
                    }
                } else LargeTopAppBar(title = { Text(titles[page], maxLines = 1) },
                    scrollBehavior = behavior, dark = dark,
                    colors = CouiTopAppBarDefaults.colors(titleColor = colors.onSurface, dark = dark))
            }, bottomBar = {
                if (Build.VERSION.SDK_INT >= 34 && renderers != null) {
                    Box(Modifier.fillMaxWidth()) {
                        NavigationBar(
                            modifier = Modifier.align(Alignment.BottomCenter),
                            renderer = renderers.bottom,
                            items = titles.mapIndexed { index, title ->
                                CouiNavigationItem(title = title, icon = navigation[index], selectedIcon = selectedNavigation[index])
                            },
                            selectedIndex = page,
                            visible = bottomBarVisible,
                            leftAction = CouiNavigationBarAction(
                                icon = CouiIcons.Filled.DarkLight,
                                contentDescription = stringResource(R.string.toggle_theme),
                                onClick = onToggleTheme,
                                visible = leftAccessory,
                            ),
                            rightAction = CouiNavigationBarAction(
                                icon = CouiIcons.Filled.Add,
                                contentDescription = stringResource(R.string.catalog_fab),
                                onClick = { openPage("fab") },
                                visible = rightAccessory,
                                style = CouiNavigationBarDefaults.coloredActionStyle(
                                    containerColor = if (preferences.materialTheme) Color.Unspecified
                                        else CouiFabDefaults.containerColor(CouiFabColor.Notes, dark),
                                    dark = dark,
                                ),
                            ),
                            dark = dark,
                            onSelection = selectPage,
                        )
                    }
                } else PlainDemoBottomBar(titles, navigation, selectedNavigation, page, selectPage, dark, bottomBarVisible)
            } ) { innerPadding ->
            pageState.SaveableStateProvider(page) {
                val contentPadding = remember(header, innerPadding, density) { header.contentPadding(innerPadding, density) }
                Column(Modifier.fillMaxSize().consumeWindowInsets(innerPadding).then(imePadding)
                    .couiVerticalScroll(contentScroll).padding(contentPadding)
                    .padding(bottom = 16.dp)) {
                    rendering?.exceptionOrNull()?.let { failure ->
                        Text(stringResource(R.string.renderer_error, failure.message ?: failure.javaClass.simpleName),
                            Modifier.padding(32.dp), color = colors.error)
                    }
                    when (page) {
                        0 -> DemoCatalog(DemoComponentGroups, openPage, query = query)
                        1 -> {
                            var menuExpanded by remember { mutableStateOf(false) }
                            val options = DemoTransition.entries.map { preset ->
                                val label = when (preset) {
                                    DemoTransition.RowZoom -> R.string.effect_transition_row_zoom
                                    DemoTransition.Aosp -> R.string.effect_transition_aosp
                                    DemoTransition.ChatGpt -> R.string.effect_transition_chatgpt
                                }
                                CouiMenuItem(preset, stringResource(label), selected = preset == preferences.transition)
                            }
                            Group {
                                DemoPopupPreference(
                                    title = stringResource(R.string.effect_transition_style),
                                    value = options.first { it.selected }.text,
                                    expanded = menuExpanded,
                                    onExpandedChange = { menuExpanded = it },
                                    items = options,
                                    onItemClick = { preferences.setTransitionPreset(it.value) },
                                    menuStyle = demoMenuStyle(dark),
                                )
                            }
                            if (preferences.transition == DemoTransition.RowZoom) ZoomControls(preferences)
                            DemoCatalog(DemoEffectGroups, openEffect)
                        }
                        else -> SettingsDemo(dark, preferences, leftAccessory, { leftAccessory = it },
                            rightAccessory, { rightAccessory = it }, onAbout = { openPage("about") },
                            onReset = { preferences.reset(); leftAccessory = true; rightAccessory = true })
                    }
                }
            }
        }
    }
}

@Composable
private fun PlainDemoBottomBar(titles: List<String>, icons: List<ImageVector>, selectedIcons: List<ImageVector>, page: Int,
    select: (Int) -> Unit, dark: Boolean, visible: Boolean) {
    val visibility = rememberCouiScaleVisibility(visible)
    Box(Modifier.fillMaxWidth().couiScaleVisibility(visibility).background(MaterialTheme.colorScheme.surface)
        .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Bottom))
        .height(64.dp)) {
        if (!visibility.isPresent) return@Box
        Row(Modifier.fillMaxSize().then(if (visible) Modifier.selectableGroup() else Modifier.clearAndSetSemantics {}),
            verticalAlignment = Alignment.CenterVertically) {
            titles.forEachIndexed { index, title ->
                val source = remember { MutableInteractionSource() }
                Column(Modifier.weight(1f).clip(DemoShapes.couiCapsule).couiNavigationFeedback(dark, source)
                    .selectable(index == page, source, null, visible, Role.Tab, onClick = { select(index) }).padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    val color = if (index == page) io.github.wfc35286.coui.theme.CouiTheme.colorScheme.accent else MaterialTheme.colorScheme.onSurfaceVariant
                    Icon(modifier = Modifier.size(24.dp), imageVector = if (index == page) selectedIcons[index] else icons[index],
                        contentDescription = null, tint = color)
                    Text(title, style = MaterialTheme.typography.labelMedium, color = color)
                }
            }
        }
    }
}
