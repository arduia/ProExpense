package com.arduia.expense.data

private const val VERSION = 1
private const val COST_TAG_BYTES = 8
private const val PERSON_TAG_BYTES = 4
private const val LINE_BYTES = 4
private const val TIME_BYTES = 6
private const val NO_AVATAR = 255
private const val FROM_FUND = 1
private const val WITH_PAYER = 2
private const val OTHER_CURRENCY = 4

/** The bytes of a [SharedContent]; anything else is refused. They are compressed and sealed by who sends them. */
object SharedContentFormat {
    sealed interface Opened {
        data class Content(
            val content: SharedContent,
        ) : Opened

        data object Newer : Opened

        data object Unusable : Opened
    }

    fun render(content: SharedContent): ByteArray = SharedContentWriter.render(content)

    fun open(bytes: ByteArray): Opened {
        val version = bytes.firstOrNull()?.toInt() ?: 0
        if (version > VERSION) return Opened.Newer
        return try {
            require(version == VERSION)
            Opened.Content(SharedContentReader.read(ByteReader(bytes, 1)))
        } catch (_: IllegalArgumentException) {
            Opened.Unusable
        }
    }
}

private object SharedContentWriter {
    private const val MAX_TITLE = 60

    fun render(content: SharedContent): ByteArray {
        val out = ByteWriter()
        out.byte(VERSION)
        out.byte(content.kind.ordinal)
        out.bytes(hex(content.costTag, COST_TAG_BYTES))
        out.number(content.atEpochMillis, TIME_BYTES)
        out.text(title(content.title))
        out.text(content.currencyCode)
        out.amount(content.spentCents)
        val lines = content.people.map { it.line }
        out.byte(lines.size)
        content.people.forEach { out.person(it) }
        out.fund(content.fund, lines)
        out.amount(content.bills.size.toLong())
        content.bills.forEach { out.bill(it, lines, content.currencyCode) }
        out.amount(content.leftOut.toLong())
        out.amount(content.leftOutDebts.size.toLong())
        content.leftOutDebts.forEach {
            out.byte(lines.indexOf(it.from))
            out.byte(lines.indexOf(it.to))
            out.amount(it.cents)
            out.text(it.currencyCode)
        }
        return out.done()
    }

    private fun ByteWriter.person(person: SharedPerson) {
        text(CardNames.clean(person.name))
        number(person.line, LINE_BYTES)
        byte(person.avatarIndex ?: NO_AVATAR)
        byte(if (person.tag == null) 0 else 1)
        person.tag?.let { bytes(hex(it, PERSON_TAG_BYTES)) }
        amount(person.putInCents)
    }

    private fun ByteWriter.fund(
        fund: SharedFund?,
        lines: List<Long>,
    ) {
        byte(if (fund == null) 0 else 1)
        if (fund == null) return
        // One more than the place, so that 0 is nobody.
        byte(lines.indexOf(fund.holder) + 1)
        amount(fund.putInCents)
        amount(fund.paidOutCents)
    }

    private fun ByteWriter.bill(
        bill: SharedBill,
        lines: List<Long>,
        currency: String,
    ) {
        val payer = bill.payer?.let(lines::indexOf)
        val isOther = bill.currencyCode != currency
        byte(
            (if (bill.isFromFund) FROM_FUND else 0) or
                (if (payer != null) WITH_PAYER else 0) or
                (if (isOther) OTHER_CURRENCY else 0),
        )
        text(title(bill.title))
        number(bill.atEpochMillis, TIME_BYTES)
        amount(bill.cents)
        if (isOther) text(bill.currencyCode)
        if (payer == null) return
        byte(payer)
        byte(bill.shares.size)
        bill.shares.forEach {
            byte(lines.indexOf(it.line))
            amount(it.cents)
            amount(it.paidCents)
        }
    }

    private fun title(text: String): String = CardNames.clean(text, MAX_TITLE).ifEmpty { "?" }

    @OptIn(ExperimentalStdlibApi::class)
    private fun hex(
        text: String,
        size: Int,
    ): ByteArray = text.hexToByteArray().also { require(it.size == size) }
}

private fun List<Long>.at(place: Int): Long = requireNotNull(getOrNull(place))

private object SharedContentReader {
    private const val MAX_PEOPLE = 60
    private const val MAX_BILLS = 2_000
    private const val CURRENCY_LENGTH = 3

    fun read(from: ByteReader): SharedContent = from.content()

    private fun ByteReader.content(): SharedContent {
        val kind = requireNotNull(SharedKind.entries.getOrNull(byte()))
        val costTag = hex(bytes(COST_TAG_BYTES))
        val at = number(TIME_BYTES)
        val title = shownText()
        val currency = currency()
        val spent = amount()
        val people = List(byte().also { require(it in 1..MAX_PEOPLE) }) { person() }
        val lines = people.map { it.line }
        require(lines.distinct().size == lines.size)
        val fund = if (flag()) fund(lines) else null
        val bills = List(count(MAX_BILLS)) { bill(lines, currency) }
        val leftOut = count(Int.MAX_VALUE)
        val debts =
            List(count(MAX_PEOPLE * MAX_PEOPLE)) {
                SharedDebt(lines.at(byte()), lines.at(byte()), amount(), currency())
            }
        require(isAtEnd)
        return SharedContent(costTag, kind, title, currency, at, people, bills, spent, fund, leftOut, debts)
    }

    private fun ByteReader.fund(lines: List<Long>): SharedFund {
        val holder = byte()
        return SharedFund(if (holder == 0) null else lines.at(holder - 1), amount(), amount())
    }

    private fun ByteReader.person(): SharedPerson {
        val name = text()
        require(CardNames.isUsable(name))
        val line = number(LINE_BYTES)
        val avatar = byte().takeIf { it != NO_AVATAR }
        val tag = if (flag()) hex(bytes(PERSON_TAG_BYTES)) else null
        return SharedPerson(line, name, avatar, tag, amount())
    }

    private fun ByteReader.bill(
        lines: List<Long>,
        currency: String,
    ): SharedBill {
        val flags = byte()
        require(flags < 2 * OTHER_CURRENCY)
        val title = shownText()
        val at = number(TIME_BYTES)
        val cents = amount()
        val ownCurrency = if (flags and OTHER_CURRENCY != 0) currency() else currency
        val isFromFund = flags and FROM_FUND != 0
        if (flags and WITH_PAYER == 0) return SharedBill(title, at, cents, ownCurrency, isFromFund = isFromFund)
        val payer = lines.at(byte())
        val shares =
            List(byte().also { require(it <= MAX_PEOPLE) }) {
                SharedShare(lines.at(byte()), amount(), amount())
            }
        return SharedBill(title, at, cents, ownCurrency, payer, shares, isFromFund)
    }

    private fun ByteReader.flag(): Boolean = byte().also { require(it <= 1) } == 1

    private fun ByteReader.count(max: Int): Int = amount().also { require(it <= max) }.toInt()

    private fun ByteReader.currency(): String =
        text().also { code -> require(code.length == CURRENCY_LENGTH && code.all { it in 'A'..'Z' }) }

    private fun ByteReader.shownText(): String =
        text().also {
            require(it.isNotBlank() && CardNames.hasOnlyVisible(it))
        }

    @OptIn(ExperimentalStdlibApi::class)
    private fun hex(bytes: ByteArray): String = bytes.toHexString()
}
