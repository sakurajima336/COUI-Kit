// Copyright © 2026 wfc35286-coui

package io.github.wfc35286.coui.demo

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import io.github.wfc35286.coui.backdrop.couiBackdrop
import io.github.wfc35286.coui.backdrop.rememberCouiBackdrop
import io.github.wfc35286.coui.dialog.CouiDialogAction
import io.github.wfc35286.coui.dialog.CouiDialogDefaults
import io.github.wfc35286.coui.dialog.InputDialog
import io.github.wfc35286.coui.effect.CouiFloatingRenderer
import io.github.wfc35286.coui.effect.couiButtonFeedback
import io.github.wfc35286.coui.icon.Icon
import io.github.wfc35286.coui.icons.CouiIcons
import io.github.wfc35286.coui.layout.CouiPageDefaults
import io.github.wfc35286.coui.layout.Divider
import io.github.wfc35286.coui.layout.Group
import io.github.wfc35286.coui.menu.CouiMenuItem
import io.github.wfc35286.coui.menu.Menu
import io.github.wfc35286.coui.menu.rememberCouiMenuAnchor
import io.github.wfc35286.coui.menu.rememberCouiWindowBackdrop
import io.github.wfc35286.coui.motion.RowZoomDeferredContent
import io.github.wfc35286.coui.segmentbutton.SegmentedControl
import io.github.wfc35286.coui.textfield.CouiTextFieldColors
import io.github.wfc35286.coui.textfield.CouiTextFieldDefaults
import io.github.wfc35286.coui.textfield.TextField
import io.github.wfc35286.coui.textfield.TextFieldSelector
import io.github.wfc35286.coui.textfield.UnderlinedTextField

/** Demo 删除按钮警示红。 */
private val ErrorRed = Color(0xFFDB382C)
private val ErrorRedDark = Color(0xFFFF6C61)
private val ExpandChevronEasing = CubicBezierEasing(0.3f, 0f, 0.1f, 1f)

private data class PhoneRow(val id: Int, val label: String, val number: String)
private data class KeyboardTypeOption(val label: String, val type: KeyboardType, val dividerBefore: Boolean = false)
private data class ImeActionOption(val label: String, val action: ImeAction)
private data class CapitalizationOption(val label: String, val capitalization: KeyboardCapitalization)

private val DemoKeyboardTypes = listOf(
    KeyboardTypeOption("Text", KeyboardType.Text),
    KeyboardTypeOption("Ascii", KeyboardType.Ascii),
    KeyboardTypeOption("Number", KeyboardType.Number, dividerBefore = true),
    KeyboardTypeOption("Decimal", KeyboardType.Decimal),
    KeyboardTypeOption("NumberSigned", KeyboardType.NumberSigned),
    KeyboardTypeOption("DecimalSigned", KeyboardType.DecimalSigned),
    KeyboardTypeOption("Phone", KeyboardType.Phone, dividerBefore = true),
    KeyboardTypeOption("Uri", KeyboardType.Uri),
    KeyboardTypeOption("Email", KeyboardType.Email),
    KeyboardTypeOption("Password", KeyboardType.Password, dividerBefore = true),
    KeyboardTypeOption("PasswordVisible", KeyboardType.PasswordVisible),
    KeyboardTypeOption("NumberPassword", KeyboardType.NumberPassword),
    KeyboardTypeOption("DecimalPassword", KeyboardType.DecimalPassword),
    KeyboardTypeOption("NumberPasswordSigned", KeyboardType.NumberPasswordSigned),
    KeyboardTypeOption("DecimalPasswordSigned", KeyboardType.DecimalPasswordSigned),
    KeyboardTypeOption("Date", KeyboardType.Date, dividerBefore = true),
    KeyboardTypeOption("Time", KeyboardType.Time),
    KeyboardTypeOption("DateTime", KeyboardType.DateTime),
    KeyboardTypeOption("PersonName", KeyboardType.PersonName, dividerBefore = true),
    KeyboardTypeOption("PostalAddress", KeyboardType.PostalAddress),
    KeyboardTypeOption("EmailSubject", KeyboardType.EmailSubject),
    KeyboardTypeOption("ShortMessage", KeyboardType.ShortMessage),
    KeyboardTypeOption("LongMessage", KeyboardType.LongMessage),
    KeyboardTypeOption("Filter", KeyboardType.Filter),
    KeyboardTypeOption("Phonetic", KeyboardType.Phonetic),
)

private val DemoImeActions = listOf(
    ImeActionOption("Default", ImeAction.Default),
    ImeActionOption("Done", ImeAction.Done),
    ImeActionOption("Go", ImeAction.Go),
    ImeActionOption("Search", ImeAction.Search),
    ImeActionOption("Send", ImeAction.Send),
    ImeActionOption("Next", ImeAction.Next),
    ImeActionOption("Previous", ImeAction.Previous),
    ImeActionOption("None", ImeAction.None),
)

private val DemoCapitalizations = listOf(
    CapitalizationOption("None", KeyboardCapitalization.None),
    CapitalizationOption("Characters", KeyboardCapitalization.Characters),
    CapitalizationOption("Words", KeyboardCapitalization.Words),
    CapitalizationOption("Sentences", KeyboardCapitalization.Sentences),
)

