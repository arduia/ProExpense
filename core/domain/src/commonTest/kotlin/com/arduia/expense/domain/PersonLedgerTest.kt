package com.arduia.expense.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

// REQ-PRD-1 R11 (one person across splits and loans), R12 (payer + settled), R13 (settle up),
// R20 (event balances); US-PPL-1..3.
class PersonLedgerTest {
    private val usd = CurrencyCode("USD")
    private val me = Participant(ParticipantId("me"), "You")
    private val aiko = Participant(ParticipantId("a"), "Aiko", isFriend = true)
    private val sam = Participant(ParticipantId("s"), "Sam", isFriend = true)

    private fun usd(cents: Long) = Money(Amount(cents), usd)

    private fun split(
        id: String,
        total: Long,
        others: List<Participant>,
        at: Long = 1_000,
        payer: ParticipantId? = null,
        settled: Set<ParticipantId> = emptySet(),
        archived: Boolean = false,
        event: String? = null,
    ) = SharedCost(
        id = SharedCostId(id),
        title = id,
        total = usd(total),
        participants = listOf(me) + others,
        splitStrategy = SplitStrategy.EqualSplit,
        recordedAtEpochMillis = at,
        isArchived = archived,
        payerId = payer,
        settledParticipantIds = settled,
        eventId = event?.let { EventId(it) },
    )

    private fun loan(
        name: String,
        cents: Long,
        direction: LoanDirection = LoanDirection.OWED_TO_ME,
        at: Long = 500,
        settled: Boolean = false,
    ) = Loan(LoanId("d-$name-$cents"), name, usd(cents), direction, isSettled = settled, recordedAtEpochMillis = at)

    private fun ledger(
        splits: List<SharedCost> = emptyList(),
        loans: List<Loan> = emptyList(),
        settlements: List<Settlement> = emptyList(),
        aliases: Map<String, String> = emptyMap(),
    ) = PersonLedger.build(splits, loans, settlements, aliases)

    @Test
    fun `a split paid by the user puts each other share on that person`() {
        val l = ledger(splits = listOf(split("dinner", 9_000, listOf(aiko, sam))))
        val aikoBal = l.balance(PersonKey.of("Aiko"), usd)!!
        assertEquals(3_000, aikoBal.net.amount.valueInCents)
        assertEquals(
            3_000,
            l
                .balance(PersonKey.of("sam"), usd)!!
                .net.amount.valueInCents,
        )
    }

    @Test
    fun `a split paid by someone else puts only the users share on the payer as owed`() {
        val l = ledger(splits = listOf(split("taxi", 6_000, listOf(aiko, sam), payer = aiko.id)))
        val bal = l.balance(PersonKey.of("Aiko"), usd)!!
        assertEquals(2_000, bal.net.amount.valueInCents)
        assertTrue(!bal.isOwedToYou)
        assertNull(l.balance(PersonKey.of("Sam"), usd))
    }

    @Test
    fun `splits and loans of the same person combine and names match ignoring case and spacing`() {
        val l =
            ledger(
                splits = listOf(split("dinner", 6_000, listOf(aiko))),
                loans = listOf(loan("  aiko ", 1_500), loan("AIKO", 500, LoanDirection.I_OWE)),
            )
        assertEquals(1, l.people().size)
        assertEquals(
            4_000,
            l
                .balance(PersonKey.of("Aiko"), usd)!!
                .net.amount.valueInCents,
        )
    }

    @Test
    fun `settled participants archived splits and settled loans are closed items`() {
        val l =
            ledger(
                splits =
                    listOf(
                        split("a", 6_000, listOf(aiko), settled = setOf(aiko.id)),
                        split("b", 6_000, listOf(aiko), archived = true),
                        split("c", 4_000, listOf(aiko)),
                    ),
                loans = listOf(loan("Aiko", 700, settled = true)),
            )
        val bal = l.balance(PersonKey.of("Aiko"), usd)!!
        assertEquals(2_000, bal.net.amount.valueInCents)
        assertEquals(1, bal.openItems.size)
        assertEquals(3, bal.settledItems.size)
    }

    @Test
    fun `a part payment closes the oldest item first and leaves the rest open`() {
        val l =
            ledger(
                splits =
                    listOf(
                        split("old", 6_000, listOf(aiko), at = 1_000),
                        split("new", 3_000, listOf(aiko), at = 2_000),
                    ),
                settlements = listOf(Settlement("s1", "aiko", usd(4_000), SettlementDirection.THEY_PAID_ME, 3_000)),
            )
        val bal = l.balance(PersonKey.of("Aiko"), usd)!!
        assertEquals(500, bal.net.amount.valueInCents)
        assertEquals(listOf("new"), bal.openItems.map { it.sourceId })
    }

