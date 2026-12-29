package com.arduia.expense.ui.more

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

/** The app in the store it can be updated from: the store app, else its page in a browser. */
internal object StorePage {
    fun open(context: Context) {
        val app = "details?id=${context.packageName}"
        listOf("market://$app", "https://play.google.com/store/apps/$app").firstOrNull { context.tryOpen(it) }
    }

    private fun Context.tryOpen(address: String): Boolean =
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(address)))
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
}