/** 原厂输入卡片（SelectedCardView）固定上下各加 2dp，内部输入行保持 52dp，单行卡总高 56dp 且展开/加行零跳动。 */
private val InputCardVerticalPadding = 2.dp

/**
 * 演示输入行与下划线输入框：顶部通过透明分段选择器切换「填充输入框」与「下划线输入框」。
 */
@Composable
internal fun TextFieldSample(dark: Boolean) {
    val focus = LocalFocusManager.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val tabLabels = listOf(
        stringResource(R.string.text_field_tab_filled),
        stringResource(R.string.text_field_tab_underlined),
    )

    Column(Modifier.fillMaxWidth()) {
        TextFieldModeSegmentedBar(
            dark = dark,
            selectedTab = selectedTab,
            onSelected = {
                if (selectedTab != it) {
                    focus.clearFocus()
                    selectedTab = it
                }
            },
            labels = tabLabels,
        )
        if (selectedTab == 0) {
            FilledTextFieldTab(dark = dark)
        } else {
            UnderlinedTextFieldTab(dark = dark)
        }
    }
}

@Composable
private fun TextFieldModeSegmentedBar(
    dark: Boolean,
    selectedTab: Int,
    onSelected: (Int) -> Unit,
    labels: List<String>,
) {
    val renderer = if (Build.VERSION.SDK_INT >= 34) {
        remember { runCatching { CouiFloatingRenderer.standalone() }.getOrNull() }
    } else null
    val backdrop = if (renderer != null) rememberCouiBackdrop() else null
    val pageColors = if (backdrop != null) CouiPageDefaults.themeColors(dark) else null
    Box(Modifier.fillMaxWidth().padding(top = CouiPageDefaults.groupSpacing)) {
        if (backdrop != null && pageColors != null) {
            Box(Modifier.matchParentSize().couiBackdrop(backdrop).background(pageColors.background))
        }
        SegmentedControl(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CouiPageDefaults.horizontalMargin, vertical = 4.dp),
            labels = labels,
            selectedIndex = selectedTab,
            onSelected = onSelected,
            backdrop = backdrop,
            dark = dark,
            renderer = renderer,
        )
    }
}

@Composable
private fun FilledTextFieldTab(dark: Boolean) {
    val colors = CouiTextFieldDefaults.colors(dark)
    val row = CouiTextFieldDefaults.minHeight
    Column(Modifier.fillMaxWidth()) {
        TitledFormCards(dark = dark, colors = colors)
        // 从上向下补齐卡片，后续批次只追加到已显示内容下方。按最少行数预留滚动范围，
        // 不锁定卡片高度，姓名折叠、电话加行和大字号仍由输入框实际测量。
        RowZoomDeferredContent(Modifier.heightIn(min = row), frameOffset = 2) {
            ContactNameCard(dark = dark, colors = colors)
        }
        RowZoomDeferredContent(Modifier.heightIn(min = row * 3), frameOffset = 3) {
            ContactDetailCards(dark = dark, colors = colors)
        }
        RowZoomDeferredContent(Modifier.heightIn(min = row * 3), frameOffset = 4) {
            NoteAndPasswordCards(dark = dark, colors = colors)
        }
        RowZoomDeferredContent(Modifier.heightIn(min = row * 5), frameOffset = 5) {
            KeyboardAndAccessCards(dark = dark, colors = colors)
        }
    }
}

@Composable
private fun ContactDetailCards(dark: Boolean, colors: CouiTextFieldColors) {
    val errorColor = if (dark) ErrorRedDark else ErrorRed
    var location by rememberSaveable { mutableStateOf("") }
    var twoLineText by rememberSaveable { mutableStateOf("") }

    Column(Modifier.fillMaxWidth()) {
        ContactPhoneCard(dark = dark, colors = colors, deleteColor = errorColor)

        Group {
            TextField(
                modifier = Modifier.padding(vertical = InputCardVerticalPadding),
                value = location,
                onValueChange = { location = it },
                dark = dark,
                colors = colors,
                placeholder = stringResource(R.string.text_field_location),
                trailing = {
                    Icon(
                        modifier = Modifier.size(CouiPageDefaults.iconSize),
                        imageVector = CouiIcons.Filled.Location,
                        contentDescription = null,
                        tint = colors.text,
                    )
                },
            )
        }

        Group(title = stringResource(R.string.text_field_two_line)) {
            TextField(
                modifier = Modifier.padding(vertical = InputCardVerticalPadding),
                value = twoLineText,
                onValueChange = { twoLineText = it },
                minLines = 2,
                maxLines = 2,
                dark = dark,
                colors = colors,
                placeholder = stringResource(R.string.text_field_two_line_hint),
            )
        }
    }
}

