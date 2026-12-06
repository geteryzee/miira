package com.eryzee.ruviia.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CategoryGuesserTest {
    @Test
    fun guessesTheEarliestMatchingKeywordAndIgnoresPartialWords() {
        assertEquals("bensin", CategoryGuesser.guess("isi bensin setelah makan")?.id)
        assertEquals("parkir", CategoryGuesser.guess("parkir mall")?.id)
        assertNull(CategoryGuesser.guess("baksox"))
    }

    @Test
    fun guessesSuggestedCategoriesWithoutMergingCoffeeIntoMeals() {
        assertEquals("kopi", CategoryGuesser.guess("beli kopi 25k")?.id)
        assertEquals("makan", CategoryGuesser.guess("bakso 15rb")?.id)
        assertEquals("produk-digital", CategoryGuesser.guess("digital produk 30rb")?.id)
        assertEquals("langganan-subskripsi", CategoryGuesser.guess("bayar subkripsi bulanan")?.id)
        assertEquals("lain-lain", CategoryGuesser.guess("lainnya 10rb")?.id)
        assertEquals("transport", CategoryGuesser.guess("naik kereta 5rb")?.id)
    }

    @Test
    fun keepsDailyBudgetFlagsForSuggestedCategories() {
        val dailyCategories = CategoryGuesser.defaultCategories
            .filter { it.daily }
            .map(Category::id)
            .toSet()

        assertTrue("kopi" in dailyCategories)
        assertTrue("transport" in dailyCategories)
        assertFalse("produk-digital" in dailyCategories)
        assertFalse("langganan-subskripsi" in dailyCategories)
        assertFalse("lain-lain" in dailyCategories)
    }
}
