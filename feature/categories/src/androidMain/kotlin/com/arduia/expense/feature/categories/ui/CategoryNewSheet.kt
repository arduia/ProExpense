package com.arduia.expense.feature.categories.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.domain.RecordType
import com.arduia.expense.feature.categories.R
import com.arduia.expense.feature.categories.ui.preview.CATEGORY_NAME_MAX
import com.arduia.expense.feature.categories.ui.preview.CategoryNewFormState
import com.arduia.expense.feature.categories.ui.preview.categoryColorOptions
import com.arduia.expense.feature.categories.ui.preview.previewCategoryList
import com.arduia.expense.feature.categories.ui.preview.previewCategoryNewDuplicate
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.SegmentedToggle
import com.arduia.expense.ui.design.categoryIcon
import com.arduia.expense.ui.design.horizontalFadingEdge
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.design.rememberAutoFocusRequester
import com.arduia.expense.ui.design.verticalFadingEdge
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

private val categoryTypeOptions = listOf(RecordType.EXPENSE, RecordType.INCOME)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryNewSheetContent(
    form: CategoryNewFormState,
    onNameChange: (String) -> Unit,
    onIconSelected: (String) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
    confirmLabel: String = stringResource(R.string.categories_add),
    onTypeSelected: (RecordType) -> Unit = {},
    onColorSelected: (String) -> Unit = {},
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val borderColor = if (form.duplicate) colors.danger else colors.lineStrong
    val nameFocusRequester = rememberAutoFocusRequester()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        SegmentedToggle(
            options =
                listOf(
                    stringResource(R.string.categories_type_expense),
                    stringResource(R.string.categories_type_income),
                ),
            selectedIndex = categoryTypeOptions.indexOf(form.type).coerceAtLeast(0),
            onSelected = { index -> onTypeSelected(categoryTypeOptions[index]) },
        )

        BasicTextField(
            value = form.name,
            onValueChange = { onNameChange(it.take(CATEGORY_NAME_MAX)) },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(ProExpenseTheme.shapes.searchField)
                    .border(BorderStroke(1.dp, borderColor), ProExpenseTheme.shapes.searchField)
                    .background(colors.surface)
                    .padding(horizontal = dimens.space14, vertical = dimens.space14)
                    .focusRequester(nameFocusRequester),
            textStyle = typography.body.copy(color = colors.onSurface),
            cursorBrush = SolidColor(colors.primary),
            singleLine = true,
            decorationBox = { inner ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (form.name.isEmpty()) {
                            Text(
                                text = stringResource(R.string.categories_name_placeholder),
                                style = typography.body,
                                color = colors.muted,
                            )
                        }
                        inner()
                    }
                    Text(
                        text =
                            stringResource(
                                R.string.categories_name_counter,
                                form.name.length,
                                CATEGORY_NAME_MAX,
                            ),
                        style = typography.caption,
                        color = if (form.duplicate) colors.danger else colors.onSurfaceMuted,
                        modifier = Modifier.padding(start = dimens.space8),
                    )
                }
            },
        )

        if (form.duplicate) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(dimens.space6),
            ) {
                ProIcon(
                    glyph = ProIconGlyph.Close,
                    contentDescription = null,
                    tint = colors.danger,
                    size = dimens.iconClear,
                )
                Text(
                    text = stringResource(R.string.categories_duplicate_error),
                    style = typography.caption,
                    color = colors.danger,
                )
            }
        }

        // The only flexible section — type/name (above) and colors/Add (below) stay fixed in
        // place. weight(fill = false) caps this at whatever room the sheet's max-height budget
        // leaves after those fixed sections, but never forces it taller than the icon grid's own
        // content; verticalScroll lets the remaining icons scroll into view instead of the fixed
        // sections getting pushed off-screen when the keyboard is up and room is short.
        val iconScrollState = rememberScrollState()
        Column(
            modifier =
                Modifier
                    .weight(1f, fill = false)
                    .verticalFadingEdge(iconScrollState)
                    .verticalScroll(iconScrollState),
            verticalArrangement = Arrangement.spacedBy(dimens.space8),
        ) {
            Text(
                text = stringResource(R.string.categories_icon_label),
                style = typography.bodyMedium,
                color = colors.onSurfaceMuted,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(dimens.space10),
                verticalArrangement = Arrangement.spacedBy(dimens.space10),
            ) {
                form.iconOptions.forEach { iconId ->
                    CategoryIconTile(
                        iconId = iconId,
                        selected = iconId == form.selectedIconId,
                        selectedColorId = form.selectedColorId,
                        onClick = { onIconSelected(iconId) },
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(dimens.space8)) {
            Text(
                text = stringResource(R.string.categories_color_label),
                style = typography.bodyMedium,
                color = colors.onSurfaceMuted,
            )
            val swatchScroll = rememberScrollState()
            Row(
                modifier = Modifier.horizontalFadingEdge(swatchScroll).horizontalScroll(swatchScroll),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(dimens.space10),
            ) {
                categoryColorOptions.forEach { colorId ->
                    CategoryColorSwatch(
                        colorId = colorId,
                        selected = colorId == form.selectedColorId,
                        onClick = { onColorSelected(colorId) },
                    )
                }
            }
        }

        ProButton(
            text = confirmLabel,
            onClick = onAdd,
            variant = ProButtonVariant.Primary,
            size = ProButtonSize.Lg,
            fillMaxWidth = true,
            enabled = form.canAdd,
            modifier = Modifier.padding(top = dimens.space4),
        )
    }
}

@Composable
private fun CategoryIconTile(
    iconId: String,
    selected: Boolean,
    selectedColorId: String,
    onClick: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val shape = ProExpenseTheme.shapes.tile
    val category = colors.category(selectedColorId)
    val background = if (selected) category.tint else colors.paperAlt
    val iconTint = if (selected) category.accent else colors.onSurfaceMuted
    // A muted swatch (e.g. the default "other" gray) can share its tint with the tile's own
    // unselected background — the selection ring must stay a fixed high-contrast color
    // regardless of which live category color is previewed (same rule as CategoryColorSwatch).
    val border = if (selected) colors.onSurface else colors.lineStrong
    val borderWidth = if (selected) 2.dp else 1.dp
    val iconLabel = stringResource(R.string.categories_icon_label)

    Box(
        modifier =
            Modifier
                .size(dimens.space44)
                .clip(shape)
                .border(BorderStroke(borderWidth, border), shape)
                .background(background)
                .proClickable(onClick = onClick, shape = shape)
                .semantics {
                    contentDescription = optionLabel(iconId, iconLabel)
                    this.selected = selected
                },
        contentAlignment = Alignment.Center,
    ) {
        ProIcon(
            glyph = categoryIcon(iconId),
            contentDescription = null,
            tint = iconTint,
            size = dimens.iconNav,
        )
    }
}

@Composable
private fun CategoryColorSwatch(
    colorId: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val swatch = colors.category(colorId).accent
    val colorLabel = stringResource(R.string.categories_color_label)

    Box(
        modifier =
            Modifier
                .size(dimens.space32)
                .clip(CircleShape)
                .background(swatch)
                .then(
                    if (selected) {
                        Modifier.border(BorderStroke(2.dp, colors.onSurface), CircleShape)
                    } else {
                        Modifier
                    },
                ).proClickable(onClick = onClick, shape = CircleShape)
                .semantics {
                    contentDescription = optionLabel(colorId, colorLabel)
                    this.selected = selected
                },
    )
}

// Catalogue ids are lowercase words ("food", "light_blue"): read them as "Food icon".
internal fun optionLabel(
    id: String,
    kind: String,
): String = "${id.replace('_', ' ').replaceFirstChar { it.uppercase() }} ${kind.lowercase()}"

@Preview(
    name = "Categories — new (duplicate)",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun CategoryNewDuplicatePreview() {
    ProExpenseTheme {
        Box(Modifier.fillMaxSize()) {
            CategoryListScreen(previewCategoryList, {}, {})
            ProBottomSheetHost(
                visible = true,
                title = stringResource(R.string.categories_new_title),
                onClose = {},
            ) {
                CategoryNewSheetContent(
                    form = previewCategoryNewDuplicate,
                    onNameChange = {},
                    onIconSelected = {},
                    onAdd = {},
                )
            }
        }
    }
}

@Preview(
    name = "Categories — new (income)",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun CategoryNewIncomePreview() {
    ProExpenseTheme {
        Box(Modifier.fillMaxSize()) {
            CategoryListScreen(previewCategoryList, {}, {})
            ProBottomSheetHost(
                visible = true,
                title = stringResource(R.string.categories_new_title),
                onClose = {},
            ) {
                CategoryNewSheetContent(
                    form = CategoryNewFormState(name = "Freelance", type = RecordType.INCOME),
                    onNameChange = {},
                    onIconSelected = {},
                    onAdd = {},
                    onTypeSelected = {},
                )
            }
        }
    }
}

// Simulates the sheet's max-height budget having shrunk (e.g. keyboard up) below the full
// 20-icon grid's natural height — the type/name header and colors/Add footer must stay fully
// visible and only the icon grid should shrink, with a fading edge cueing the scroll.
@Preview(
    name = "Categories — new (constrained height, scrollable icons)",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = 420,
    showBackground = true,
)
@Composable
private fun CategoryNewConstrainedHeightPreview() {
    ProExpenseTheme {
        Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) {
            CategoryNewSheetContent(
                form = previewCategoryNewDuplicate,
                onNameChange = {},
                onIconSelected = {},
                onAdd = {},
            )
        }
    }
}
