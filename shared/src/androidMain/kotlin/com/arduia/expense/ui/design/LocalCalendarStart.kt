package com.arduia.expense.ui.design

import androidx.compose.runtime.compositionLocalOf
import com.arduia.expense.date.CalendarStart

/** The user's first day of the week and month, given once by the app shell (REQ-MORE-4 R7); else the phone's region. */
val LocalCalendarStart = compositionLocalOf { CalendarStart(regionFirstDayOfWeek()) }
