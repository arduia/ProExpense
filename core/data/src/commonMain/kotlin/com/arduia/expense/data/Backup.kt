package com.arduia.expense.data

/** The files of an exported ZIP (REQ-MORE-5 R17, R18). What the export gains is added here, or import skips it. */
object BackupEntries {
    const val EXPENSES = "expenses.csv"
    const val CATEGORIES = "categories.csv"
    const val REPEATING_BILLS = "repeat_rules.csv"
    const val PLANS = "plans.csv"
    const val LOANS = "debts.csv"
    const val SHARED_COSTS = "shared_costs.csv"
    const val PAYBACKS = "settlements.csv"
    const val FRIENDS = "friends.csv"
    const val SETTINGS = "settings.csv"
    const val PROFILE = "profile.csv"
    const val FRIEND_ACCOUNTS = "friend_accounts.csv"

    /** What friends shared, as it was last seen. */
    const val RECEIVED_COSTS = "received_costs.csv"

    /** A column of [SHARED_COSTS] that is only there when somebody paid a part (REQ-PRD-6 R12). */
    const val PAID_COLUMN = "paid_cents_json"

    /** Addresses and keys of what is shared: only in a backup with a password (REQ-PRD-6 C29). */
    const val SHARING = "sharing.csv"
    const val SHARING_PEOPLE = "sharing_people.csv"
    const val RECEIVED_KEYS = "received_keys.csv"
    val ONLY_LOCKED = setOf(SHARING, SHARING_PEOPLE, RECEIVED_KEYS)

    /** True when an app from before REQ-PRD-6 would leave something out without a word. */
    fun needNewApp(files: Map<String, String>): Boolean =
        files.keys.any { it == RECEIVED_COSTS || it in ONLY_LOCKED } ||
            PAID_COLUMN in files[SHARED_COSTS].orEmpty().substringBefore('\n')

    /** Holds the secret key, so it is only in a backup with a password, and read only from one. */
    const val ACCOUNT = "account.json"

    val SETTINGS_AND_PROFILE = setOf(SETTINGS, PROFILE)

    /** Everything a full export writes. */
    val GROUPED =
        setOf(
            EXPENSES,
            CATEGORIES,
            REPEATING_BILLS,
            PLANS,
            LOANS,
            SHARED_COSTS,
            PAYBACKS,
            FRIENDS,
            FRIEND_ACCOUNTS,
            RECEIVED_COSTS,
            "person_aliases.csv",
            "friend_photos.csv",
            "plan_items.csv",
            "plan_people.csv",
            "plan_fund.csv",
            "plan_fund_payments.csv",
            "plan_categories.csv",
            "plan_rates.csv",
        ) + SETTINGS_AND_PROFILE + ONLY_LOCKED
}

/** What a backup holds, counted before anything is imported. */
data class BackupContents(
    val expenses: Int = 0,
    val repeatingBills: Int = 0,
    val plans: Int = 0,
    val loans: Int = 0,
    /** Shared costs and paybacks. */
    val sharedCosts: Int = 0,
    val friends: Int = 0,
    /** Only the user's own. */
    val categories: Int = 0,
    val hasSettings: Boolean = false,
) {
    val entries: Int get() = expenses + repeatingBills + plans + loans + sharedCosts + friends + categories

    operator fun minus(other: BackupContents) =
        BackupContents(
            expenses = expenses - other.expenses,
            repeatingBills = repeatingBills - other.repeatingBills,
            plans = plans - other.plans,
            loans = loans - other.loans,
            sharedCosts = sharedCosts - other.sharedCosts,
            friends = friends - other.friends,
            categories = categories - other.categories,
            hasSettings = hasSettings,
        )
}

/** A backup beside what is on this phone (REQ-IE-2 R13). */
data class BackupComparison(
    /** Not on this phone, or deleted there: what a restore adds. */
    val new: BackupContents,
    /** Stay as they are on this phone. */
    val alreadyHere: BackupContents,
    val unreadable: BackupContents,
) {
    val hasSettings: Boolean get() = new.hasSettings
}

/** What a restore did (REQ-IE-2 R17). */
data class RestoreSummary(
    val added: BackupContents,
    val alreadyHere: BackupContents,
    val withSettings: Boolean,
)
