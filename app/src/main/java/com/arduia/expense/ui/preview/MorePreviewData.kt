package com.arduia.expense.ui.preview

import com.arduia.expense.ui.design.ProIconGlyph

data class MoreProfileUi(
    val initial: String,
    val name: String,
    val subtitle: String,
)

data class MoreFeatureRowUi(
    val id: String,
    val icon: ProIconGlyph,
    val label: String,
)

enum class MoreSettingKind { Nav, Toggle, Value }

data class MoreSettingRowUi(
    val id: String,
    val icon: ProIconGlyph,
    val label: String,
    val value: String? = null,
    val kind: MoreSettingKind = MoreSettingKind.Nav,
    val toggleOn: Boolean = false,
    val enabled: Boolean = true,
    /** A second, muted line under the label. */
    val detail: String? = null,
    /** Something that waits for the user, in amber under the label. */
    val notice: String? = null,
)

const val WEEK_START_ROW_ID = "weekStart"
const val MONTH_START_ROW_ID = "monthStart"

data class MoreHubUiState(
    val profile: MoreProfileUi,
    val features: List<MoreFeatureRowUi>,
    val settings: List<MoreSettingRowUi>,
)

val previewMoreHub =
    MoreHubUiState(
        profile =
            MoreProfileUi(
                initial = "M",
                name = "Maya",
                subtitle = "All data local · no account",
            ),
        features =
            listOf(
                MoreFeatureRowUi("reports", ProIconGlyph.FeatReports, "Reports"),
                MoreFeatureRowUi("loan", ProIconGlyph.FeatLoan, "Loans"),
                MoreFeatureRowUi("shared", ProIconGlyph.FeatSplit, "Shared Costs"),
                MoreFeatureRowUi("people", ProIconGlyph.People, "Friends"),
                MoreFeatureRowUi("categories", ProIconGlyph.CatDefault, "Category List"),
            ),
        settings =
            listOf(
                MoreSettingRowUi("currency", ProIconGlyph.Budget, "Currency", value = "USD", kind = MoreSettingKind.Nav),
                MoreSettingRowUi("budget", ProIconGlyph.Note, "Monthly budget", value = "Off", kind = MoreSettingKind.Nav),
                MoreSettingRowUi(WEEK_START_ROW_ID, ProIconGlyph.Calendar, "Week starts on", value = "Monday"),
                MoreSettingRowUi(MONTH_START_ROW_ID, ProIconGlyph.Calendar, "Month starts on", value = "Day 1"),
                MoreSettingRowUi("pin", ProIconGlyph.Eye, "PIN authentication", value = "Off", kind = MoreSettingKind.Nav),
                // Biometric unlock is only meaningful once PIN auth is on. This default fixture
                // represents the "PIN off" state, so it deliberately omits the biometric row —
                // see MoreFlow's settings mapping and MoreScreenshotTest.edge_more_hub_pin_on.
                MoreSettingRowUi("category", ProIconGlyph.CatDefault, "Default category", value = "Food", kind = MoreSettingKind.Nav),
                MoreSettingRowUi("language", ProIconGlyph.Note, "Language", value = "English", kind = MoreSettingKind.Nav),
                MoreSettingRowUi("theme", ProIconGlyph.Sparkle, "Theme", value = "System", kind = MoreSettingKind.Nav),
                // Opt-in push notifications (REQ-NOTIF-1) — off by default.
                MoreSettingRowUi("notifications", ProIconGlyph.Bell, "Notifications", kind = MoreSettingKind.Toggle),
                // Local reminders (REQ-PRD-1 R22) — off by default, no network.
                MoreSettingRowUi("reminders", ProIconGlyph.Bell, "Reminders", kind = MoreSettingKind.Toggle),
                MoreSettingRowUi("dataSecurity", ProIconGlyph.Lock, "Data security", value = "Local"),
                MoreSettingRowUi("export", ProIconGlyph.Note, "Data export", kind = MoreSettingKind.Nav),
                MoreSettingRowUi("import", ProIconGlyph.Note, "Data import", kind = MoreSettingKind.Nav),
                MoreSettingRowUi("clear", ProIconGlyph.Close, "Clear data", kind = MoreSettingKind.Nav),
                MoreSettingRowUi(
                    "sync",
                    ProIconGlyph.Note,
                    "Google Drive",
                    value = "Not connected",
                    kind = MoreSettingKind.Nav,
                ),
                MoreSettingRowUi("tax", ProIconGlyph.Percent, "Tax on expenses", value = "Off"),
                MoreSettingRowUi(
                    "version",
                    ProIconGlyph.Note,
                    "App version",
                    value = "2.0.0",
                    kind = MoreSettingKind.Value,
                ),
            ),
    )
