package com.arduia.expense.storage.repository

import com.arduia.expense.domain.Friend
import com.arduia.expense.domain.PersonKey
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

internal data class FriendRow(
    val id: String,
    val name: String,
    val avatarIndex: Int?,
    val phone: String?,
    val email: String?,
    val note: String?,
    val separateKey: String? = null,
) {
    val key: String get() = PersonKey.of(name, separateKey)
}

/** CSV of saved friends for export (REQ-PRD-3 R12) and Drive sync; pictures go in [photosToCsv], export only. */
@OptIn(ExperimentalEncodingApi::class)
internal object FriendCsv {
    const val HEADER = "id,name,avatar_index,phone,email,note"
    const val PHOTO_HEADER = "id,jpeg_base64"
    private const val FRIEND_COLUMNS = 6
    private const val PHOTO_COLUMNS = 2

    private fun quote(value: Any?): String = "\"" + (value ?: "").toString().replace("\"", "\"\"") + "\""

    private fun line(values: List<Any?>) = values.joinToString(",") { quote(it) }

    fun toCsv(
        friends: List<Friend>,
        stamps: Map<String, Long>? = null,
    ): String {
        val withKeys = stamps == null && friends.any { it.separateKey != null }
        val header =
            when {
                withKeys -> "$HEADER,${PeopleCsv.PERSON_KEY}"
                stamps == null -> HEADER
                else -> "$HEADER,${PeopleCsv.UPDATED_AT}"
            }
        val rows =
            friends.map {
                val base = listOf(it.id, it.name, it.avatarIndex, it.phone, it.email, it.note)
                val last =
                    when {
                        withKeys -> listOf(it.key)
                        stamps == null -> emptyList()
                        else -> listOf(stamps[it.id] ?: 0L)
                    }
                line(base + last)
            }
        return (listOf(header) + rows).joinToString("\n")
    }

    fun parse(content: String): List<FriendRow> {
        val keyAt = PeopleCsv.columnOf(PeopleCsv.PERSON_KEY, content)
        return splitCsvRecords(content).drop(1).filter { it.isNotBlank() }.mapNotNull { raw ->
            val f = parseCsvLine(raw)
            if (f.size < FRIEND_COLUMNS || f[0].isEmpty() || f[1].isBlank()) {
                null
            } else {
                FriendRow(
                    id = f[0],
                    name = f[1],
                    avatarIndex = f[2].toIntOrNull(),
                    phone = f[3].ifEmpty { null },
                    email = f[4].ifEmpty { null },
                    note = f[5].ifEmpty { null },
                    separateKey = f.getOrNull(keyAt)?.takeIf(PersonKey::isSeparate),
                )
            }
        }
    }

    fun photosToCsv(photos: Map<String, ByteArray>): String =
        (listOf(PHOTO_HEADER) + photos.map { (id, jpeg) -> line(listOf(id, Base64.encode(jpeg))) }).joinToString("\n")

    fun parsePhotos(content: String): Map<String, ByteArray> =
        splitCsvRecords(content)
            .drop(1)
            .filter { it.isNotBlank() }
            .mapNotNull { raw ->
                val f = parseCsvLine(raw)
                if (f.size < PHOTO_COLUMNS) null else runCatching { f[0] to Base64.decode(f[1]) }.getOrNull()
            }.toMap()
}