    @Test
    fun `a full payment closes every item`() {
        val l =
            ledger(
                splits = listOf(split("a", 6_000, listOf(aiko)), split("b", 4_000, listOf(aiko), at = 2_000)),
                settlements = listOf(Settlement("s1", "aiko", usd(5_000), SettlementDirection.THEY_PAID_ME, 9_000)),
            )
        val bal = l.balance(PersonKey.of("Aiko"), usd)!!
        assertEquals(0, bal.net.amount.valueInCents)
        assertTrue(bal.openItems.isEmpty())
    }

    @Test
    fun `settling the users own loan uses the I paid them direction`() {
        val l =
            ledger(
                loans = listOf(loan("Sam", 1_250, LoanDirection.I_OWE)),
                settlements = listOf(Settlement("s1", "sam", usd(1_250), SettlementDirection.I_PAID_THEM, 2_000)),
            )
        assertEquals(
            0,
            l
                .balance(PersonKey.of("Sam"), usd)!!
                .net.amount.valueInCents,
        )
    }

    @Test
    fun `a payment dated before an item does not close it`() {
        val l =
            ledger(
                loans = listOf(loan("Aiko", 1_000, at = 5_000)),
                settlements = listOf(Settlement("s1", "aiko", usd(1_000), SettlementDirection.THEY_PAID_ME, 1_000)),
            )
        assertEquals(
            1_000,
            l
                .balance(PersonKey.of("Aiko"), usd)!!
                .net.amount.valueInCents,
        )
    }

    @Test
    fun `currencies never mix for one person`() {
        val eur = CurrencyCode("EUR")
        val l =
            ledger(
                loans =
                    listOf(
                        loan("Aiko", 1_000),
                        Loan(LoanId("e"), "Aiko", Money(Amount(700), eur), LoanDirection.OWED_TO_ME),
                    ),
            )
        assertEquals(
            1_000,
            l
                .balance(PersonKey.of("Aiko"), usd)!!
                .net.amount.valueInCents,
        )
        assertEquals(
            700,
            l
                .balance(PersonKey.of("Aiko"), eur)!!
                .net.amount.valueInCents,
        )
    }

    @Test
    fun `an alias merges two spellings into one person`() {
        val l =
            ledger(
                loans = listOf(loan("Dewi", 3_000), loan("Dewi A.", 1_500)),
                aliases = mapOf(PersonKey.of("Dewi A.") to PersonKey.of("Dewi")),
            )
        assertEquals(1, l.people().size)
        assertEquals(
            4_500,
            l
                .balance(PersonKey.of("Dewi"), usd)!!
                .net.amount.valueInCents,
        )
    }

    @Test
    fun `totals split owed to you and you owe across people`() {
        val l =
            ledger(
                loans = listOf(loan("Aiko", 4_500), loan("Sam", 1_250, LoanDirection.I_OWE)),
            )
        val t = l.totals(usd)
        assertEquals(4_500, t.owedToYou.amount.valueInCents)
        assertEquals(1_250, t.youOwe.amount.valueInCents)
    }

    @Test
    fun `event balances only count open items of that event`() {
        val l =
            ledger(
                splits =
                    listOf(
                        split("bali", 6_000, listOf(aiko), event = "trip"),
                        split("other", 2_000, listOf(aiko)),
                    ),
            )
        val rows = l.eventBalances(EventId("trip"))
        assertEquals(1, rows.size)
        assertEquals(
            3_000,
            rows
                .single()
                .net.amount.valueInCents,
        )
        assertTrue(l.eventBalances(EventId("none")).isEmpty())
    }

    @Test
    fun `an alias dropped for a missing key leaves the key as is`() {
        val l = ledger(loans = listOf(loan("Aiko", 100)))
        assertEquals("Aiko", l.balance(PersonKey.of("aiko"), usd)!!.displayName)
    }

    @Test
    fun `settle amount validation refuses zero and above the open total`() {
        val l = ledger(loans = listOf(loan("Aiko", 4_500)))
        val bal = l.balance(PersonKey.of("Aiko"), usd)!!
        assertEquals(SettleCheck.Ok, PersonLedger.checkSettle(bal, 4_500))
        assertEquals(SettleCheck.Ok, PersonLedger.checkSettle(bal, 1))
        assertEquals(SettleCheck.NotPositive, PersonLedger.checkSettle(bal, 0))
        assertEquals(SettleCheck.TooMuch, PersonLedger.checkSettle(bal, 4_501))
    }

