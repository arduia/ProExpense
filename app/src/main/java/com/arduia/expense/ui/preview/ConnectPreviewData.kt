package com.arduia.expense.ui.preview

import com.arduia.expense.ui.connect.ConnectPerson
import com.arduia.expense.ui.connect.ConnectUi

/** As long as a real code, so its squares have their real size. */
internal val previewCodeText = "PROEXPENSE".repeat(36)

internal val previewFound =
    ConnectUi.Found(name = "Ken", offered = ConnectPerson("ken", "Ken", "2 splits, 1 loan"), isNew = false)

internal val previewPeople =
    listOf(
        ConnectPerson("kenji", "Kenji", "1 loan"),
        ConnectPerson("min", "Min", "No splits or loans yet"),
        ConnectPerson("tom", "Tom", "Settled"),
    )
