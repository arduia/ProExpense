package com.arduia.expense.storage.repository

import com.arduia.expense.data.AccountFile
import com.arduia.expense.data.AccountUpload
import com.arduia.expense.data.KeyVault
import com.arduia.expense.data.SecretKeys
import com.arduia.expense.domain.Account
import com.arduia.expense.domain.AccountKey
import kotlin.io.encoding.Base64

/** The files of one account, read. A file that is damaged or belongs to another account takes no part. */
internal class AccountJoin(
    private val vault: KeyVault,
    files: List<AccountFile>,
) {
    private class Opened(
        val fileId: String,
        val saved: SavedAccount,
        /** The one whose secret half is in the file. */
        val key: AccountKey,
    )

    private val opened =
        files.mapNotNull { file ->
            val saved = SavedAccount.parse(file.text)
            val own = saved?.let { vault.publicKeysOf(it.secret)?.text() }
            val key = saved?.account?.keys?.firstOrNull { it.publicKey == own }
            if (saved != null && key != null) Opened(file.id, saved, key) else null
        }

    /** Two phones may both have begun an account; the earlier one stays. */
    private val first =
        opened.firstOrNull { it.key.isFirst && idOf(listOf(it.key)) == it.saved.account.id }

    val id: String? get() = first?.saved?.account?.id
    val secret: SecretKeys? get() = first?.saved?.secret
    val firstKey: String? get() = first?.key?.publicKey

    /** The settings in the files are not older than those of [account]. */
    fun holds(account: Account): Boolean = first != null && first.saved.account.changedAtEpochMillis >= account.changedAtEpochMillis

    fun missing(
        here: Account,
        mine: SecretKeys,
        now: Long,
        summary: String?,
    ): AccountUpload? {
        val key = checkNotNull(vault.publicKeysOf(mine)).text()
        val replaced = opened.firstOrNull { it.key.publicKey == key }
        val saved = first?.saved?.account
        val text =
            when {
                saved == null -> SavedAccount(here, mine)
                saved.id == here.id ->
                    // Only the first key's file speaks for the account, and only a phone that has it can write it.
                    SavedAccount(here, mine).takeIf {
                        key == firstKey && here.changedAtEpochMillis > saved.changedAtEpochMillis
                    }
                replaced != null && isProven(replaced.key, saved.id) -> null
                else -> SavedAccount(Account(saved.id, keys = listOf(joined(here, key, mine, now, summary))), mine)
            }
        return text?.let { AccountUpload(replaced?.fileId, it.render()) }
    }

    private fun joined(
        here: Account,
        key: String,
        mine: SecretKeys,
        now: Long,
        summary: String?,
    ): AccountKey {
        val about = joinProofText(checkNotNull(id), firstKey, key)
        val proof = listOf(checkNotNull(secret), mine).map { checkNotNull(vault.signWith(it, about)) }
        val added = here.keys.firstOrNull { it.publicKey == key }
        return AccountKey(
            publicKey = key,
            isFirst = false,
            addedAtEpochMillis = now,
            addedSummary = summary ?: added?.addedSummary,
            proof = proof.joinToString(SEPARATOR) { Base64.UrlSafe.encode(it) },
        )
    }

    private fun isProven(
        key: AccountKey,
        accountId: String,
    ): Boolean {
        val signers = listOf(firstKey, key.publicKey).map { it?.let(::signingKeyIn) }
        val signatures =
            key.proof
                .orEmpty()
                .split(SEPARATOR)
                .map(::decoded)
        val about = joinProofText(accountId, firstKey, key.publicKey)
        return !key.isFirst &&
            signatures.size == signers.size &&
            signers.zip(signatures).all { (signer, signature) ->
                signer != null && signature != null && vault.isSignedBy(signer, about, signature)
            }
    }

    private fun decoded(text: String): ByteArray? =
        try {
            Base64.UrlSafe.decode(text)
        } catch (_: IllegalArgumentException) {
            null
        }

    /** What this phone holds once it takes the account over; a newer setting made [here] stays. */
    fun merged(here: Account?): Account? {
        val saved = first?.saved?.account ?: return null
        val isSame = here?.id == saved.id
        val known =
            opened.map { it.key } + first.saved.account.keys +
                here
                    ?.keys
                    .orEmpty()
                    .takeIf { isSame }
                    .orEmpty()
        val keys =
            known
                .filter { it.publicKey == firstKey || isProven(it, saved.id) }
                .distinctBy { it.publicKey }
                .sortedWith(compareBy({ !it.isFirst }, { it.addedAtEpochMillis }, { it.publicKey }))
        val newest = if (isSame && here.changedAtEpochMillis > saved.changedAtEpochMillis) here else saved
        return newest.copy(keys = keys, keptFrom = null, keptAmounts = null)
    }

    companion object {
        /** Between the signature of the first key and that of the key that joined. */
        const val SEPARATOR = "."
    }
}

/** What both keys sign when a phone's own account joins the one of the cloud. */
internal fun joinProofText(
    accountId: String,
    firstKey: String?,
    key: String,
) = "proexpense-join-v1|$accountId|$firstKey|$key".encodeToByteArray()
