package com.arduia.expense.di

import android.content.Context
import com.arduia.expense.ui.connect.AndroidContactFiles
import com.arduia.expense.ui.connect.CodeScanner
import com.arduia.expense.ui.connect.ContactFiles
import com.arduia.expense.ui.connect.GoogleCodeScanner
import org.koin.dsl.module

val connectModule =
    module {
        // Each opens a window above the activity it is made for.
        factory<CodeScanner> { (activity: Context) -> GoogleCodeScanner(activity) }
        factory<ContactFiles> { (activity: Context) -> AndroidContactFiles(activity) }
    }
