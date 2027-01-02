package com.arduia.expense.ui.connect

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import com.arduia.expense.ui.MainActivity

/**
 * Takes a friend's file from another app and hands it to the one window of the app, which shows it after the PIN.
 * Without it every opened file would start the app a second time inside the other app.
 */
class OpenContactActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uri = intent?.data
        if (AndroidContactFiles.isAcceptable(uri, packageName)) {
            startActivity(
                Intent(this, MainActivity::class.java)
                    .setAction(OPEN)
                    .setData(uri)
                    .addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP or
                            Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    ),
            )
        }
        finish()
    }

    companion object {
        private const val OPEN = "com.arduia.expense.OPEN_CONTACT"

        /** The file in an intent of this activity. Any app can send one like it, so the address is checked again. */
        fun contactIn(
            intent: Intent?,
            packageName: String,
        ): Uri? =
            intent
                ?.takeIf { it.action == OPEN }
                ?.data
                ?.takeIf { AndroidContactFiles.isAcceptable(it, packageName) }
    }
}
