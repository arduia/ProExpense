package com.arduia.expense.ui.shell

/** What an expense opened by link shows. It is never blank while records are still being read. */
internal enum class RecordRouteView { Loading, Content, Gone }

internal fun recordRouteView(
    found: Boolean,
    recordsLoading: Boolean,
): RecordRouteView =
    when {
        found -> RecordRouteView.Content
        recordsLoading -> RecordRouteView.Loading
        else -> RecordRouteView.Gone
    }