@Composable
private fun NoteAndPasswordCards(dark: Boolean, colors: CouiTextFieldColors) {
    val focus = LocalFocusManager.current
    var autoGrowText by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    val note = rememberTextFieldState()

    Column(Modifier.fillMaxWidth()) {
        Group(title = stringResource(R.string.text_field_auto_grow)) {
            TextField(
                modifier = Modifier.padding(vertical = InputCardVerticalPadding),
                value = autoGrowText,
                onValueChange = { autoGrowText = it },
                minLines = 1,
                maxLines = 3,
                dark = dark,
                colors = colors,
                placeholder = stringResource(R.string.text_field_auto_grow_hint),
            )
        }

        Group(title = stringResource(R.string.text_field_note)) {
            TextField(
                modifier = Modifier.padding(vertical = InputCardVerticalPadding),
                state = note,
                maxLines = 5,
                dark = dark,
                colors = colors,
                placeholder = stringResource(R.string.text_field_note_hint),
                leading = {
                    Icon(
                        modifier = Modifier.size(CouiPageDefaults.iconSize),
                        imageVector = CouiIcons.Filled.BookOpen,
                        contentDescription = null,
                        tint = colors.text,
                    )
                },
            )
        }

        Group {
            TextField(
                modifier = Modifier.padding(vertical = InputCardVerticalPadding),
                value = password,
                onValueChange = { password = it },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                visualTransformation = if (passwordVisible) VisualTransformation.None
                else PasswordVisualTransformation(),
                dark = dark,
                colors = colors,
                placeholder = stringResource(R.string.text_field_password),
                trailing = {
                    PasswordVisibilityButton(
                        visible = passwordVisible,
                        dark = dark,
                        tint = colors.placeholder,
                        onToggle = { passwordVisible = !passwordVisible },
                    )
                },
            )
        }
    }
}

