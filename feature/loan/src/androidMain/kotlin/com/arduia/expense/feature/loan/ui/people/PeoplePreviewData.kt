package com.arduia.expense.feature.loan.ui.people

import com.arduia.expense.feature.loan.FriendFilter

private val previewDewi =
    PersonRowUi(
        "dewi",
        "USD",
        "Dewi",
        "1 loan",
        false,
        "owes you $30.00",
        PersonTone.OwesYou,
        lateBadge = "Open 30 days",
    )
private val previewAiko =
    PersonRowUi("aiko", "USD", "Aiko", "2 splits · Trip to Bali", false, "owes you $45.00", PersonTone.OwesYou)
private val previewSam =
    PersonRowUi("sam", "USD", "Sam", "1 split · Dinner", false, "you owe $12.50", PersonTone.YouOwe)

private fun previewSettled(name: String) = previewNoRecords(name).copy(subtitle = "", amountText = "settled")

private fun previewNoRecords(name: String) =
    PersonRowUi(name.lowercase(), "USD", name, "No splits or loans yet", false, "", PersonTone.Neutral)

private val previewNothingOpen =
    listOf(previewSettled("Nilar"), previewSettled("Tom"), previewNoRecords("Ken"), previewNoRecords("Mira"))

private fun PeopleUiState.under(
    filter: FriendFilter,
    vararg rows: PersonRowUi,
) = copy(filter = filter, rows = rows.toList(), totalInFilter = rows.size)

val previewPeopleList =
    PeopleUiState(
        hasFriends = true,
        showTotals = true,
        owedToYouLabel = "$75.00",
        youOweLabel = "$12.50",
        totalInFilter = 7,
        rows = listOf(previewDewi, previewAiko, previewSam) + previewNothingOpen,
    )

val previewPeopleOwesYou = previewPeopleList.under(FriendFilter.OWES_YOU, previewDewi, previewAiko)

val previewPeopleYouOwe = previewPeopleList.under(FriendFilter.YOU_OWE, previewSam)

val previewPeopleSettled =
    previewPeopleList.under(FriendFilter.SETTLED, previewSettled("Nilar"), previewSettled("Tom"))

val previewPeopleFilterEmpty = previewPeopleList.under(FriendFilter.YOU_OWE).copy(youOweLabel = "$0.00")

val previewPeopleAllSettled = previewPeopleList.copy(showTotals = false, rows = previewNothingOpen, totalInFilter = 4)

val previewPeopleSearch =
    previewPeopleList
        .under(FriendFilter.ALL, previewSettled("Mint"), previewNoRecords("Mira"))
        .copy(query = "mi", showSearch = true, totalInFilter = 12)

val previewPeopleSearchEmpty =
    previewPeopleList.under(FriendFilter.OWES_YOU).copy(query = "tom", showSearch = true, totalInFilter = 2)

val previewPeopleSearchEmptyInAll = previewPeopleSearchEmpty.copy(filter = FriendFilter.ALL, totalInFilter = 12)

val previewPeopleAdded = previewPeopleList.copy(highlightKey = "mira")

val previewPeopleEmpty = PeopleUiState()

val previewPeopleLateLoan =
    previewPeopleList.copy(
        owedToYouLabel = "$1,410.00",
        totalInFilter = 5,
        rows =
            listOf(
                previewDewi.copy(lateBadge = "Open 32 days"),
                PersonRowUi(
                    "alex",
                    "USD",
                    "Alexandria Montgomery",
                    "2 loans · 1 split",
                    false,
                    "owes you $1,300.00",
                    PersonTone.OwesYou,
                    lateBadge = "Overdue",
                ),
                previewDewi.copy(key = "maya", name = "Maya", amountText = "owes you $35.00", lateBadge = "Due today"),
                previewAiko,
                previewSam,
            ),
    )

val previewPeopleLongest =
    previewPeopleList.copy(
        owedToYouLabel = "$999,999,999.99",
        rows =
            listOf(
                PersonRowUi(
                    "alex",
                    "USD",
                    "Alexandria Montgomery-Featherstonehaugh",
                    "2 loans · 1 split · Trip to Bali and Lombok",
                    false,
                    "owes you $999,999,999.99",
                    PersonTone.OwesYou,
                    lateBadge = "Overdue",
                ),
                PersonRowUi("aiko", "EUR", "Aiko", "1 loan", false, "you owe EUR 1,250.00", PersonTone.YouOwe),
                PersonRowUi("ken", "USD", "Ken", "2 loans", false, "even", PersonTone.Neutral),
                previewAiko,
                previewSam,
            ) + previewNothingOpen.filter { it.key != "ken" },
    )

