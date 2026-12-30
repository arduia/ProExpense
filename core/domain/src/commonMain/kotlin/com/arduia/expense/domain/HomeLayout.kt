package com.arduia.expense.domain

/**
 * Home's movable sections, in the standard order (REQ-UI-6 R2). Names are stored; never rename them, and
 * never reuse "Capture", the removed voice and photo section.
 */
enum class HomeSection { QuickAccess, Bills, Week, Today }

/** Quick access shortcuts, in the standard order. Names are stored, so Loans is still [Debt]. */
enum class HomeShortcut {
    Reports,
    Split,
    Debt,
    Friends,
    RecordLoan,
    Categories,
    SearchJournal,
    ;

    companion object {
        /** Saved by versions that offered Plans here; Friends took its place (REQ-HOME-4 R23). */
        private const val PLANS = "Events"

        fun fromName(name: String): HomeShortcut? = if (name == PLANS) Friends else entries.find { it.name == name }
    }
}

/** What the main card opens on (REQ-UI-6 R3, R4). A saved "Automatic" from earlier versions reads as [MyMonth]. */
enum class HomeMainCardChoice { MyMonth, CurrentPlan }

/** How the user arranged Home (REQ-HOME-4 R20–R24). Pure; the platform only stores the names. */
data class HomeLayout(
    val sections: List<HomeSection> = HomeSection.entries,
    val shortcuts: List<HomeShortcut> = standardShortcuts,
    val mainCard: HomeMainCardChoice = HomeMainCardChoice.MyMonth,
) {
    val hiddenSections: List<HomeSection> get() = HomeSection.entries.filter { it !in sections }
    val availableShortcuts: List<HomeShortcut> get() = HomeShortcut.entries.filter { it !in shortcuts }
    val canAddShortcut: Boolean get() = shortcuts.size < MAX_SHORTCUTS

    fun toggle(section: HomeSection): HomeLayout = copy(sections = sections.toggled(section))

    fun moveSection(
        from: Int,
        to: Int,
    ): HomeLayout = copy(sections = sections.moved(from, to))

    /** The last shortcut stays, and a fifth is not added (R23). */
    fun toggle(shortcut: HomeShortcut): HomeLayout =
        when {
            shortcut in shortcuts -> if (shortcuts.size == 1) this else copy(shortcuts = shortcuts - shortcut)
            canAddShortcut -> copy(shortcuts = shortcuts + shortcut)
            else -> this
        }

    fun moveShortcut(
        from: Int,
        to: Int,
    ): HomeLayout = copy(shortcuts = shortcuts.moved(from, to))

    companion object {
        const val MAX_SHORTCUTS = 4

        /** Week stands above Today (REQ-UI-6 R2). */
        private const val WEEK_FIRST_VERSION = 2

        /** Split stands before Loans (REQ-UI-7 R7). Each order has its own limit, so one never moves the other. */
        private const val SPLIT_FIRST_VERSION = 3

        /** Saved with every layout, so a later change of the standard knows which one was in use. */
        const val ORDER_VERSION = SPLIT_FIRST_VERSION

        val standardShortcuts =
            listOf(HomeShortcut.Reports, HomeShortcut.Split, HomeShortcut.Debt, HomeShortcut.Friends)

        private val oldStandardShortcuts =
            listOf(HomeShortcut.Reports, HomeShortcut.Debt, HomeShortcut.Split, HomeShortcut.Friends)

        private val oldStandardOrder =
            listOf(
                HomeSection.QuickAccess,
                HomeSection.Bills,
                HomeSection.Today,
                HomeSection.Week,
            )

        /**
         * Reads stored names. Unknown and repeated names are dropped, a section in neither list goes to its
         * standard place, and no usable shortcut means the standard four. Null means never saved.
         *
         * Every change saves the whole layout, so an order that is still the standard of its [savedVersion] was
         * not chosen and moves to the new one: sections by REQ-UI-6 R5, shortcuts by REQ-UI-7 R8.
         */
        fun fromNames(
            order: List<String>?,
            hidden: List<String>?,
            shortcuts: List<String>?,
            mainCard: String?,
            savedVersion: Int = ORDER_VERSION,
        ): HomeLayout {
            val isOldOrder = savedVersion < WEEK_FIRST_VERSION
            val isOldShortcutOrder = savedVersion < SPLIT_FIRST_VERSION
            val off = hidden.orEmpty().toSet()
            val shown =
                order
                    .orEmpty()
                    .toKnown(HomeSection.entries)
                    .filter { it.name !in off }
                    .let { if (isOldOrder && it == oldStandardOrder.filter(it::contains)) it.sorted() else it }
                    .toMutableList()
            HomeSection.entries.filter { it !in shown && it.name !in off }.forEach { missing ->
                shown.add(standardPlace(missing, shown), missing)
            }
            return HomeLayout(
                sections = shown,
                shortcuts =
                    shortcuts
                        .orEmpty()
                        .mapNotNull { HomeShortcut.fromName(it.trim()) }
                        .distinct()
                        .take(MAX_SHORTCUTS)
                        .let { if (isOldShortcutOrder && it == oldStandardShortcuts) standardShortcuts else it }
                        .ifEmpty { standardShortcuts },
                mainCard =
                    HomeMainCardChoice.entries.firstOrNull { it.name == mainCard } ?: HomeMainCardChoice.MyMonth,
            )
        }

        /** Right after the closest section that comes before it in the standard order. */
        private fun standardPlace(
            section: HomeSection,
            shown: List<HomeSection>,
        ): Int = shown.indexOfLast { it < section } + 1

        private fun <T : Enum<T>> List<String>.toKnown(all: List<T>): List<T> =
            mapNotNull { name -> all.firstOrNull { it.name == name.trim() } }.distinct()

        private fun <T> List<T>.moved(
            from: Int,
            to: Int,
        ): List<T> =
            if (from !in indices || to !in indices || from == to) {
                this
            } else {
                toMutableList().apply { add(to, removeAt(from)) }
            }
    }
}

private fun <T> List<T>.toggled(item: T): List<T> = if (item in this) this - item else this + item
