package com.eryzee.ruviia.core

import kotlin.test.Test
import kotlin.test.assertEquals

class CashRecountTest {
    @Test
    fun producesAnAdjustmentOnlyForTheDifference() {
        assertEquals(
            CashRecountAdjustment(amount = 5_000L, kind = TransactionKind.INCOME),
            calculateCashRecount(countedAmount = 25_000L, recordedAmount = 20_000L),
        )
        assertEquals(
            CashRecountAdjustment(amount = 5_000L, kind = TransactionKind.EXPENSE),
            calculateCashRecount(countedAmount = 15_000L, recordedAmount = 20_000L),
        )
        assertEquals(
            CashRecountAdjustment(amount = 0L, kind = null),
            calculateCashRecount(countedAmount = 20_000L, recordedAmount = 20_000L),
        )
    }

    @Test
    fun calculatesAccountBalanceIncludingTransfersAndDailySpend() {
        val transactions = listOf(
            Transaction(
                "expense",
                5_000L,
                TransactionKind.EXPENSE,
                "tunai",
                "makan",
                "sarapan",
                emptyList(),
                "2026-12-06T08:00:00+07:00",
                TransactionSource.QUICK,
            ),
            Transaction(
                "income",
                10_000L,
                TransactionKind.INCOME,
                "tunai",
                "lainnya",
                "pengembalian",
                emptyList(),
                "2026-12-05T08:00:00+07:00",
                TransactionSource.MANUAL,
            ),
        )
        val transfers = listOf(Transfer("transfer", "bank", "tunai", 20_000L, "2026-12-06T07:00:00+07:00"))

        assertEquals(25_000L, calculateAccountBalance("tunai", transactions, transfers))
        assertEquals(5_000L, calculateDailySpend("2026-12-06", transactions, setOf("makan")))
    }
}
