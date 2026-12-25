package com.arduia.expense.feature.sync.profile

internal const val PROFILE_NAME_LIMIT = 30
private const val HTTPS = "https://"
private const val PHOTO_HOST = "googleusercontent.com"
private val PHOTO_SIZE = Regex("=s\\d+(-c)?$")

/** The first name, else the full name; one above the limit is left out rather than cut (REQ-ONB-2 R5). */
internal fun profileNameFrom(identity: GoogleIdentity): String =
    listOf(identity.givenName, identity.displayName)
        .firstOrNull { !it.isNullOrBlank() }
        ?.trim()
        ?.takeIf { it.length <= PROFILE_NAME_LIMIT }
        .orEmpty()

/** Google's own picture host over HTTPS only, in the larger size when the address names one (R21). */
fun googlePhotoAddress(url: String): String? {
    if (!url.startsWith(HTTPS)) return null
    val host = url.removePrefix(HTTPS).substringBefore('/')
    val isGoogle = host == PHOTO_HOST || host.endsWith(".$PHOTO_HOST")
    val hasOnlyHostCharacters = host.all { it.isLetterOrDigit() || it == '.' || it == '-' }
    return url.replace(PHOTO_SIZE, "=s512-c").takeIf { isGoogle && hasOnlyHostCharacters }
}
