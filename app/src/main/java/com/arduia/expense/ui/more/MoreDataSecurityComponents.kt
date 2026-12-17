package com.arduia.expense.ui.more

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.arduia.expense.R
import com.arduia.expense.data.DataSecurityMode
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProStatePill
import com.arduia.expense.ui.design.ProStatusBanner
import com.arduia.expense.ui.design.ProSwitch
import com.arduia.expense.ui.design.proSwitchRow
import com.arduia.expense.ui.theme.ProExpenseTheme

@Composable
internal fun OnlineSwitchCard(
    offline: Boolean,
    onOfflineChange: (Boolean) -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    ProCard(modifier = Modifier.fillMaxWidth(), padding = 0.dp) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .proSwitchRow(checked = !offline, onCheckedChange = { online -> onOfflineChange(!online) })
                    .padding(dimens.cardPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimens.space12),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.data_security_switch_title),
                    style = typography.bodySemiBold,
                    color = colors.onSurface,
                )
                Text(
                    text =
                        stringResource(
                            if (offline) {
                                R.string.data_security_switch_offline_sub
                            } else {
                                R.string.data_security_switch_online_sub
                            },
                        ),
                    style = typography.caption,
                    color = colors.onSurfaceMuted,
                )
            }
            ProSwitch(checked = !offline)
        }
    }
}

@Composable
internal fun StatusCard(state: DataSecurityUiState) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val mode = state.mode
    ProCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
            verticalArrangement = Arrangement.spacedBy(dimens.space8),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(dimens.space12),
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(dimens.space44)
                            .clip(ProExpenseTheme.shapes.card)
                            .background(colors.primaryTint),
                    contentAlignment = Alignment.Center,
                ) {
                    ProIcon(
                        glyph = ProIconGlyph.Lock,
                        contentDescription = null,
                        tint = colors.primary,
                        size = dimens.iconNav,
                    )
                }
                Text(
                    text =
                        mode?.let { dataSecurityModeLabel(it) }
                            ?: stringResource(R.string.data_security_banner_loading_title),
                    style = typography.profileScreenTitle,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f),
                )
                ProStatePill(
                    label =
                        stringResource(
                            if (state.offline) R.string.data_security_status_offline else R.string.data_security_status_online,
                        ),
                    positive = !state.offline,
                )
            }
            Text(
                text =
                    stringResource(modeDescription(mode)),
                style = typography.body,
                color = colors.onSurfaceMuted,
            )
        }
    }
}

/** The More hub's status banner: the mode label and the Online / Offline pill; opens Data security. */
@Composable
fun MoreDataSecurityBanner(
    state: DataSecurityUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val mode = state.mode
    ProStatusBanner(
        title =
            mode?.let { dataSecurityModeLabel(it) }
                ?: stringResource(R.string.data_security_banner_loading_title),
        description = stringResource(bannerDescription(state)),
        pillLabel =
            stringResource(
                if (state.offline) R.string.data_security_status_offline else R.string.data_security_status_online,
            ),
        pillPositive = !state.offline,
        onClick = onClick,
        modifier = modifier.testTag(DATA_SECURITY_BANNER_TAG),
    )
}

internal const val DATA_SECURITY_BANNER_TAG = "dataSecurityBanner"

private fun bannerDescription(state: DataSecurityUiState): Int =
    when {
        state.offline -> R.string.data_security_banner_offline_desc
        else -> modeDescription(state.mode)
    }

internal fun modeDescription(mode: DataSecurityMode?): Int =
    when (mode) {
        null -> R.string.data_security_mode_loading_desc
        DataSecurityMode.LOCAL -> R.string.data_security_mode_local_desc
        DataSecurityMode.HYBRID -> R.string.data_security_mode_hybrid_desc
        DataSecurityMode.DRIVE_CLOUD -> R.string.data_security_mode_drive_desc
        DataSecurityMode.THIRD_PARTY_CLOUD -> R.string.data_security_mode_third_party_desc
    }
