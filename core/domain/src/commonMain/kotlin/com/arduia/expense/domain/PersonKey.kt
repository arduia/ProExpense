package com.arduia.expense.domain

/**
 * One person across splits and loans is identified by their name with case and spacing ignored (R11).
 * A connected friend whose name another friend already has gets a key of their own, which nobody can type.
 */
object PersonKey {
    private const val MARK = '\u2063'
    private const val ACCOUNT_CHARS = 8
    private const val OPEN = "?"

    fun of(name: String): String =
        name
            .trim()
            .lowercase()
            .split(Regex("\\s+"))
            .joinToString(" ")

    fun ofAccount(
        name: String,
        accountId: String,
    ): String = of(name) + MARK + accountId.take(ACCOUNT_CHARS).lowercase()

    fun isSeparate(key: String): Boolean = MARK in key

    /** The name a key stands for, without what sets it apart. */
    fun nameIn(key: String): String = key.substringBefore(MARK)

    /** [stored] when it is a separate key for [name], otherwise the one that follows from the name. */
    fun of(
        name: String,
        stored: String?,
    ): String {
        val key = of(name)
        return if (stored != null && stored.startsWith(key + MARK)) stored else key
    }

    /** [name] carrying the key it belongs to, for lists of names; [of] gives the key back, [nameIn] the name. */
    fun tagged(
        name: String,
        key: String?,
    ): String = if (key != null && isSeparate(key)) name.trim() + MARK + key.substringAfter(MARK) else name

    fun separateIn(tag: String): String? = of(tag).takeIf { isSeparate(it) }

    /** Several friends are called [name] and the user has not said which one. */
    fun open(name: String): String = name.trim() + MARK + OPEN

    fun isOpen(tag: String): Boolean = tag.endsWith(MARK + OPEN)

    fun renamed(
        key: String,
        name: String,
    ): String = if (isSeparate(key)) of(name) + MARK + key.substringAfter(MARK) else of(name)
}