    // REQ-PRD-4 R14, C15: history in a currency with nothing open is still reachable.
    @Test
    fun `other settled items leave out the shown currency and currencies still open`() {
        fun inCurrency(
            code: String,
            at: Long,
            settled: Boolean,
        ) = loan("Aiko", at, at = at, settled = settled).copy(money = Money(Amount(at), CurrencyCode(code)))
        val l =
            ledger(
                loans =
                    listOf(
                        inCurrency("USD", 100, settled = false),
                        inCurrency("USD", 110, settled = true),
                        inCurrency("EUR", 200, settled = true),
                        inCurrency("JPY", 300, settled = true),
                        inCurrency("THB", 400, settled = false),
                        inCurrency("THB", 410, settled = true),
                    ),
            )
        assertEquals(listOf("JPY", "EUR"), l.otherSettled("aiko", usd).map { it.money.currency.code })
        assertTrue(l.otherSettled("sam", usd).isEmpty())
    }

    @Test
    fun `without a chosen currency an open balance is shown before a settled one`() {
        val eur = loan("Aiko", 200, settled = true).copy(money = Money(Amount(200), CurrencyCode("EUR")))
        val l = ledger(loans = listOf(eur, loan("Aiko", 100)))
        assertEquals("USD", l.mainBalance("aiko", null)?.currency?.code)
        assertEquals("EUR", l.mainBalance("aiko", "EUR")?.currency?.code)
        assertEquals("USD", l.mainBalance("aiko", "JPY")?.currency?.code)
        assertNull(l.mainBalance("sam", null))
    }

    private fun person(
        id: String,
        name: String,
    ) = Participant(ParticipantId(id), name)

    // REQ-SHC-3 R7, C6: one name on two bills is two people until they are saved.
    @Test
    fun `people who are not friends keep one balance per split`() {
        val l =
            ledger(
                splits =
                    listOf(
                        split("dinner", 6_000, listOf(person("s1", "Mira"))),
                        split("taxi", 3_600, listOf(person("s2", "Mira")), at = 2_000),
                    ),
            )
        assertEquals(listOf(3_000L, 1_800L), l.people().map { it.net.amount.valueInCents })
        assertEquals(
            2,
            l
                .people()
                .map { it.personKey }
                .toSet()
                .size,
        )
        assertTrue(l.people().none { it.isFriend })
        assertEquals(
            4_800,
            l
                .totals(usd)
                .owedToYou.amount.valueInCents,
        )
    }

    // REQ-SHC-3 R7, C8: the friend Mira and the other Mira.
    @Test
    fun `loans payments and answers never reach somebody who is not a friend`() {
        val l =
            ledger(
                splits =
                    listOf(
                        split("dinner", 6_000, listOf(person("s1", "Mira").copy(isFriend = true))),
                        split("taxi", 3_600, listOf(person("s2", "Mira"))),
                    ),
                loans = listOf(loan("Mira", 500)),
                settlements = listOf(Settlement("x", "mira", usd(99_900), SettlementDirection.THEY_PAID_ME, 9_000)),
                aliases = mapOf("mira" to "mirah"),
            )
        assertEquals(
            0,
            l
                .balance("mirah", usd)!!
                .net.amount.valueInCents,
        )
        val other = l.people().single { !it.isFriend }
        assertEquals(1_800, other.net.amount.valueInCents)
    }

    // REQ-SHC-3 R14, C16: what is marked as paid is the share of whoever owes.
    @Test
    fun `an item knows the share that settles it`() {
        val lena = person("lena-share", "Lena")
        val paidByMe = ledger(splits = listOf(split("a", 2_400, listOf(lena)))).people().single()
        val paidByLena = ledger(splits = listOf(split("b", 2_400, listOf(lena), payer = lena.id))).people().single()
        assertEquals("lena-share", paidByMe.items.single().shareId)
        assertEquals("me", paidByLena.items.single().shareId)
        assertTrue(!paidByLena.isOwedToYou)
    }

    @Test
    fun `two people of one name in an event are two lines`() {
        val l =
            ledger(
                splits =
                    listOf(
                        split("a", 6_000, listOf(person("s1", "Mira")), event = "trip"),
                        split("b", 2_000, listOf(person("s2", "Mira")), event = "trip"),
                    ),
            )
        assertEquals(listOf(3_000L, 1_000L), l.eventBalances(EventId("trip")).map { it.net.amount.valueInCents })
    }
}
