package com.arduia.expense.ui.shell

import org.junit.Assert.assertEquals
import org.junit.Test

/** REQ-PLN-5 state matrix: opening an expense by link goes loading → content, with no blank page. */
class RecordRouteTest {
    @Test
    fun itLoadsUntilTheRecordArrivesThenShowsIt() {
        val steps = listOf(false to true, true to true, true to false)

        val seen = steps.map { (found, loading) -> recordRouteView(found, loading) }

        assertEquals(listOf(RecordRouteView.Loading, RecordRouteView.Content, RecordRouteView.Content), seen)
    }

    @Test
    fun aRecordThatIsGoneOnceEverythingIsReadClosesThePage() {
        assertEquals(RecordRouteView.Gone, recordRouteView(found = false, recordsLoading = false))
    }
}
