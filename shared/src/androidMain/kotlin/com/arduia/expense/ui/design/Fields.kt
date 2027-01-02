package com.arduia.expense.ui.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arduia.expense.shared.R
import com.arduia.expense.ui.theme.ProExpenseTheme

/**
 * The user's name. [locked], it is only shown, and the pencil opens it for typing in the same place: a name that
 * came with the Google account is not changed by accident (REQ-MORE-3 R2, REQ-ONB-2 R6a).
 */
@Composable
fun ProfileNameField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    locked: Boolean = false,
    /** Null while the name may not be opened, so there is no pencil. */
    onUnlock: (() -> Unit)? = {},
    /** Shown because the user asked to edit: ready to type, with the cursor at the end. */
    startsEditing: Boolean = false,
    onDone: (() -> Unit)? = null,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    var field by remember { mutableStateOf(TextFieldValue(value, TextRange(if (startsEditing) value.length else 0))) }
    var isUnlocking by remember { mutableStateOf(startsEditing) }
    if (locked) {
        LockedName(
            value = value,
            placeholder = placeholder,
            onEdit =
                onUnlock?.let {
                    {
                        field = TextFieldValue(value, TextRange(value.length))
                        isUnlocking = true
                        it()
                    }
                },
            modifier = modifier,
        )
        return
    }
    LaunchedEffect(isUnlocking) {
        if (isUnlocking) {
            focusRequester.requestFocus()
            keyboard?.show()
            isUnlocking = false
        }
    }
    val colors = ProExpenseTheme.colors
    val typography = ProExpenseTheme.typography
    BasicTextField(
        // The text always comes from the caller, which may refuse a letter; only the cursor is kept here.
        value = field.copy(text = value),
        onValueChange = {
            field = it
            if (it.text != value) onValueChange(it.text)
        },
        modifier = modifier.fillMaxWidth().focusRequester(focusRequester),
        textStyle = typography.bodyMedium.copy(color = colors.onSurface),
        cursorBrush = SolidColor(colors.primary),
        singleLine = true,
        keyboardOptions = if (onDone == null) KeyboardOptions.Default else KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = onDone?.let { { it() } }),
        decorationBox = { inner ->
            // Drawn inside the field, so a tap anywhere in the box starts typing.
            NameBox(border = colors.primary, fill = colors.surface, icon = colors.primary) {
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(text = placeholder, style = typography.body, color = colors.muted)
                    }
                    inner()
                }
            }
        },
    )
}

@Composable
private fun LockedName(
    value: String,
    placeholder: String,
    onEdit: (() -> Unit)?,
    modifier: Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    NameBox(border = colors.line, fill = colors.paperAlt, icon = colors.muted, modifier = modifier) {
        Text(
            text = value.ifEmpty { placeholder },
            style = ProExpenseTheme.typography.run { if (value.isEmpty()) body else bodyMedium },
            color = if (value.isEmpty()) colors.muted else colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (onEdit != null) {
            ProIcon(
                glyph = ProIconGlyph.Edit,
                contentDescription = stringResource(R.string.profile_name_edit),
                tint = colors.primaryText,
                size = dimens.iconFact,
                modifier =
                    Modifier
                        .testTag("profile-name-edit")
                        .proOverflowTarget()
                        .clip(CircleShape)
                        .proCircularRippleClickable(onClick = onEdit, role = Role.Button)
                        .wrapContentSize(),
            )
        }
    }
}

@Composable
private fun NameBox(
    border: Color,
    fill: Color,
    icon: Color,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    val shape = ProExpenseTheme.shapes.searchField
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space8),
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                .border(BorderStroke(1.dp, border), shape)
                .background(fill)
                .padding(horizontal = dimens.space14, vertical = dimens.space12),
    ) {
        ProIcon(glyph = ProIconGlyph.User, contentDescription = null, tint = icon, size = dimens.iconNav)
        content()
    }
}

/** With [error] the border says that something is wrong; the words for it stand below, from the caller. */
@Composable
fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    imeAction: ImeAction = ImeAction.Done,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.searchField
    var isVisible by remember { mutableStateOf(false) }
    var isFocused by remember { mutableStateOf(false) }
    val border =
        when {
            isError -> colors.danger
            isFocused -> colors.primary
            else -> colors.lineStrong
        }

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth().onFocusChanged { isFocused = it.isFocused },
        textStyle = typography.fieldValue.copy(color = colors.onSurface),
        cursorBrush = SolidColor(colors.primary),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction),
        keyboardActions = keyboardActions,
        visualTransformation = if (isVisible) VisualTransformation.None else PasswordVisualTransformation(),
        decorationBox = { inner ->
            // Drawn inside the field, so a tap anywhere in the box starts typing.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(dimens.space10),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = dimens.buttonLg.height)
                        .clip(shape)
                        .background(colors.surface)
                        .border(BorderStroke(dimens.buttonBorderWidth, border), shape)
                        .padding(horizontal = dimens.space14),
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(text = placeholder, style = typography.body, color = colors.muted)
                    }
                    inner()
                }
                PasswordEye(isVisible, onClick = { isVisible = !isVisible })
            }
        },
    )
}

