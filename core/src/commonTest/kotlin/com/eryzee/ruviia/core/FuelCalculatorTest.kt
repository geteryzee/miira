package com.eryzee.ruviia.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FuelCalculatorTest {
    @Test
    fun estimatesLitersUsingConfiguredPriceWithoutFloatingPointMoney() {
        assertEquals(2_000L, estimateLitersMilli(amountRupiah = 30_000L, pricePerLiter = 15_000L))
        assertNull(estimateLitersMilli(amountRupiah = 30_000L, pricePerLiter = null))
        assertNull(estimateLitersMilli(amountRupiah = 30_000L, pricePerLiter = 0L))
    }

    @Test
    fun calculatesDistancePerLiterBetweenFullFills() {
        assertEquals(
            40_000L,
            calculateFuelEfficiencyMilliKmPerLiter(
                previousFullOdometerKm = 12_000L,
                currentFullOdometerKm = 12_160L,
                litersBetweenFillsMilli = 4_000L,
            ),
        )
        assertNull(calculateFuelEfficiencyMilliKmPerLiter(12_160L, 12_000L, 4_000L))
    }

    @Test
    fun choosesTheLatestFuelPriceEffectiveOnTheTransactionDate() {
        val history = listOf(
            FuelPrice("2026-01-01", 10_000L),
            FuelPrice("2026-06-01", 15_000L),
        )

        assertEquals(10_000L, fuelPriceAt("2026-05-01", history))
        assertEquals(15_000L, fuelPriceAt("2026-12-06", history))
        assertEquals(null, fuelPriceAt("2025-12-31", history))
    }
}