@Composable
private fun KeyboardAndAccessCards(dark: Boolean, colors: CouiTextFieldColors) {
    Column(Modifier.fillMaxWidth()) {
        KeyboardOptionsCard(dark = dark, colors = colors)

        Group {
            Column(Modifier.padding(vertical = InputCardVerticalPadding)) {
                TextField(
                    value = stringResource(R.string.text_field_readonly_value),
                    onValueChange = {},
                    readOnly = true,
                    dark = dark,
                    colors = colors,
                )
                Divider()
                TextField(
                    value = stringResource(R.string.text_field_disabled_value),
                    onValueChange = {},
                    enabled = false,
                    dark = dark,
                    colors = colors,
                    prefix = {
                        TextFieldSelector(
                            text = stringResource(R.string.text_field_phone_mobile),
                            expanded = false,
                            onClick = {},
                            enabled = false,
                            dark = dark,
                            colors = colors,
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun TitledFormCards(dark: Boolean, colors: CouiTextFieldColors) {
    val focus = LocalFocusManager.current
    val dashPlaceholder = stringResource(R.string.text_field_titled_placeholder)
    var name by rememberSaveable { mutableStateOf("") }
    var templateId by rememberSaveable { mutableStateOf("") }
    var author by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var uid by rememberSaveable { mutableStateOf("0") }
    var gid by rememberSaveable { mutableStateOf("0") }

    Group(title = stringResource(R.string.text_field_titled_group)) {
        Column(Modifier.padding(vertical = InputCardVerticalPadding)) {
            TextField(
                value = name,
                onValueChange = { name = it },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                dark = dark,
                colors = colors,
                title = stringResource(R.string.text_field_titled_name),
                placeholder = dashPlaceholder,
            )
            Divider()
            TextField(
                value = templateId,
                onValueChange = { templateId = it },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                dark = dark,
                colors = colors,
                title = stringResource(R.string.text_field_titled_template_id),
                placeholder = dashPlaceholder,
            )
            RowZoomDeferredContent(Modifier.heightIn(min = CouiTextFieldDefaults.minHeight * 2)) {
                Column {
                    Divider()
                    TextField(
                        value = author,
                        onValueChange = { author = it },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        dark = dark,
                        colors = colors,
                        title = stringResource(R.string.text_field_titled_author),
                        placeholder = dashPlaceholder,
                    )
                    Divider()
                    TextField(
                        value = description,
                        onValueChange = { description = it },
                        minLines = 1,
                        maxLines = 3,
                        dark = dark,
                        colors = colors,
                        title = stringResource(R.string.text_field_titled_description),
                        placeholder = dashPlaceholder,
                    )
                }
            }
        }
    }

    RowZoomDeferredContent(Modifier.heightIn(min = CouiTextFieldDefaults.minHeight * 2), frameOffset = 1) {
        Group {
            Column(Modifier.padding(vertical = InputCardVerticalPadding)) {
                TextField(
                    value = uid,
                    onValueChange = { uid = it },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next,
                    ),
                    dark = dark,
                    colors = colors,
                    title = stringResource(R.string.text_field_titled_uid),
                    placeholder = dashPlaceholder,
                )
                Divider()
                TextField(
                    value = gid,
                    onValueChange = { gid = it },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                    dark = dark,
                    colors = colors,
                    title = stringResource(R.string.text_field_titled_gid),
                    placeholder = dashPlaceholder,
                )
            }
        }
    }
}

@Composable
private fun ContactNameCard(dark: Boolean, colors: CouiTextFieldColors) {
    var expanded by rememberSaveable { mutableStateOf(true) }
    var fullName by rememberSaveable { mutableStateOf("") }
    var namePrefix by rememberSaveable { mutableStateOf("") }
    var familyName by rememberSaveable { mutableStateOf("") }
    var middleName by rememberSaveable { mutableStateOf("") }
    var givenName by rememberSaveable { mutableStateOf("") }
    var nameSuffix by rememberSaveable { mutableStateOf("") }

    fun toggleExpanded() {
        if (expanded) {
            fullName = listOf(namePrefix, familyName, middleName, givenName, nameSuffix)
                .filter { it.isNotBlank() }
                .joinToString(" ")
        } else if (fullName.isNotBlank() &&
            listOf(namePrefix, familyName, middleName, givenName, nameSuffix).all { it.isBlank() }
        ) {
            givenName = fullName
        }
        expanded = !expanded
    }

    val iconIndentSlot: @Composable () -> Unit = { Spacer(Modifier.size(CouiPageDefaults.iconSize)) }
    Group {
        Column(Modifier.padding(vertical = InputCardVerticalPadding)) {
            TextField(
                value = if (expanded) namePrefix else fullName,
                onValueChange = { if (expanded) namePrefix = it else fullName = it },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                dark = dark,
                colors = colors,
                placeholder = stringResource(
                    if (expanded) R.string.text_field_name_prefix else R.string.text_field_name,
                ),
                leading = {
                    Icon(
                        modifier = Modifier.size(CouiPageDefaults.iconSize),
                        imageVector = CouiIcons.Filled.UserCircle,
                        contentDescription = null,
                        tint = colors.text,
                    )
                },
                trailing = {
                    ExpandChevronButton(
                        expanded = expanded,
                        tint = colors.placeholder,
                        contentDescription = stringResource(
                            if (expanded) R.string.text_field_collapse_name
                            else R.string.text_field_expand_name,
                        ),
                        onClick = ::toggleExpanded,
                    )
                },
            )
            AnimatedVisibility(visible = expanded) {
                Column {
                    Divider(startIndent = CouiTextFieldDefaults.iconDividerIndent)
                    TextField(
                        value = familyName,
                        onValueChange = { familyName = it },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        dark = dark,
                        colors = colors,
                        placeholder = stringResource(R.string.text_field_name_family),
                        leading = iconIndentSlot,
                    )
                    Divider(startIndent = CouiTextFieldDefaults.iconDividerIndent)
                    TextField(
                        value = middleName,
                        onValueChange = { middleName = it },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        dark = dark,
                        colors = colors,
                        placeholder = stringResource(R.string.text_field_name_middle),
                        leading = iconIndentSlot,
                    )
                    Divider(startIndent = CouiTextFieldDefaults.iconDividerIndent)
                    TextField(
                        value = givenName,
                        onValueChange = { givenName = it },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        dark = dark,
                        colors = colors,
                        placeholder = stringResource(R.string.text_field_name_given),
                        leading = iconIndentSlot,
                    )
                    Divider(startIndent = CouiTextFieldDefaults.iconDividerIndent)
                    TextField(
                        value = nameSuffix,
                        onValueChange = { nameSuffix = it },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        dark = dark,
                        colors = colors,
                        placeholder = stringResource(R.string.text_field_name_suffix),
                        leading = iconIndentSlot,
                    )
                }
            }
        }
    }
}

@Composable
private fun ContactPhoneCard(dark: Boolean, colors: CouiTextFieldColors, deleteColor: Color) {
    val mobileLabel = stringResource(R.string.text_field_phone_mobile)
    val workLabel = stringResource(R.string.text_field_phone_work)
    val homeLabel = stringResource(R.string.text_field_phone_home)
    val mainLabel = stringResource(R.string.text_field_phone_main)
    val workFaxLabel = stringResource(R.string.text_field_phone_fax_work)
    val homeFaxLabel = stringResource(R.string.text_field_phone_fax_home)
    val pagerLabel = stringResource(R.string.text_field_phone_pager)
    val otherLabel = stringResource(R.string.text_field_phone_other)
    val customLabel = stringResource(R.string.text_field_phone_custom)
    val presetLabels = remember(
        mobileLabel, workLabel, homeLabel, mainLabel, workFaxLabel, homeFaxLabel, pagerLabel, otherLabel,
    ) {
        listOf(mobileLabel, workLabel, homeLabel, mainLabel, workFaxLabel, homeFaxLabel, pagerLabel, otherLabel)
    }

    var nextId by remember { mutableIntStateOf(1) }
    val rows = remember { mutableStateListOf(PhoneRow(id = 0, label = mobileLabel, number = "")) }
    val rowFocusRequesters = remember { mutableMapOf<Int, FocusRequester>() }
    var menuRowId by remember { mutableStateOf<Int?>(null) }
    var customDialogRowId by remember { mutableStateOf<Int?>(null) }
    val customDraft = rememberTextFieldState()
    val windowBackdrop = rememberCouiWindowBackdrop()
    val dialogMaterial = if (Build.VERSION.SDK_INT >= 33 && windowBackdrop != null) {
        CouiDialogDefaults.material(dark)
    } else {
        null
    }

    fun updateNumber(rowId: Int, nextNumber: String) {
        val index = rows.indexOfFirst { it.id == rowId }
        if (index < 0) return
        rows[index] = rows[index].copy(number = nextNumber)
        if (nextNumber.isNotEmpty() && rows.none { it.number.isEmpty() } && rows.size < 4) {
            val defaultLabel = presetLabels[rows.size % presetLabels.size]
            rows.add(PhoneRow(id = nextId++, label = defaultLabel, number = ""))
        } else if (nextNumber.isEmpty() && rows.count { it.number.isEmpty() } > 1) {
            val extraEmptyIndex = rows.indexOfLast { it.number.isEmpty() && it.id != rowId }
            if (extraEmptyIndex >= 0) {
                val removed = rows.removeAt(extraEmptyIndex)
                rowFocusRequesters.remove(removed.id)
            }
        }
    }

    fun deleteOrClear(rowId: Int) {
        val index = rows.indexOfFirst { it.id == rowId }
        if (index < 0) return
        if (rows.size == 1) {
            rows[0] = rows[0].copy(number = "")
        } else {
            if (menuRowId == rowId) menuRowId = null
            val removed = rows.removeAt(index)
            rowFocusRequesters.remove(removed.id)
        }
    }

    Group {
        Column(Modifier.padding(vertical = InputCardVerticalPadding)) {
            rows.forEachIndexed { index, row ->
                key(row.id) {
                    val focusRequester = remember(row.id) {
                        rowFocusRequesters.getOrPut(row.id) { FocusRequester() }
                    }
                    val menuAnchor = rememberCouiMenuAnchor(CouiPageDefaults.horizontalMargin)
                    val menuExpanded = menuRowId == row.id

                    if (index > 0) {
                        Divider(startIndent = CouiTextFieldDefaults.iconDividerIndent)
                    }
                    TextField(
                        modifier = Modifier.focusRequester(focusRequester),
                        value = row.number,
                        onValueChange = { updateNumber(row.id, it) },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Next,
                        ),
                        dark = dark,
                        colors = colors,
                        placeholder = stringResource(R.string.text_field_phone),
                        leading = {
                            if (index == 0) {
                                Icon(
                                    modifier = Modifier.size(CouiPageDefaults.iconSize),
                                    imageVector = CouiIcons.Filled.Call,
                                    contentDescription = null,
                                    tint = colors.text,
                                )
                            } else {
                                Spacer(Modifier.size(CouiPageDefaults.iconSize))
                            }
                        },
                        prefix = {
                            Box {
                                TextFieldSelector(
                                    text = row.label,
                                    expanded = menuExpanded,
                                    onClick = { menuRowId = row.id },
                                    dark = dark,
                                    colors = colors,
                                )
                                val isCustom = row.label !in presetLabels
                                val items = buildList {
                                    presetLabels.forEach { preset ->
                                        add(CouiMenuItem(value = preset, text = preset, selected = row.label == preset))
                                    }
                                    // 对应联系人 LabeledEditorView.p()：未设自定义时末项为「自定义」，设置后原地替换为当前自定义文案。
                                    add(
                                        CouiMenuItem(
                                            value = "",
                                            text = if (isCustom) row.label else customLabel,
                                            selected = isCustom,
                                        ),
                                    )
                                }
                                Menu(
                                    expanded = menuExpanded,
                                    onDismissRequest = { if (menuRowId == row.id) menuRowId = null },
                                    items = items,
                                    onItemClick = { item ->
                                        menuRowId = null
                                        if (item.value.isEmpty()) {
                                            val initial = if (isCustom) row.label else ""
                                            customDraft.edit {
                                                replace(0, length, initial)
                                                selection = TextRange(initial.length)
                                            }
                                            customDialogRowId = row.id
                                        } else {
                                            val target = rows.indexOfFirst { it.id == row.id }
                                            if (target >= 0) rows[target] = rows[target].copy(label = item.value)
                                            focusRequester.requestFocus()
                                        }
                                    },
                                    anchor = menuAnchor,
                                )
                            }
                        },
                        trailing = {
                            if (row.number.isNotEmpty()) {
                                DeleteRowButton(
                                    dark = dark,
                                    circleColor = deleteColor,
                                    contentDescription = stringResource(
                                        if (rows.size == 1) R.string.text_field_clear
                                        else R.string.text_field_delete_row,
                                    ),
                                    onClick = { deleteOrClear(row.id) },
                                )
                            }
                        },
                    )
                }
            }
        }
    }

    val draftText = customDraft.text.toString().trim()
    InputDialog(
        state = customDraft,
        onDismissRequest = { customDialogRowId = null },
        confirmAction = CouiDialogAction(
            text = stringResource(R.string.dialog_confirm),
            onClick = {
                val targetId = customDialogRowId
                if (targetId != null && draftText.isNotEmpty()) {
                    val target = rows.indexOfFirst { it.id == targetId }
                    if (target >= 0) {
                        rows[target] = rows[target].copy(label = draftText)
                        rowFocusRequesters[targetId]?.requestFocus()
                    }
                }
                customDialogRowId = null
            },
            enabled = draftText.isNotEmpty(),
        ),
        dismissAction = CouiDialogAction(
            text = stringResource(R.string.dialog_cancel),
            onClick = { customDialogRowId = null },
        ),
        dark = dark,
        clearContentDescription = stringResource(R.string.dialog_input_clear),
        title = stringResource(R.string.text_field_custom_label_title),
        placeholder = stringResource(R.string.text_field_custom_label_hint),
        material = dialogMaterial,
        backdrop = windowBackdrop,
        visible = customDialogRowId != null,
    )
}

/** 交互式演示 Compose KeyboardOptions 全部 KeyboardType、ImeAction 与 KeyboardCapitalization。 */
@Composable
private fun KeyboardOptionsCard(dark: Boolean, colors: CouiTextFieldColors) {
    val focus = LocalFocusManager.current
    var keyboardTypeIndex by rememberSaveable { mutableIntStateOf(0) }
    var keyboardTypeValue by rememberSaveable { mutableStateOf("") }
    var keyboardTypeMenuOpen by remember { mutableStateOf(false) }
    var keyboardTypeFocusTick by remember { mutableIntStateOf(0) }
    val keyboardTypeRequester = remember { FocusRequester() }
    val keyboardTypeAnchor = rememberCouiMenuAnchor(CouiPageDefaults.horizontalMargin)

    var imeActionIndex by rememberSaveable { mutableIntStateOf(1) }
    var imeActionValue by rememberSaveable { mutableStateOf("") }
    var imeActionMenuOpen by remember { mutableStateOf(false) }
    var imeActionFocusTick by remember { mutableIntStateOf(0) }
    var triggeredImeAction by remember { mutableStateOf<String?>(null) }
    val imeActionRequester = remember { FocusRequester() }
    val imeActionAnchor = rememberCouiMenuAnchor(CouiPageDefaults.horizontalMargin)

    var capitalizationIndex by rememberSaveable { mutableIntStateOf(2) }
    var capitalizationValue by rememberSaveable { mutableStateOf("") }
    var capitalizationMenuOpen by remember { mutableStateOf(false) }
    var capitalizationFocusTick by remember { mutableIntStateOf(0) }
    val capitalizationRequester = remember { FocusRequester() }
    val capitalizationAnchor = rememberCouiMenuAnchor(CouiPageDefaults.horizontalMargin)

    // 切换 KeyboardOptions 后等待重组完成再重获焦点，确保系统输入法刷新 EditorInfo。
    if (keyboardTypeFocusTick > 0) {
        LaunchedEffect(keyboardTypeFocusTick) {
            focus.clearFocus()
            withFrameNanos { }
            keyboardTypeRequester.requestFocus()
        }
    }
    if (imeActionFocusTick > 0) {
        LaunchedEffect(imeActionFocusTick) {
            focus.clearFocus()
            withFrameNanos { }
            imeActionRequester.requestFocus()
        }
    }
    if (capitalizationFocusTick > 0) {
        LaunchedEffect(capitalizationFocusTick) {
            focus.clearFocus()
            withFrameNanos { }
            capitalizationRequester.requestFocus()
        }
    }

    val selectedType = DemoKeyboardTypes[keyboardTypeIndex]
    val selectedAction = DemoImeActions[imeActionIndex]
    val selectedCapitalization = DemoCapitalizations[capitalizationIndex]

    Group(
        title = stringResource(R.string.text_field_keyboard_options),
        footer = triggeredImeAction?.let { stringResource(R.string.text_field_ime_action_triggered, it) },
    ) {
        Column(Modifier.padding(vertical = InputCardVerticalPadding)) {
            TextField(
                modifier = Modifier.focusRequester(keyboardTypeRequester),
                value = keyboardTypeValue,
                onValueChange = { keyboardTypeValue = it },
                keyboardOptions = KeyboardOptions(
                    keyboardType = selectedType.type,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                dark = dark,
                colors = colors,
                placeholder = stringResource(R.string.text_field_keyboard_type_hint),
                prefix = {
                    Box {
                        TextFieldSelector(
                            text = selectedType.label,
                            expanded = keyboardTypeMenuOpen,
                            onClick = { keyboardTypeMenuOpen = true },
                            dark = dark,
                            colors = colors,
                        )
                        Menu(
                            modifier = Modifier.heightIn(max = 320.dp),
                            expanded = keyboardTypeMenuOpen,
                            onDismissRequest = { keyboardTypeMenuOpen = false },
                            items = DemoKeyboardTypes.mapIndexed { index, option ->
                                CouiMenuItem(
                                    value = index,
                                    text = option.label,
                                    selected = index == keyboardTypeIndex,
                                    dividerBefore = option.dividerBefore,
                                )
                            },
                            onItemClick = { item ->
                                keyboardTypeIndex = item.value
                                keyboardTypeMenuOpen = false
                                keyboardTypeFocusTick++
                            },
                            anchor = keyboardTypeAnchor,
                        )
                    }
                },
            )
            Divider()
            TextField(
                modifier = Modifier.focusRequester(imeActionRequester),
                value = imeActionValue,
                onValueChange = { imeActionValue = it },
                keyboardOptions = KeyboardOptions(imeAction = selectedAction.action),
                keyboardActions = KeyboardActions(
                    onDone = {
                        triggeredImeAction = "Done"
                        focus.clearFocus()
                    },
                    onGo = {
                        triggeredImeAction = "Go"
                        focus.clearFocus()
                    },
                    onSearch = {
                        triggeredImeAction = "Search"
                        focus.clearFocus()
                    },
                    onSend = {
                        triggeredImeAction = "Send"
                        focus.clearFocus()
                    },
                    onNext = { triggeredImeAction = "Next" },
                    onPrevious = { triggeredImeAction = "Previous" },
                ),
                dark = dark,
                colors = colors,
                placeholder = stringResource(R.string.text_field_ime_action_hint),
                prefix = {
                    Box {
                        TextFieldSelector(
                            text = selectedAction.label,
                            expanded = imeActionMenuOpen,
                            onClick = { imeActionMenuOpen = true },
                            dark = dark,
                            colors = colors,
                        )
                        Menu(
                            expanded = imeActionMenuOpen,
                            onDismissRequest = { imeActionMenuOpen = false },
                            items = DemoImeActions.mapIndexed { index, option ->
                                CouiMenuItem(
                                    value = index,
                                    text = option.label,
                                    selected = index == imeActionIndex,
                                )
                            },
                            onItemClick = { item ->
                                imeActionIndex = item.value
                                imeActionMenuOpen = false
                                imeActionFocusTick++
                            },
                            anchor = imeActionAnchor,
                        )
                    }
                },
            )
            Divider()
            TextField(
                modifier = Modifier.focusRequester(capitalizationRequester),
                value = capitalizationValue,
                onValueChange = { capitalizationValue = it },
                keyboardOptions = KeyboardOptions(
                    capitalization = selectedCapitalization.capitalization,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                dark = dark,
                colors = colors,
                placeholder = stringResource(R.string.text_field_capitalization_hint),
                prefix = {
                    Box {
                        TextFieldSelector(
                            text = selectedCapitalization.label,
                            expanded = capitalizationMenuOpen,
                            onClick = { capitalizationMenuOpen = true },
                            dark = dark,
                            colors = colors,
                        )
                        Menu(
                            expanded = capitalizationMenuOpen,
                            onDismissRequest = { capitalizationMenuOpen = false },
                            items = DemoCapitalizations.mapIndexed { index, option ->
                                CouiMenuItem(
                                    value = index,
                                    text = option.label,
                                    selected = index == capitalizationIndex,
                                )
                            },
                            onItemClick = { item ->
                                capitalizationIndex = item.value
                                capitalizationMenuOpen = false
                                capitalizationFocusTick++
                            },
                            anchor = capitalizationAnchor,
                        )
                    }
                },
            )
        }
    }
}

/** 对应联系人 `coui_line_arrow` 的 350ms 沿 X 轴路径翻转动画；右缘与分隔线 16dp 对齐且无背景遮罩。 */
@Composable
private fun ExpandChevronButton(
    expanded: Boolean,
    tint: Color,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val progress by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = tween(350, easing = ExpandChevronEasing),
        label = "contactNameExpandChevron",
    )
    Box(
        modifier = Modifier
            .size(width = 24.dp, height = 44.dp)
            .clickable(source, indication = null, role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.CenterEnd,
    ) {
        Canvas(Modifier.size(16.dp, 24.dp)) {
            val sx = size.width / 16f
            val sy = size.height / 24f
            val leftY = lerp(8.5f, 15.54f, progress) * sy
            val midY = lerp(15.03f, 9.0f, progress) * sy
            val rightY = lerp(8.5f, 15.54f, progress) * sy
            val path = Path().apply {
                moveTo(2.47f * sx, leftY)
                lineTo(9.0f * sx, midY)
                lineTo(15.53f * sx, rightY)
            }
            drawPath(
                path = path,
                color = tint,
                style = Stroke(width = 1.333.dp.toPx(), cap = StrokeCap.Butt, join = StrokeJoin.Round),
            )
        }
    }
}

@Composable
private fun UnderlinedTextFieldTab(dark: Boolean) {
    val focus = LocalFocusManager.current
    val baseColors = CouiTextFieldDefaults.underlinedColors(dark)
    var ipAddress by rememberSaveable { mutableStateOf("192.168.1.128") }
    var gateway by rememberSaveable { mutableStateOf("192.168.1.1") }
    var dns by rememberSaveable { mutableStateOf("8.8.8.8") }
    var basicText by rememberSaveable { mutableStateOf("") }
    var leadingText by rememberSaveable { mutableStateOf("COUI-Kit") }
    val counterState = rememberTextFieldState(initialText = "Find X8")
    var password by remember { mutableStateOf("coui123456") }
    var passwordVisible by remember { mutableStateOf(false) }
    var multiLineText by rememberSaveable { mutableStateOf("ColorOS 17\nCOUI-Kit") }
    val maxLength = 20
    val overLimit = counterState.text.length > maxLength
    val multiLineMaxLength = 100
    val multiLineOverLimit = multiLineText.length > multiLineMaxLength

    Column(Modifier.fillMaxWidth()) {
        Group(title = stringResource(R.string.text_field_underlined_titled_group)) {
            Column(Modifier.padding(top = InputCardVerticalPadding, bottom = 8.dp)) {
                UnderlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = ipAddress,
                    onValueChange = { ipAddress = it },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    dark = dark,
                    colors = baseColors,
                    title = stringResource(R.string.text_field_underlined_ip),
                    placeholder = stringResource(R.string.text_field_underlined_ip_hint),
                )
                UnderlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = gateway,
                    onValueChange = { gateway = it },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    dark = dark,
                    colors = baseColors,
                    title = stringResource(R.string.text_field_underlined_gateway),
                    placeholder = stringResource(R.string.text_field_underlined_gateway_hint),
                )
                UnderlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = dns,
                    onValueChange = { dns = it },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                    dark = dark,
                    colors = baseColors,
                    title = stringResource(R.string.text_field_underlined_dns),
                    placeholder = stringResource(R.string.text_field_underlined_dns_hint),
                )
            }
        }

        Group(title = stringResource(R.string.text_field_underlined)) {
            Column(Modifier.padding(top = InputCardVerticalPadding, bottom = 8.dp)) {
                UnderlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = basicText,
                    onValueChange = { basicText = it },
                    clearable = false,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    dark = dark,
                    colors = baseColors,
                    placeholder = stringResource(R.string.text_field_underlined_basic_hint),
                )
                UnderlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = leadingText,
                    onValueChange = { leadingText = it },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    dark = dark,
                    colors = baseColors,
                    placeholder = stringResource(R.string.text_field_underlined_clearable_hint),
                    leading = {
                        Icon(
                            modifier = Modifier.size(CouiPageDefaults.iconSize),
                            imageVector = CouiIcons.Filled.UserCircle,
                            contentDescription = null,
                            tint = baseColors.text,
                        )
                    },
                )
                UnderlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    state = counterState,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    dark = dark,
                    colors = baseColors,
                    placeholder = stringResource(R.string.text_field_underlined_hint),
                    counter = stringResource(R.string.dialog_input_counter, counterState.text.length, maxLength),
                    counterIsError = overLimit,
                )
                UnderlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = password,
                    onValueChange = { password = it },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                    visualTransformation = if (passwordVisible) VisualTransformation.None
                    else PasswordVisualTransformation(),
                    dark = dark,
                    colors = baseColors,
                    placeholder = stringResource(R.string.text_field_underlined_password_hint),
                    trailing = {
                        PasswordVisibilityButton(
                            visible = passwordVisible,
                            dark = dark,
                            tint = baseColors.placeholder,
                            onToggle = { passwordVisible = !passwordVisible },
                        )
                    },
                )
                UnderlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = multiLineText,
                    onValueChange = { multiLineText = it },
                    minLines = 2,
                    maxLines = 4,
                    dark = dark,
                    colors = baseColors,
                    placeholder = stringResource(R.string.text_field_underlined_multiline_hint),
                    counter = stringResource(R.string.dialog_input_counter, multiLineText.length, multiLineMaxLength),
                    counterIsError = multiLineOverLimit,
                )
                UnderlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = stringResource(R.string.text_field_underlined_readonly_value),
                    onValueChange = {},
                    readOnly = true,
                    dark = dark,
                    colors = baseColors,
                )
                UnderlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = stringResource(R.string.text_field_underlined_disabled_value),
                    onValueChange = {},
                    enabled = false,
                    dark = dark,
                    colors = baseColors,
                )
            }
        }
    }
}

