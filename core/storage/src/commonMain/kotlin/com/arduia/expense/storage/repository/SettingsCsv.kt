package com.arduia.expense.storage.repository

import com.arduia.expense.domain.ProfilePicture
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/** `settings.csv` in a backup (REQ-MORE-5 R17): one row for each setting that has a value. */
internal object SettingsCsv {
    private val columns = listOf("id", "value")

    fun toCsv(values: Map<String, String>): String = csvOf(columns, values.map { (id, value) -> listOf(id, value) })

    fun parse(content: String): Map<String, String> {
        val rows = parseRows(content) { it.getValue("id") to it.getValue("value") }
        return rows.items.toMap()
    }
}

internal class SavedProfile(
    val name: String,
    /** Null when the backup has none: the picture on the phone stays. */
    val picture: ProfilePicture?,
)

/** `profile.csv` in a backup: one row. */
@OptIn(ExperimentalEncodingApi::class)
internal object ProfileCsv {
    private val columns = listOf("name", "avatar_index", "jpeg_base64")

    fun toCsv(
        name: String,
        picture: ProfilePicture,
    ): String {
        val avatar = (picture as? ProfilePicture.Avatar)?.index
        val jpeg = (picture as? ProfilePicture.Photo)?.jpeg?.let { Base64.encode(it) }
        return csvOf(columns, listOf(listOf(name, avatar, jpeg)))
    }

    fun parse(content: String): SavedProfile? =
        parseRows(content) { row ->
            val jpeg = row["jpeg_base64"].orEmpty()
            val avatar = row["avatar_index"]?.toIntOrNull()
            val picture =
                when {
                    jpeg.isNotEmpty() -> ProfilePicture.Photo(Base64.decode(jpeg))
                    avatar != null -> ProfilePicture.Avatar(avatar)
                    else -> null
                }
            SavedProfile(row["name"].orEmpty(), picture)
        }.items.firstOrNull()
}
