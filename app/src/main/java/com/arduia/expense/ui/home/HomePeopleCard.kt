package com.arduia.expense.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.R
import com.arduia.expense.ui.design.ProAlertBanner
import com.arduia.expense.ui.design.ProAlertTone
import com.arduia.expense.ui.design.ProSectionCard
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.preview.HomeLoanNudge
import com.arduia.expense.ui.preview.HomePersonItem
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** Rows Home's People card shows before **See all** (REQ-PRD-1 R13). */
internal const val HOME_PEOPLE_VISIBLE_ROWS = 3

@Composable
internal fun HomePeopleCard(
    people: List<HomePersonItem>,
    onPersonClick: (HomePersonItem) -> Unit,
    onSeeAll: () -> Unit,
    modifier: Modifier = Modifier,
    nudge: HomeLoanNudge? = null,
    onRemind: (HomeLoanNudge) -> Unit = {},
) {
    if (people.isEmpty()) return
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    ProSectionCard(
        title = stringResource(R.string.home_people_title),
        modifier = modifier.testTag("home_people_card"),
        trailing = {
            ProTextAction(
                text = stringResource(R.string.home_people_see_all),
                onClick = onSeeAll,
                color = colors.primary,
            )
        },
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (nudge != null) {
                ProAlertBanner(
                    message = nudge.message,
                    tone = ProAlertTone.Warning,
                    actionLabel = nudge.remindLabel,
                    onAction = { onRemind(nudge) },
                    modifier = Modifier.padding(horizontal = dimens.cardPadding).testTag("home_people_nudge"),
                )
                nudge.moreLine?.let {
                    Text(
                        text = it,
                        style = typography.caption,
                        color = colors.onSurfaceMuted,
                        modifier =
                            Modifier
                                .padding(horizontal = dimens.cardPadding, vertical = dimens.space4)
                                .testTag("home_people_nudge_more"),
                    )
                }
            }
            people.take(HOME_PEOPLE_VISIBLE_ROWS).forEach { person ->
                val accent = if (person.owedToYou) colors.success else colors.danger
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .proClickable(
                                onClick = { onPersonClick(person) },
                                shape = RectangleShape,
                                role = Role.Button,
                            ).padding(horizontal = dimens.cardPadding, vertical = dimens.rowPaddingV)
                            .testTag("home_people_row_${person.key}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(dimens.space12),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(dimens.space32)
                                .clip(CircleShape)
                                .background(if (person.owedToYou) colors.successSoft else colors.dangerSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            person.name
                                .firstOrNull()
                                ?.uppercaseChar()
                                ?.toString()
                                .orEmpty(),
                            style = typography.bodySemiBold,
                            color = accent,
                        )
                    }
                    Text(
                        text = person.name,
                        style = typography.bodyMedium,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(person.amountText, style = typography.listAmount, color = accent)
                }
            }
        }
    }
}

private val previewPeople =
    listOf(
        HomePersonItem("dewi", "USD", "Dewi", "owes you $30.00", true),
        HomePersonItem("aiko", "USD", "Aiko", "owes you $45.00", true),
        HomePersonItem("sam", "USD", "Sam", "you owe $12.50", false),
    )

internal val previewNudge =
    HomeLoanNudge(
        key = "aiko",
        currencyCode = "USD",
        message = "Aiko hasn't paid back \$45.00 in 34 days",
        remindLabel = "Remind",
        remindDescription = "Remind Aiko about \$45.00",
    )

@Preview(name = "People card nudge", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun HomePeopleCardNudgePreview() {
    ProExpenseTheme {
        HomePeopleCard(
            previewPeople,
            onPersonClick = {},
            onSeeAll = {},
            modifier = Modifier.padding(16.dp),
            nudge = previewNudge,
        )
    }
}

@Preview(name = "People card nudge, more", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun HomePeopleCardNudgeMorePreview() {
    ProExpenseTheme {
        HomePeopleCard(
            previewPeople,
            onPersonClick = {},
            onSeeAll = {},
            modifier = Modifier.padding(16.dp),
            nudge = previewNudge.copy(moreLine = "+1 more loan to follow up"),
        )
    }
}

@Preview(name = "People card", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun HomePeopleCardPreview() {
    ProExpenseTheme {
        HomePeopleCard(previewPeople, onPersonClick = {}, onSeeAll = {}, modifier = Modifier.padding(16.dp))
    }
}
