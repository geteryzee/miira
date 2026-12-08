package com.eryzee.ruviia.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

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

    @Test
    fun calculatesCombinedBalanceAcrossAccountsWithoutDoubleCounting() {
        val transactions = listOf(
            Transaction(
                "tx-income",
                100_000L,
                TransactionKind.INCOME,
                "bank",
                "pemasukan",
                "gaji",
                emptyList(),
                "2026-12-06T08:00:00+07:00",
                TransactionSource.MANUAL,
            ),
            Transaction(
                "tx-expense-cash",
                15_000L,
                TransactionKind.EXPENSE,
                "tunai",
                "makan",
                "bakso",
                emptyList(),
                "2026-12-06T12:00:00+07:00",
                TransactionSource.QUICK,
            ),
            Transaction(
                "tx-expense-gopay",
                30_000L,
                TransactionKind.EXPENSE,
                "gopay",
                "kopi",
                "kopi",
                emptyList(),
                "2026-12-06T14:00:00+07:00",
                TransactionSource.QUICK,
            ),
        )
        val transfers = listOf(
            Transfer("tr-1", "bank", "tunai", 25_000L, "2026-12-06T09:00:00+07:00"),
        )

        assertEquals(
            55_000L,
            calculateTotalBalance(listOf("tunai", "bank", "gopay", "tunai"), transactions, transfers),
        )
        assertEquals(0L, calculateTotalBalance(emptyList(), transactions, transfers))
    }

    @Test
    fun validatesAccountDebitForExpensesAndTransfersIncludingExactZeroBoundary() {
        val transactions = listOf(
            Transaction(
                "tx-income",
                50_000L,
                TransactionKind.INCOME,
                "tunai",
                "pemasukan",
                "saldo awal",
                emptyList(),
                "2026-12-08T08:00:00+07:00",
                TransactionSource.MANUAL,
            ),
            Transaction(
                "tx-expense",
                15_000L,
                TransactionKind.EXPENSE,
                "tunai",
                "makan",
                "bakso",
                emptyList(),
                "2026-12-08T12:00:00+07:00",
                TransactionSource.QUICK,
            ),
        )
        val transfers = listOf(
            Transfer("tr-1", "tunai", "gopay", 10_000L, "2026-12-08T13:00:00+07:00"),
        )
        // tunai balance = 50_000 - 15_000 - 10_000 = 25_000

        assertEquals(
            BalanceCheckResult.Sufficient(availableBalance = 25_000L, remainingBalance = 5_000L),
            validateAccountDebit("tunai", 20_000L, transactions, transfers),
        )
        assertEquals(
            BalanceCheckResult.Sufficient(availableBalance = 25_000L, remainingBalance = 0L),
            validateAccountDebit("tunai", 25_000L, transactions, transfers),
        )
        assertEquals(
            BalanceCheckResult.Insufficient(availableBalance = 25_000L, requiredAmount = 25_001L, shortfall = 1L),
            validateAccountDebit("tunai", 25_001L, transactions, transfers),
        )
        assertEquals(
            BalanceCheckResult.Insufficient(availableBalance = 0L, requiredAmount = 1_000L, shortfall = 1_000L),
            validateAccountDebit("bank", 1_000L, transactions, transfers),
        )
    }

    @Test
    fun validatesAccountDebitWhenHistoricalBalanceIsNegative() {
        val transactions = listOf(
            Transaction(
                "tx-legacy-expense",
                20_000L,
                TransactionKind.EXPENSE,
                "tunai",
                "makan",
                "legacy",
                emptyList(),
                "2026-12-07T12:00:00+07:00",
                TransactionSource.QUICK,
            ),
        )

        val result = validateAccountDebit("tunai", 5_000L, transactions, emptyList())
        val insufficient = assertIs<BalanceCheckResult.Insufficient>(result)
        assertEquals(-20_000L, insufficient.availableBalance)
        assertEquals(5_000L, insufficient.requiredAmount)
        assertEquals(25_000L, insufficient.shortfall)
    }

    @Test
    fun validatesTransactionUpdateForExpensesAndIncome() {
        val expenseCash = Transaction(
            "tx-exp",
            15_000L,
            TransactionKind.EXPENSE,
            "tunai",
            "makan",
            "bakso",
            emptyList(),
            "2026-12-08T12:00:00+07:00",
            TransactionSource.QUICK,
        )
        val incomeCash = Transaction(
            "tx-inc",
            50_000L,
            TransactionKind.INCOME,
            "tunai",
            "pemasukan",
            "saldo",
            emptyList(),
            "2026-12-08T08:00:00+07:00",
            TransactionSource.MANUAL,
        )
        val legacyNegative = Transaction(
            "tx-neg",
            10_000L,
            TransactionKind.EXPENSE,
            "ovo",
            "jajan",
            "legacy",
            emptyList(),
            "2026-12-07T08:00:00+07:00",
            TransactionSource.QUICK,
        )
        val transactions = listOf(incomeCash, expenseCash, legacyNegative)
        // tunai current = 35_000; restoring expenseCash -> 50_000; bank = 0; ovo = -10_000

        assertEquals(
            BalanceCheckResult.Sufficient(availableBalance = 50_000L, remainingBalance = 0L),
            validateTransactionUpdate(expenseCash, "tunai", 50_000L, transactions, emptyList()),
        )
        assertEquals(
            BalanceCheckResult.Insufficient(availableBalance = 50_000L, requiredAmount = 55_000L, shortfall = 5_000L),
            validateTransactionUpdate(expenseCash, "tunai", 55_000L, transactions, emptyList()),
        )
        assertEquals(
            BalanceCheckResult.Insufficient(availableBalance = 0L, requiredAmount = 15_000L, shortfall = 15_000L),
            validateTransactionUpdate(expenseCash, "bank", 15_000L, transactions, emptyList()),
        )
        // Reducing or editing category on a legacy negative expense is allowed because it does not worsen balance.
        assertEquals(
            BalanceCheckResult.Sufficient(availableBalance = 0L, remainingBalance = -5_000L),
            validateTransactionUpdate(legacyNegative, "ovo", 5_000L, transactions, emptyList()),
        )
        // Income reduction/move must leave old account >= 0.
        assertEquals(
            BalanceCheckResult.Sufficient(availableBalance = 35_000L, remainingBalance = 5_000L),
            validateTransactionUpdate(incomeCash, "tunai", 20_000L, transactions, emptyList()),
        )
        assertEquals(
            BalanceCheckResult.Insufficient(availableBalance = 35_000L, requiredAmount = 40_000L, shortfall = 5_000L),
            validateTransactionUpdate(incomeCash, "tunai", 10_000L, transactions, emptyList()),
        )
        assertEquals(
            BalanceCheckResult.Insufficient(availableBalance = 35_000L, requiredAmount = 50_000L, shortfall = 15_000L),
            validateTransactionUpdate(incomeCash, "bank", 50_000L, transactions, emptyList()),
        )
    }
}