@Composable
private fun PasswordEye(
    isVisible: Boolean,
    onClick: () -> Unit,
) {
    ProIcon(
        glyph = if (isVisible) ProIconGlyph.EyeOff else ProIconGlyph.Eye,
        contentDescription = stringResource(if (isVisible) R.string.password_hide else R.string.password_show),
        tint = ProExpenseTheme.colors.muted,
        size = ProExpenseTheme.dimensions.iconFact,
        modifier =
            Modifier
                .proOverflowTarget()
                .clip(CircleShape)
                .proCircularRippleClickable(onClick = onClick, role = Role.Button)
                .wrapContentSize(),
    )
}

@Composable
private fun Modifier.searchFieldBox(borderColor: Color): Modifier {
    val dimens = ProExpenseTheme.dimensions
    val shape = ProExpenseTheme.shapes.searchField
    return fillMaxWidth()
        .clip(shape)
        .border(BorderStroke(1.dp, borderColor), shape)
        .background(ProExpenseTheme.colors.surface)
        .heightIn(min = dimens.touchTargetMin - dimens.space4)
        .padding(horizontal = dimens.space14, vertical = dimens.space12)
}

// The box and the clear target are inside the field: a tap anywhere starts typing.
@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    /** Runs on the keyboard's search key; the keyboard then closes. */
    onSearch: (() -> Unit)? = null,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val borderColor = if (active) colors.primary else colors.line
    var typed by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    // Text set from outside (a recent search) is typed on from its end, not from its start.
    val field = if (typed.text == value) typed else TextFieldValue(value, TextRange(value.length))

    BasicTextField(
        value = field,
        onValueChange = {
            typed = it
            if (it.text != value) onValueChange(it.text)
        },
        modifier = modifier.fillMaxWidth(),
        textStyle = typography.searchField.copy(color = colors.onSurface),
        cursorBrush = SolidColor(colors.primary),
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = if (onSearch == null) ImeAction.Default else ImeAction.Search),
        keyboardActions =
            KeyboardActions(
                onSearch = {
                    onSearch?.invoke()
                    defaultKeyboardAction(ImeAction.Done)
                },
            ),
        decorationBox = { inner ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(dimens.space10),
                modifier = Modifier.searchFieldBox(borderColor),
            ) {
                ProIcon(
                    glyph = ProIconGlyph.Search,
                    contentDescription = null,
                    tint = colors.muted,
                    size = dimens.iconInline,
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = typography.searchField,
                            color = colors.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    inner()
                }
                if (value.isNotEmpty()) {
                    ProIcon(
                        glyph = ProIconGlyph.Close,
                        contentDescription = "Clear",
                        tint = colors.muted,
                        size = dimens.iconClear,
                        modifier =
                            Modifier
                                .proOverflowTarget()
                                .clip(CircleShape)
                                .proCircularRippleClickable(onClick = { onValueChange("") }, role = Role.Button)
                                .wrapContentSize(),
                    )
                }
            }
        },
    )
}

@Composable
fun SearchFieldShell(
    query: String,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search notes, amount, category…",
    onClick: () -> Unit = {},
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val interactionSource = remember { MutableInteractionSource() }
    val shellShape = ProExpenseTheme.shapes.searchField

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shellShape)
                .border(BorderStroke(1.dp, colors.line), shellShape)
                .background(colors.surface)
                .proClickable(
                    onClick = onClick,
                    shape = shellShape,
                    interactionSource = interactionSource,
                ).padding(horizontal = dimens.space14, vertical = dimens.space12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space10),
    ) {
        ProIcon(
            glyph = ProIconGlyph.Search,
            contentDescription = null,
            tint = colors.muted,
            size = dimens.iconInline,
        )
        Text(
            text = query.ifEmpty { placeholder },
            style = typography.searchField,
            color = if (query.isEmpty()) colors.muted else colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (query.isNotEmpty()) {
            ProIcon(
                glyph = ProIconGlyph.Close,
                contentDescription = "Clear",
                tint = colors.muted,
                size = dimens.iconClear,
                modifier = Modifier.proIconClickable(onClick = onClear),
            )
        }
    }
}

@Composable
fun FilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Transparent,
    minHeight: Dp = 0.dp,
    selectedColor: Color = ProExpenseTheme.colors.onSurface,
    selectedContentColor: Color = ProExpenseTheme.colors.paper,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val interactionSource = remember { MutableInteractionSource() }
    val chipShape = ProExpenseTheme.shapes.chip
    val background = if (selected) selectedColor else containerColor
    val contentColor = if (selected) selectedContentColor else colors.onSurfaceVariant
    val borderColor = if (selected) selectedColor else colors.lineStrong
    val textStyle = if (selected) typography.chipLabelSelected else typography.chipLabel

    Text(
        text = label,
        style = textStyle,
        color = contentColor,
        modifier =
            modifier
                .proPressScale(interactionSource)
                .clip(chipShape)
                .background(background)
                .border(BorderStroke(1.dp, borderColor), chipShape)
                .proSelectableClickable(selected = selected, onClick = onClick, interactionSource = interactionSource)
                .heightIn(min = minHeight)
                .wrapContentHeight()
                .padding(horizontal = dimens.space12, vertical = dimens.space6),
    )
}

@Composable
fun ProFilterChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilterChip(
        label = label,
        selected = active,
        onClick = onClick,
        modifier = modifier,
    )
}