val previewPeopleListPictures =
    previewPeopleList.copy(
        totalInFilter = 4,
        rows =
            listOf(
                previewDewi.copy(
                    subtitle = "1 loan · 30 days old",
                    subtitleWarn = true,
                    lateBadge = null,
                    friendId = "f1",
                    initial = "D",
                    avatarIndex = 2,
                ),
                previewAiko.copy(friendId = "f2", initial = "A", avatarIndex = 9),
                previewSam.copy(friendId = "f3", initial = "S"),
                previewNoRecords("Ken").copy(friendId = "f4", initial = "K", avatarIndex = 17),
            ),
    )

val previewPersonDetail =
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

val previewPersonDetailInfo =
    previewPersonDetail.copy(
        friendId = "f2",
        initial = "A",
        avatarIndex = 9,
        phone = "+95 9 123 456",
        email = "aiko@example.com",
        note = "Trip to Bali crew",
    )

val previewPersonDetailYouOwe =
    PersonDetailUi(
        name = "Sam",
        netLabel = "$12.50",
        netCaption = "You owe Sam",
        owedToYou = false,
        isEven = false,
        openItems = listOf(PersonItemUi("Dinner", "Split · Nov 20", "−$12.50", false, false)),
        settledItems = emptyList(),
    )

val previewSettleFull = SettleUi("Aiko", "Open: $45.00 across 2 items", "45.00")

val previewSettlePart =
    SettleUi("Aiko", "Open: $45.00 across 2 items", "20.00", partRemainingLabel = "$25.00")

val previewSettleTooMuch =
    SettleUi("Aiko", "Open: $45.00 across 2 items", "60.00", SettleProblem.TooMuch, maxLabel = "$45.00")

internal const val PREVIEW_SHARE_TEXT =
    "Me and Aiko — open items\nVilla, 3 nights — Aiko owes me $30.00 (Nov 28)\n" +
        "Dinner at Jimbaran — Aiko owes me $15.00 (Nov 29)\nTotal: Aiko owes me $45.00"

val previewConnection =
    FriendConnectionUi(
        state = ConnectionState.CONNECTED,
        name = "Ken",
        initial = "K",
        avatarIndex = 3,
        since = "Jan 5",
        isSignedIn = true,
        splits = 2,
        lastSplit = "Jan 4",
        loans = 1,
        openLoans = 1,
        together = "2 splits and 1 loan",
    )

private fun previewFromSplit(
    name: String,
    billTitle: String,
    amount: String,
    tone: PersonTone = PersonTone.OwesYou,
    isFriend: Boolean = false,
) = FromSplitRowUi(
    shareId = "$name|$billTitle",
    splitId = billTitle,
    name = name,
    initial = name.substringAfter("Person ").take(1),
    billTitle = billTitle,
    amountText = amount,
    owesText = if (tone == PersonTone.YouOwe) "you owe $amount" else "owes you $amount",
    tone = tone,
    isFriend = isFriend,
)

private val previewMira = previewFromSplit("Mira", "Dinner at Nobu", "$30")
private val previewPerson4 = previewFromSplit("Person 4", "Dinner at Nobu", "$30")
private val previewPerson2 = previewFromSplit("Person 2", "Taxi home", "$12")
private val previewLena = previewFromSplit("Lena", "Concert tickets", "$12", PersonTone.YouOwe)

val previewPeopleFromSplits =
    previewPeopleList.copy(
        owedToYouLabel = "$147",
        youOweLabel = "$24.50",
        rows = listOf(previewDewi, previewAiko, previewSam),
        fromSplits = listOf(previewMira, previewPerson4, previewPerson2),
    )

/** Mira was just added: she stays where she is until the screen is left. */
val previewPeopleFromSplitsAdded =
    previewPeopleFromSplits.copy(fromSplits = listOf(previewMira.copy(isFriend = true), previewPerson4, previewPerson2))

val previewPeopleOnlyFromSplits =
    previewPeopleFromSplits.copy(owedToYouLabel = "$72", youOweLabel = "$0", rows = emptyList())

val previewPeopleFromSplitsYouOwe =
    previewPeopleFromSplits.under(FriendFilter.YOU_OWE, previewSam).copy(fromSplits = listOf(previewLena))

val previewPeopleFromSplitsLongest =
    previewPeopleFromSplits.copy(
        rows = emptyList(),
        fromSplits =
            listOf(
                previewFromSplit(
                    "Wolfeschlegelsteinhausenbergerdorff",
                    "Dinner with everybody from the office and their families",
                    "$999,999,999.99",
                ),
                previewPerson4,
            ),
    )

val previewFromSplitBills =
    listOf(
        FromSplitBillUi("1", "Dinner at Nobu · Dec 30", listOf(previewMira, previewPerson4)),
        FromSplitBillUi("2", "Taxi home · Dec 28", listOf(previewPerson2)),
        FromSplitBillUi("3", "Concert tickets · Dec 20", listOf(previewLena)),
    )

val previewFromSplitBillsLongest =
    listOf(
        FromSplitBillUi(
            "1",
            "Dinner with everybody from the office and their families · Dec 30",
            previewPeopleFromSplitsLongest.fromSplits,
        ),
    )
