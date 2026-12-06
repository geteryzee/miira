package com.eryzee.ruviia.core

data class Category(
    val id: String,
    val name: String,
    val keywords: List<String>,
    val daily: Boolean,
)

object CategoryGuesser {
    val defaultCategories: List<Category> = listOf(
        Category("makan", "Makan", listOf("makan", "bakso", "nasi"), daily = true),
        Category("kopi", "Kopi", listOf("kopi"), daily = true),
        Category("jajan", "Jajan", listOf("jajan", "snack", "cemilan"), daily = true),
        Category("transport", "Transport", listOf("ojol", "angkot", "bus", "kereta"), daily = true),
        Category("bensin", "Bensin", listOf("bensin", "bbm", "pertalite", "pertamax"), daily = true),
        Category("parkir", "Parkir", listOf("parkir"), daily = true),
        Category(
            "produk-digital",
            "Produk Digital",
            listOf("produk digital", "digital produk", "digital"),
            daily = false,
        ),
        Category(
            "langganan-subskripsi",
            "Langganan & Subskripsi",
            listOf("langganan", "subskripsi", "subkripsi"),
            daily = false,
        ),
        Category("lain-lain", "Lain-lain", listOf("lain-lain", "lainnya"), daily = false),
    )

    fun guess(text: String, categories: List<Category> = defaultCategories): Category? {
        val normalized = text.lowercase()
        return categories
            .flatMap { category -> category.keywords.map { keyword -> category to keyword.lowercase() } }
            .mapNotNull { (category, keyword) ->
                val index = normalized.indexOfWord(keyword)
                if (index >= 0) Triple(index, category.id, category) else null
            }
            .minWithOrNull(compareBy<Triple<Int, String, Category>> { it.first }.thenBy { it.second })
            ?.third
    }

    private fun String.indexOfWord(word: String): Int {
        var fromIndex = 0
        while (fromIndex < length) {
            val index = indexOf(word, fromIndex)
            if (index < 0) return -1
            val beforeIsBoundary = index == 0 || !this[index - 1].isLetterOrDigit()
            val end = index + word.length
            val afterIsBoundary = end == length || !this[end].isLetterOrDigit()
            if (beforeIsBoundary && afterIsBoundary) return index
            fromIndex = index + 1
        }
        return -1
    }
}
