package io.github.wfc35286.coui.demo

import androidx.compose.runtime.Composable
import io.github.wfc35286.coui.backdrop.CouiBackdrop
import io.github.wfc35286.coui.dialog.CouiDialogDefaults
import io.github.wfc35286.coui.dialog.CouiDialogMaterial
import io.github.wfc35286.coui.menu.CouiMenuDefaults
import io.github.wfc35286.coui.menu.CouiMenuStyle
import io.github.wfc35286.coui.menu.rememberCouiWindowBackdrop
import io.github.wfc35286.coui.theme.CouiTheme

@Composable
internal fun demoDialogMaterial(backdrop: CouiBackdrop? = null): CouiDialogMaterial? {
    val windowBackdrop = backdrop ?: rememberCouiWindowBackdrop()
    return if (windowBackdrop != null && CouiDialogDefaults.isMaterialSupported()) {
        CouiDialogDefaults.material(CouiTheme.isDark)
    } else null
}

@Composable
internal fun demoMenuStyle(dark: Boolean): CouiMenuStyle {
    return CouiMenuDefaults.style(dark).copy(
        shape = DemoShapes.menu,
        itemShape = DemoShapes.menuItem,
        checkboxShape = DemoShapes.checkbox,
        checkboxBorderShape = DemoShapes.checkboxBorder,
    )
}
