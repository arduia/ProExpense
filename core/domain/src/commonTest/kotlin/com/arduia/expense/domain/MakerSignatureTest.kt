package com.arduia.expense.domain

import kotlin.test.Test
import kotlin.test.assertEquals

// REQ-SYNC-3 R16, C17, C18.
class MakerSignatureTest {
    @Test
    fun theSameSourceAlwaysGivesTheSameId_andAnyOtherSourceAnotherOne() {
        val rent = RepeatRuleId("rent")
        assertEquals(MakerSignature.bill(rent, 20_400), MakerSignature.bill(rent, 20_400))
        val all =
            listOf(
                MakerSignature.bill(rent, 20_400),
                MakerSignature.bill(rent, 20_431),
                MakerSignature.bill(RepeatRuleId("gym"), 20_400),
                MakerSignature.planItem("rent"),
                MakerSignature.typed("rent"),
            )
        assertEquals(all.size, all.toSet().size)
    }

    // Released values: a changed formula would log one bill twice between two app versions.
    @Test
    fun theFormulasNeverChange() {
        assertEquals("6616f41182934214cdf796154415f7e3", MakerSignature.bill(RepeatRuleId("rent"), 20_400).value)
        assertEquals("3566e651ae2990ebc147bcf0790fafc6", MakerSignature.planItem("item-1").value)
        assertEquals("3c55bae3cc8da30f11085caad1b77e51", MakerSignature.typed("form-1").value)
    }
}
