package com.arduia.expense.ui.connect

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.arduia.expense.data.ContactCardFormat
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** REQ-PRD-5 R22, R31: the contact file, and what the app lets in. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ContactFilesTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val files = AndroidContactFiles(context)
    private val folder = File(context.cacheDir, "contact")

    private fun uri(text: String) = Uri.parse(text)

    @Test
    fun theFileIsCalledAsTheUser() {
        assertEquals("Ken.proexpense", contactFileName("Ken"))
        assertEquals("ACDC.proexpense", contactFileName("AC/DC"))
        assertEquals("etcpasswd.proexpense", contactFileName("../etc/passwd"))
        assertEquals("မေ.proexpense", contactFileName("မေ"))
        assertEquals("Contact.proexpense", contactFileName("..."))
    }

    @Test
    fun theNameIsReadFromTheFile_alsoOfASecondCopy() {
        assertEquals("Ken", nameInFileName("Ken.proexpense"))
        assertEquals("Ken", nameInFileName("Ken (1).proexpense"))
        assertEquals("Ken", nameInFileName("Ken.proexpense.txt"))
        assertNull(nameInFileName("holiday.pdf"))
        assertNull(nameInFileName(".proexpense"))
        assertNull(nameInFileName(null))
    }

    @Test
    fun aFileLargerThanACard_isNotReadToItsEnd() {
        val largest = ByteArray(ContactCardFormat.MAX_BYTES) { 7 }
        assertEquals(largest.size, largest.inputStream().readAtMost(ContactCardFormat.MAX_BYTES)?.size)
        assertNull((largest + 1).inputStream().readAtMost(ContactCardFormat.MAX_BYTES))
    }

    @Test
    fun onlyWhatAnotherAppHandsOver_isAccepted() {
        fun isAccepted(text: String) = AndroidContactFiles.isAcceptable(uri(text), "com.arduia.expense")
        assertTrue(isAccepted("content://com.whatsapp.provider/file/Ken.proexpense"))
        assertFalse(isAccepted("file:///data/data/com.arduia.expense/databases/main"))
        assertFalse(isAccepted("content://com.arduia.expense.fileprovider/contact/Ken.proexpense"))
        assertFalse(AndroidContactFiles.isAcceptable(null, "com.arduia.expense"))
    }

    // Any app can send an intent like the one from the activity that takes files.
    @Test
    fun theWindowChecksTheAddressAgain() {
        fun read(intent: Intent) = OpenContactActivity.contactIn(intent, context.packageName)
        val given = uri("content://other.app/1")
        val open = "com.arduia.expense.OPEN_CONTACT"
        assertEquals(given, read(Intent(open).setData(given)))
        assertNull(read(Intent(Intent.ACTION_VIEW).setData(given)))
        assertNull(read(Intent(open).setData(uri("content://${context.packageName}.fileprovider/contact/a"))))
    }

    @Test
    fun onlyTheNewestFileIsKept_andClearingRemovesIt() =
        runBlocking {
            files.write("Maya", byteArrayOf(1))
            val file = files.write("Maya B", byteArrayOf(2))
            assertEquals(listOf("Maya B.proexpense"), folder.list()?.toList())
            assertEquals(2.toByte(), file?.readBytes()?.single())
            AndroidContactFiles.clear(context)
            assertFalse(folder.exists())
        }

    @Test
    fun aFileFromAnotherApp_opensTheApp_andNothingElseDoes() {
        fun opens(
            address: String,
            type: String?,
        ): Boolean {
            val intent = Intent(Intent.ACTION_VIEW).setDataAndType(uri(address), type).addCategory(Intent.CATEGORY_DEFAULT)
            return context.packageManager.queryIntentActivities(intent, 0).any {
                it.activityInfo.name == OpenContactActivity::class.java.name
            }
        }
        assertTrue(opens("content://chat.app/1", CONTACT_MIME_TYPE))
        assertTrue(opens("content://chat.app/Ken.proexpense", "application/octet-stream"))
        assertFalse(opens("content://chat.app/holiday.pdf", "application/pdf"))
        assertFalse(opens("content://chat.app/2", "application/octet-stream"))
    }

    // The camera is Google's, and the scanner library reports nothing about its use.
    @Test
    fun theAppAsksForNoCamera_andSendsNoUsageReports() {
        val pm = context.packageManager
        val wanted =
            pm
                .getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
                .requestedPermissions
                .orEmpty()
                .toList()
        assertFalse(Manifest.permission.CAMERA in wanted)
        val services = pm.getPackageInfo(context.packageName, PackageManager.GET_SERVICES).services.orEmpty()
        assertTrue(services.none { it.name.startsWith("com.google.android.datatransport") && "Discovery" in it.name })
        assertNotNull(pm.getActivityInfo(ComponentName(context, OpenContactActivity::class.java), 0))
    }
}
