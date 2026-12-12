package com.arduia.expense.feature.logging.capture

/** Built-in category guessed from a spoken word or a shop name (US-LOG-9 FR 2, D26). */
internal object CategoryKeywords {
    private val byCategory =
        mapOf(
            "food" to
                setOf(
                    "lunch",
                    "dinner",
                    "breakfast",
                    "brunch",
                    "coffee",
                    "tea",
                    "food",
                    "meal",
                    "snack",
                    "snacks",
                    "restaurant",
                    "cafe",
                    "pizza",
                    "burger",
                    "groceries",
                    "grocery",
                    "supermarket",
                    "mart",
                    "market",
                    "bakery",
                ),
            "transport" to
                setOf(
                    "taxi",
                    "cab",
                    "bus",
                    "train",
                    "uber",
                    "grab",
                    "fuel",
                    "gas",
                    "petrol",
                    "parking",
                    "metro",
                    "fare",
                    "transport",
                    "subway",
                ),
            "shopping" to setOf("shopping", "clothes", "shoes", "shirt", "store", "mall"),
            "bills" to setOf("rent", "bill", "bills", "electricity", "water", "internet", "phone", "subscription"),
            "health" to setOf("doctor", "medicine", "pharmacy", "hospital", "clinic", "health", "gym", "dentist"),
            "entertainment" to setOf("movie", "movies", "cinema", "game", "games", "concert", "netflix", "music"),
        )

    fun categoryFor(word: String): String? = byCategory.entries.firstOrNull { word in it.value }?.key

    fun firstCategory(words: List<String>): String? = words.firstNotNullOfOrNull { categoryFor(it) }
}
