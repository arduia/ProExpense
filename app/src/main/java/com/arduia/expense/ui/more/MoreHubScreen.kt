package com.arduia.expense.ui.more

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.R
import com.arduia.expense.feature.sync.ui.CloudSyncRowUi
import com.arduia.expense.ui.design.HomeBottomNav
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProTintHeader
import com.arduia.expense.ui.design.proCardShadow
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.design.proHeaderTint
import com.arduia.expense.ui.design.proIconClickable
import com.arduia.expense.ui.preview.CLOUD_SYNC_ROW_ID
import com.arduia.expense.ui.preview.MoreFeatureRowUi
import com.arduia.expense.ui.preview.MoreHubUiState
import com.arduia.expense.ui.preview.MoreSettingGroup
import com.arduia.expense.ui.preview.MoreSettingRowUi
import com.arduia.expense.ui.preview.previewMoreHub
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

@Composable
fun MoreHubScreen(
    state: MoreHubUiState,
    onFeatureClick: (String) -> Unit,
    onSettingClick: (String) -> Unit,
    onSettingToggle: (String, Boolean) -> Unit,
    selectedTab: HomeNavTab,
    onTabSelected: (HomeNavTab) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
    onEnterDrivePin: () -> Unit = {},
    profilePicture: ProfilePictureUi = ProfilePictureUi(),
    onProfileClick: () -> Unit = {},
    scrollState: ScrollState = rememberScrollState(),
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.paper)
                .proHeaderTint()
                .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ProTintHeader(
                title = stringResource(R.string.more_title),
                eyebrow = stringResource(R.string.more_eyebrow),
            ) {
                MoreAvatar(name = state.profile.name, picture = profilePicture, onClick = onProfileClick)
            }

            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                        .padding(horizontal = dimens.screenPadding)
                        .padding(top = dimens.space8, bottom = dimens.navShellBottomInset),
                verticalArrangement = Arrangement.spacedBy(dimens.space16),
            ) {
                MorePrivacyNote()
                MoreSection(label = stringResource(R.string.more_tools)) {
                    MoreToolGrid(tools = state.features, onClick = onFeatureClick)
                }

                state.settingGroups().forEach { (group, rows) ->
                    MoreSection(label = group.title()) {
                        MoreGroupCard(items = rows) { setting ->
                            MoreHubSettingRow(setting, onSettingClick, onSettingToggle, onEnterDrivePin)
                        }
                    }
                }
            }
        }

        HomeBottomNav(
            selectedTab = selectedTab,
            onTabSelected = onTabSelected,
            onAddClick = onAddClick,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun MoreSettingGroup.title(): String =
    stringResource(
        when (this) {
            MoreSettingGroup.Money -> R.string.more_group_money
            MoreSettingGroup.General -> R.string.more_group_general
            MoreSettingGroup.Alerts -> R.string.more_group_alerts
            MoreSettingGroup.Security -> R.string.more_group_security
            MoreSettingGroup.YourData -> R.string.more_group_data
            MoreSettingGroup.About -> R.string.more_group_about
        },
    )

@Composable
private fun MoreHubSettingRow(
    setting: MoreSettingRowUi,
    onClick: (String) -> Unit,
    onToggle: (String, Boolean) -> Unit,
    onEnterDrivePin: () -> Unit,
) {
    val cloud = setting.cloud?.takeIf { it.online != null }
    if (cloud != null) {
        MoreCloudSyncRow(
            icon = setting.icon,
            row = cloud,
            onClick = { onClick(setting.id) },
            onOnlineChange = { on -> onToggle(setting.id, on) },
            onEnterPin = onEnterDrivePin,
        )
    } else {
        MoreSettingRow(
            setting = setting,
            onClick = { onClick(setting.id) },
            onToggle = { on -> onToggle(setting.id, on) },
        )
    }
}

/** Opens Your profile (REQ-MORE-3 R1); the name is read out for TalkBack. */
@Composable
private fun MoreAvatar(
    name: String,
    picture: ProfilePictureUi,
    onClick: () -> Unit,
) {
    val label =
        if (name.isBlank()) {
            stringResource(R.string.more_profile_open)
        } else {
            stringResource(R.string.more_profile_open_named, name)
        }
    Box(
        modifier = Modifier.semantics { contentDescription = label }.proIconClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        ProfileCornerAvatar(name = name, picture = picture, modifier = Modifier.clearAndSetSemantics { })
    }
}

@Composable
private fun MorePrivacyNote() {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Row(
        horizontalArrangement = Arrangement.spacedBy(dimens.space8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProIcon(glyph = ProIconGlyph.Lock, contentDescription = null, tint = colors.primaryText, size = dimens.space14)
        Text(
            text = stringResource(R.string.more_privacy_note),
            style = ProExpenseTheme.typography.caption,
            color = colors.onSurfaceMuted,
        )
    }
}

/** Three-across tool tiles (canvas More-C1 "Tools"). */
@Composable
private fun MoreToolGrid(
    tools: List<MoreFeatureRowUi>,
    onClick: (String) -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val shape = ProExpenseTheme.shapes.card
    Column(verticalArrangement = Arrangement.spacedBy(dimens.space10)) {
        // Large text gets two columns so tool names wrap between words, not inside them.
        val largeText = LocalDensity.current.fontScale >= LARGE_FONT_SCALE
        val perRow = if (largeText) TOOLS_PER_ROW_LARGE_TEXT else TOOLS_PER_ROW
        tools.chunked(perRow).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(dimens.space10),
            ) {
                row.forEach { tool ->
                    Column(
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .proCardShadow(shape)
                                .background(colors.surface, shape)
                                .border(BorderStroke(1.dp, colors.line), shape)
                                .clip(shape)
                                .proClickable(onClick = { onClick(tool.id) }, shape = shape, role = Role.Button)
                                .padding(vertical = dimens.space12, horizontal = dimens.space6),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(dimens.space8),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .size(dimens.quickAccessIconSize)
                                    .background(colors.primaryTint, ProExpenseTheme.shapes.tile),
                            contentAlignment = Alignment.Center,
                        ) {
                            ProIcon(
                                glyph = tool.icon,
                                contentDescription = null,
                                tint = colors.primaryText,
                                size = dimens.iconInline,
                            )
                        }
                        Text(
                            text = tool.label,
                            style = ProExpenseTheme.typography.captionMedium,
                            color = colors.onSurface,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

private const val TOOLS_PER_ROW = 3
private const val TOOLS_PER_ROW_LARGE_TEXT = 2
private const val LARGE_FONT_SCALE = 1.5f

@Composable
private fun MoreSection(
    label: String,
    content: @Composable () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography

    Column(verticalArrangement = Arrangement.spacedBy(dimens.space10)) {
        Text(
            text = label,
            style = typography.eyebrow,
            color = colors.onSurfaceVariant,
            modifier = Modifier.semantics { heading() },
        )
        content()
    }
}

@Preview(
    name = "More — hub",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun MoreHubPreview() {
    ProExpenseTheme {
        MoreHubScreen(
            state = previewMoreHub,
            onFeatureClick = {},
            onSettingClick = {},
            onSettingToggle = { _, _ -> },
            selectedTab = HomeNavTab.More,
            onTabSelected = {},
            onAddClick = {},
        )
    }
}

@Preview(
    name = "More — hub (dark)",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun MoreHubDarkPreview() {
    ProExpenseTheme(darkTheme = true) {
        MoreHubScreen(
            state = previewMoreHub,
            onFeatureClick = {},
            onSettingClick = {},
            onSettingToggle = { _, _ -> },
            selectedTab = HomeNavTab.More,
            onTabSelected = {},
            onAddClick = {},
        )
    }
}

@Preview(
    name = "More — hub (records wait for the Drive PIN)",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun MoreHubDrivePinPreview() {
    ProExpenseTheme {
        MoreHubScreen(
            state = previewMoreHub.withCloud(previewCloudPin),
            onFeatureClick = {},
            onSettingClick = {},
            onSettingToggle = { _, _ -> },
            selectedTab = HomeNavTab.More,
            onTabSelected = {},
            onAddClick = {},
        )
    }
}

@Preview(
    name = "More — hub (Online mode off, dark)",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun MoreHubOfflineDarkPreview() {
    ProExpenseTheme(darkTheme = true) {
        MoreHubScreen(
            state = previewMoreHub.withCloud(previewCloudPaused),
            onFeatureClick = {},
            onSettingClick = {},
            onSettingToggle = { _, _ -> },
            selectedTab = HomeNavTab.More,
            onTabSelected = {},
            onAddClick = {},
        )
    }
}

@Preview(
    name = "More — hub (avatar in the corner)",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun MoreHubAvatarPreview() {
    ProExpenseTheme {
        MoreHubScreen(
            state = previewMoreHub,
            onFeatureClick = {},
            onSettingClick = {},
            onSettingToggle = { _, _ -> },
            selectedTab = HomeNavTab.More,
            onTabSelected = {},
            onAddClick = {},
            profilePicture = ProfilePictureUi(avatarIndex = 2),
        )
    }
}

internal fun MoreHubUiState.withCloud(row: CloudSyncRowUi): MoreHubUiState =
    copy(settings = settings.map { if (it.id == CLOUD_SYNC_ROW_ID) it.copy(value = row.value, cloud = row) else it })
