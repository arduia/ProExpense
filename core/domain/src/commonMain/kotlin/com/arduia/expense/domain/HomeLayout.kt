package com.arduia.expense.domain

/** Home's movable sections, in the standard order (REQ-HOME-4 R16). Names are stored; never rename them. */
enum class HomeSection { QuickAccess, Bills, Capture, Today, Week }

/** Quick access shortcuts, in the standard order. Names are stored; read them with [fromName]. */
enum class HomeShortcut {
    Reports,
    Debt,
    Split,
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

/** What the main card opens on (REQ-HOME-4 R20). */
enum class HomeMainCardChoice { Automatic, MyMonth, CurrentPlan }

/** How the user arranged Home (REQ-HOME-4 R20–R24). Pure; the platform only stores the names. */
data class HomeLayout(
    val sections: List<HomeSection> = HomeSection.entries,
    val shortcuts: List<HomeShortcut> = standardShortcuts,
    val mainCard: HomeMainCardChoice = HomeMainCardChoice.Automatic,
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
        val standardShortcuts =
            listOf(HomeShortcut.Reports, HomeShortcut.Debt, HomeShortcut.Split, HomeShortcut.Friends)

        /**
         * Reads stored names. Unknown and repeated names are dropped, a section in neither list goes to its
         * standard place, and no usable shortcut means the standard four. Null means never saved.
         */
        fun fromNames(
            order: List<String>?,
            hidden: List<String>?,
            shortcuts: List<String>?,
            mainCard: String?,
        ): HomeLayout {
            val off = hidden.orEmpty().toSet()
            val shown =
                order
                    .orEmpty()
                    .toKnown(HomeSection.entries)
                    .filter { it.name !in off }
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
                        .ifEmpty { standardShortcuts },
                mainCard =
                    HomeMainCardChoice.entries.firstOrNull { it.name == mainCard } ?: HomeMainCardChoice.Automatic,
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