@Composable
private fun PasswordVisibilityButton(
    visible: Boolean,
    dark: Boolean,
    tint: Color,
    onToggle: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(width = 24.dp, height = 44.dp)
            .clickable(source, indication = null, role = Role.Button, onClick = onToggle),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .couiButtonFeedback(dark, source),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                modifier = Modifier.size(20.dp),
                imageVector = if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                contentDescription = stringResource(
                    if (visible) R.string.text_field_password_hide else R.string.text_field_password_show,
                ),
                tint = tint,
            )
        }
    }
}

/** 对应联系人 `pb_ic_editor_delete`（24dp 槽内 18dp 红底白横杠图标，按压遮罩仅覆盖 24dp 图标）。 */
@Composable
private fun DeleteRowButton(
    dark: Boolean,
    circleColor: Color,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(width = 24.dp, height = 44.dp)
            .clickable(source, indication = null, role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .couiButtonFeedback(dark, source),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(24.dp)) {
                drawCircle(color = circleColor, radius = 9.dp.toPx())
                val cy = size.height / 2f
                drawLine(
                    color = Color.White,
                    start = Offset(8.dp.toPx(), cy),
                    end = Offset(16.dp.toPx(), cy),
                    strokeWidth = 1.33.dp.toPx(),
                    cap = StrokeCap.Butt,
                )
            }
        }
    }
}
