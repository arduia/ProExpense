package com.arduia.expense.ui.design

import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProExpenseTheme

/** Rows of a lazy list that together look like one card: only its first and last row are rounded. */
@Composable
fun proListRowShape(
    isFirst: Boolean,
    isLast: Boolean,
): Shape {
    val radius = ProExpenseTheme.dimensions.cardRadius
    val top = CornerSize(if (isFirst) radius else 0.dp)
    val bottom = CornerSize(if (isLast) radius else 0.dp)
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}
