package com.arduia.expense.ui.preview

import com.arduia.expense.feature.sync.ui.CloudSyncRowUi
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.preview.MoreSettingGroup.About
import com.arduia.expense.ui.preview.MoreSettingGroup.Alerts
import com.arduia.expense.ui.preview.MoreSettingGroup.General
import com.arduia.expense.ui.preview.MoreSettingGroup.Money
import com.arduia.expense.ui.preview.MoreSettingGroup.Security
import com.arduia.expense.ui.preview.MoreSettingGroup.YourData
import com.arduia.expense.ui.preview.MoreSettingKind.Toggle
import com.arduia.expense.ui.preview.MoreSettingKind.Value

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

/** The headed groups of More, in the order they are shown (REQ-MORE-1 R15). */
enum class MoreSettingGroup { Money, General, Alerts, Security, YourData, About }

data class MoreSettingRowUi(
    val id: String,
    val icon: ProIconGlyph,
    val label: String,
    /** Named by every row, so a new setting cannot be left without a place. */
    val group: MoreSettingGroup,
    val value: String? = null,
    val kind: MoreSettingKind = MoreSettingKind.Nav,
    val toggleOn: Boolean = false,
    val enabled: Boolean = true,
    /** A second, muted line under the label. */
    val detail: String? = null,
    /** The cloud row's switch and reminder; null on every other row. */
    val cloud: CloudSyncRowUi? = null,
)

const val CLOUD_SYNC_ROW_ID = "sync"
const val WEEK_START_ROW_ID = "weekStart"
const val MONTH_START_ROW_ID = "monthStart"

data class MoreHubUiState(
    val profile: MoreProfileUi,
    val features: List<MoreFeatureRowUi>,
    val settings: List<MoreSettingRowUi>,
) {
    /** Groups in their fixed order with their rows in list order; a group without rows has no heading. */
    fun settingGroups(): List<Pair<MoreSettingGroup, List<MoreSettingRowUi>>> =
        MoreSettingGroup.entries
            .map { group -> group to settings.filter { it.group == group } }
            .filter { (_, rows) -> rows.isNotEmpty() }
}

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
                MoreSettingRowUi("currency", ProIconGlyph.Budget, "Currency", Money, value = "USD"),
                MoreSettingRowUi("budget", ProIconGlyph.Note, "Monthly budget", Money, value = "Off"),
                MoreSettingRowUi("category", ProIconGlyph.CatDefault, "Default category", Money, value = "Food"),
                MoreSettingRowUi("tax", ProIconGlyph.Percent, "Tax on expenses", Money, value = "Off"),
                MoreSettingRowUi("language", ProIconGlyph.Note, "Language", General, value = "English"),
                MoreSettingRowUi("theme", ProIconGlyph.Sparkle, "Theme", General, value = "System"),
                MoreSettingRowUi(WEEK_START_ROW_ID, ProIconGlyph.Calendar, "Week starts on", General, value = "Monday"),
                MoreSettingRowUi(
                    MONTH_START_ROW_ID,
                    ProIconGlyph.Calendar,
                    "Month starts on",
                    General,
                    value = "Day 1",
                ),
                // Opt-in push notifications (REQ-NOTIF-1) — off by default.
                MoreSettingRowUi("notifications", ProIconGlyph.Bell, "Notifications", Alerts, kind = Toggle),
                // Local reminders (REQ-PRD-1 R22) — off by default, no network.
                MoreSettingRowUi("reminders", ProIconGlyph.Bell, "Reminders", Alerts, kind = Toggle),
                // The state without a PIN; MoreFlow adds Biometric unlock, Stay unlocked and Lock now under it.
                MoreSettingRowUi("pin", ProIconGlyph.Eye, "PIN authentication", Security, value = "Off"),
                MoreSettingRowUi(
                    CLOUD_SYNC_ROW_ID,
                    ProIconGlyph.Cloud,
                    "Cloud sync",
                    YourData,
                    value = "Not connected",
                ),
                MoreSettingRowUi("backup", ProIconGlyph.Upload, "Backup", YourData),
                MoreSettingRowUi("clear", ProIconGlyph.Close, "Clear data", YourData),
                MoreSettingRowUi("version", ProIconGlyph.Note, "App version", About, value = "2.0.0", kind = Value),
            ),
    )
