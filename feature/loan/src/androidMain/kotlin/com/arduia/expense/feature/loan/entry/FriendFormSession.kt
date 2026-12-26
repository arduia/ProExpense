package com.arduia.expense.feature.loan.entry

import androidx.compose.runtime.Stable
import com.arduia.expense.data.FriendRepository
import com.arduia.expense.feature.loan.FriendFormController

/**
 * What is typed and picked in an open New friend form. Held above the PIN lock it survives choosing a photo,
 * which sends the app to the background and locks it.
 */
@Stable
class FriendFormSession internal constructor(
    private val repository: FriendRepository,
) {
    internal var controller: FriendFormController? = null
        private set
    private var opening: Int? = null
    internal var launchPhotoPicker: () -> Unit = {}

    internal fun controllerFor(
        opening: Int,
        initialName: String,
    ): FriendFormController =
        controller?.takeIf { this.opening == opening }
            ?: FriendFormController(repository, initialName = initialName).also {
                controller = it
                this.opening = opening
            }
}
