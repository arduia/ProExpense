package com.arduia.expense.feature.debt.ui.people

internal val previewPeopleList =
    PeopleUiState(
        owedToYouLabel = "$75.00",
        youOweLabel = "$12.50",
        totalInTab = 3,
        rows =
            listOf(
                PersonRowUi("dewi", "USD", "Dewi", "1 loan · 30 days old", true, "owes you $30.00", true),
                PersonRowUi("aiko", "USD", "Aiko", "2 splits · Trip to Bali", false, "owes you $45.00", true),
                PersonRowUi("sam", "USD", "Sam", "1 split · Dinner", false, "you owe $12.50", false),
            ),
    )

internal val previewPeopleEmpty = PeopleUiState()

internal val previewPeopleSettled =
    PeopleUiState(
        openTab = false,
        totalInTab = 1,
        rows = listOf(PersonRowUi("ken", "USD", "Ken", "2 splits", false, "settled", true)),
    )

internal val previewPeopleSearchEmpty =
    previewPeopleList.copy(query = "zed", rows = emptyList(), showSearch = true, totalInTab = 12)

internal val previewPersonDetail =
    PersonDetailUi(
        name = "Aiko",
        netLabel = "$45.00",
        netCaption = "Aiko owes you",
        owedToYou = true,
        isEven = false,
        openItems =
            listOf(
                PersonItemUi("Villa, 3 nights", "Split · Trip to Bali · Nov 28", "+$30.00", true, false),
                PersonItemUi("Dinner at Jimbaran", "Split · Trip to Bali · Nov 29", "+$15.00", true, false),
            ),
        settledItems = listOf(PersonItemUi("Ramen", "Split · Oct 3", "$9.00", true, false)),
    )

internal val previewPersonDetailYouOwe =
    PersonDetailUi(
        name = "Sam",
        netLabel = "$12.50",
        netCaption = "You owe Sam",
        owedToYou = false,
        isEven = false,
        openItems = listOf(PersonItemUi("Dinner", "Split · Nov 20", "−$12.50", false, false)),
        settledItems = emptyList(),
    )

internal val previewSettleFull = SettleUi("Aiko", "Open: $45.00 across 2 items", "45.00")

internal val previewSettlePart =
    SettleUi("Aiko", "Open: $45.00 across 2 items", "20.00", partRemainingLabel = "$25.00")

internal val previewSettleTooMuch =
    SettleUi("Aiko", "Open: $45.00 across 2 items", "60.00", SettleProblem.TooMuch, maxLabel = "$45.00")

internal const val PREVIEW_SHARE_TEXT =
    "Me and Aiko — open items\nVilla, 3 nights — Aiko owes me $30.00 (Nov 28)\n" +
        "Dinner at Jimbaran — Aiko owes me $15.00 (Nov 29)\nTotal: Aiko owes me $45.00"
