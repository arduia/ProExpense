package com.arduia.expense.ui.more

import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.preview.MoreHubUiState
import com.arduia.expense.ui.preview.MoreSettingGroup
import com.arduia.expense.ui.preview.MoreSettingKind
import com.arduia.expense.ui.preview.MoreSettingRowUi
import com.arduia.expense.ui.preview.previewMoreHub

private fun MoreHubUiState.withRowsAfter(
    id: String,
    vararg rows: MoreSettingRowUi,
) = copy(settings = settings.flatMap { if (it.id == id) listOf(it) + rows else listOf(it) })

private fun MoreHubUiState.withValue(
    id: String,
    value: String,
) = copy(settings = settings.map { if (it.id == id) it.copy(value = value) else it })

internal val moreHubPinOn =
    previewMoreHub
        .withValue("pin", "On")
        .withValue("budget", "$1,400")
        .run { copy(settings = settings.map { if (it.id == "reminders") it.copy(toggleOn = true) else it }) }
        .withRowsAfter(
            "pin",
            MoreSettingRowUi(
                "biometric",
                ProIconGlyph.Fingerprint,
                "Biometric unlock",
                MoreSettingGroup.Security,
                kind = MoreSettingKind.Toggle,
                toggleOn = true,
            ),
            MoreSettingRowUi(
                "stayUnlocked",
                ProIconGlyph.Clock,
                "Stay unlocked while switching apps",
                MoreSettingGroup.Security,
                kind = MoreSettingKind.Toggle,
            ),
            MoreSettingRowUi("lockNow", ProIconGlyph.Lock, "Lock now", MoreSettingGroup.Security),
        )

internal val moreHubRemindersBlocked =
    previewMoreHub.withRowsAfter(
        "reminders",
        MoreSettingRowUi(
            "remindersBlocked",
            ProIconGlyph.Bell,
            "Notifications are off for Pro Expense",
            MoreSettingGroup.Alerts,
            value = "Open settings",
        ),
    )
