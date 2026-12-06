package com.eryzee.ruviia.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CategoryGuesserTest {
    @Test
    fun guessesTheEarliestMatchingKeywordAndIgnoresPartialWords() {
        assertEquals("bensin", CategoryGuesser.guess("isi bensin setelah makan")?.id)
        assertEquals("parkir", CategoryGuesser.guess("parkir mall")?.id)
        assertNull(CategoryGuesser.guess("baksox"))
    }
}
