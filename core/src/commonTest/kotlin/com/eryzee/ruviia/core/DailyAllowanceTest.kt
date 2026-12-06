package com.eryzee.ruviia.core

import kotlin.test.Test
import kotlin.test.assertEquals

class DailyAllowanceTest {
    @Test
    fun calculatesRemainingAllowanceIncludingCarry() {
        assertEquals(
            25_000L,
            calculateDailyAllowance(
                baseAllowance = 30_000L,
                carry = -5_000L,
                spent = 0L,
            ).remaining,
        )
    }

    @Test
    fun supportsDisabledAndCappedCarry() {
        assertEquals(
            20_000L,
            calculateDailyAllowance(20_000L, 15_000L, 0L, CarryPolicy.Disabled).remaining,
        )
        assertEquals(
            15_000L,
            calculateDailyAllowance(20_000L, 15_000L, 10_000L, CarryPolicy.Capped(5_000L)).remaining,
        )
        assertEquals(
            -15_000L,
            calculateDailyAllowance(20_000L, -15_000L, 30_000L, CarryPolicy.Capped(5_000L)).remaining,
        )
    }
}
