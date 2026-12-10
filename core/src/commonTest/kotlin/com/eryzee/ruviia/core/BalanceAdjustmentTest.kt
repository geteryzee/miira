package com.eryzee.ruviia.core

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** ADR-022 butir 2 dan 5: kategori sistem dan penyesuaian saat saldo kurang. */
class BalanceAdjustmentTest {
    @Test
    fun systemCategoriesAreRecognized() {
        assertEquals(setOf("saldo-awal", "penyesuaian-saldo", "tunai-tak-tercatat"), SystemCategories.ids)
        SystemCategories.ids.forEach { assertTrue(SystemCategories.isSystem(it)) }
        assertFalse(SystemCategories.isSystem("makan"))
        assertFalse(SystemCategories.isSystem("pemasukan"))
    }

    @Test
    fun sufficientBalanceNeedsNoAdjustment() {
        val state = MergedState(transactions = mapOf(income("in-1", 20_000L, "tunai")))
        val check = validateAccountDebit("tunai", 20_000L, state.transactions.values, state.transfers.values)

        assertNull(state.balanceAdjustmentFor("tunai", check))
    }

    @Test
    fun cashShortfallBecomesUnrecordedCash() {
        val state = MergedState(transactions = mapOf(income("in-1", 10_000L, "tunai")))
        val check = validateAccountDebit("tunai", 15_000L, state.transactions.values, state.transfers.values)

        assertEquals(
            BalanceAdjustment(account = "tunai", amount = 5_000L, category = "tunai-tak-tercatat"),
            state.balanceAdjustmentFor("tunai", check),
        )
    }

    @Test
    fun otherAccountsUseBalanceAdjustmentAndCustomCashAccountsCountAsCash() {
        val state = MergedState(
            accounts = mapOf(
                account("bca", AccountKind.BANK),
                account("dompet-kecil", AccountKind.CASH),
                account("tunai", AccountKind.CASH),
            ),
        )
        fun adjustmentCategory(accountId: String): String? {
            val check = validateAccountDebit(accountId, 1_000L, state.transactions.values, state.transfers.values)
            return state.balanceAdjustmentFor(accountId, check)?.category
        }

        assertEquals("penyesuaian-saldo", adjustmentCategory("bca"))
        assertEquals("tunai-tak-tercatat", adjustmentCategory("dompet-kecil"))
        assertEquals("tunai-tak-tercatat", adjustmentCategory("tunai"))
        // Akun tunai bawaan belum pernah di-upsert tetap dianggap tunai; akun tak dikenal tidak.
        assertEquals("tunai-tak-tercatat", MergedState().balanceAdjustmentFor("tunai", shortfall(1_000L))?.category)
        assertEquals("penyesuaian-saldo", MergedState().balanceAdjustmentFor("gopay", shortfall(1_000L))?.category)
    }

    @Test
    fun adjustmentThenExpenseLeavesExactlyZeroInAnyOrderAndIgnoresDuplicates() {
        val opening = SyncEventFactory.balanceIncomeCreated(
            "event-1", "device-a", 1, clock(1), "tx-opening", "tunai", 10_000L, "saldo-awal", OCCURRED_AT,
        )
        val before = EventMerger.merge(listOf(opening))
        val check = validateAccountDebit("tunai", 15_000L, before.transactions.values, before.transfers.values)
        val adjustment = requireNotNull(before.balanceAdjustmentFor("tunai", check))
        val events = listOf(
            opening,
            SyncEventFactory.balanceIncomeCreated(
                "event-2", "device-a", 2, clock(2), "tx-adjust",
                adjustment.account, adjustment.amount, adjustment.category, OCCURRED_AT,
            ),
            SyncEventFactory.transactionCreated(
                "event-3", "device-a", 3, clock(3), "tx-bakso", 15_000L, TransactionKind.EXPENSE,
                "tunai", "makan", "bakso", emptyList(), OCCURRED_AT, TransactionSource.QUICK,
            ),
        )
        val expected = EventMerger.merge(events)

        assertEquals(0L, calculateAccountBalance("tunai", expected.transactions.values, expected.transfers.values))
        assertEquals("Saldo tunai tak tercatat", expected.transactions.getValue("tx-adjust").note)
        listOf(1, 7, 23, 99).forEach { seed ->
            assertEquals(expected, EventMerger.merge(events.shuffled(Random(seed))))
        }
        assertEquals(expected, EventMerger.merge(events + events[1]))
    }

    @Test
    fun editedIncomeIsCheckedOnItsOldAccount() {
        val salary = income("in-1", 50_000L, "bca")
        val state = MergedState(
            transactions = mapOf(salary, expense("ex-1", 40_000L, "bca")),
            accounts = mapOf(account("bca", AccountKind.BANK)),
        )

        // Pemasukan diperkecil: saldo bca tinggal 10.000, pengurangan 30.000 → kurang 20.000.
        val reduced = validateTransactionUpdate(salary.second, "bca", 20_000L, state.transactions.values, state.transfers.values)
        val reducedAccount = balanceCheckAccount(salary.second, "bca")
        assertEquals("bca", reducedAccount)
        assertEquals(BalanceAdjustment("bca", 20_000L, "penyesuaian-saldo"), state.balanceAdjustmentFor(reducedAccount, reduced))

        // Pemasukan dipindah ke tunai: yang kehilangan saldo adalah akun lama (bca).
        val moved = validateTransactionUpdate(salary.second, "tunai", 50_000L, state.transactions.values, state.transfers.values)
        val movedAccount = balanceCheckAccount(salary.second, "tunai")
        assertEquals("bca", movedAccount)
        assertEquals(BalanceAdjustment("bca", 40_000L, "penyesuaian-saldo"), state.balanceAdjustmentFor(movedAccount, moved))
    }

    @Test
    fun expenseMovedToAnotherAccountIsCheckedOnTheNewAccount() {
        val bakso = expense("ex-1", 15_000L, "tunai")
        val state = MergedState(transactions = mapOf(income("in-1", 20_000L, "tunai"), bakso))
        val check = validateTransactionUpdate(bakso.second, "gopay", 15_000L, state.transactions.values, state.transfers.values)
        val affected = balanceCheckAccount(bakso.second, "gopay")

        assertEquals("gopay", affected)
        assertEquals(BalanceAdjustment("gopay", 15_000L, "penyesuaian-saldo"), state.balanceAdjustmentFor(affected, check))
    }

    @Test
    fun balanceIncomeFactoryOnlyAcceptsSystemCategoriesAndPositiveAmounts() {
        val opening = SyncEventFactory.balanceIncomeCreated(
            "event-1", "device-a", 1, clock(1), "tx-1", "bca", 250_000L, "saldo-awal", OCCURRED_AT,
        )
        val created = (opening.data as TransactionCreated).transaction
        assertEquals("tx.created", opening.type)
        assertEquals(TransactionKind.INCOME, created.kind)
        assertEquals(TransactionSource.MANUAL, created.source)
        assertEquals("Saldo awal", created.note)
        assertEquals(emptyList(), created.tags)
        assertEquals(opening, SyncEventJsonCodec.decode(SyncEventJsonCodec.encode(opening)))

        val adjustment = SyncEventFactory.balanceIncomeCreated(
            "event-2", "device-a", 2, clock(2), "tx-2", "bca", 5_000L, "penyesuaian-saldo", OCCURRED_AT,
        )
        assertEquals("Penyesuaian saldo", (adjustment.data as TransactionCreated).transaction.note)

        assertFailsWith<IllegalArgumentException> {
            SyncEventFactory.balanceIncomeCreated(
                "event-3", "device-a", 3, clock(3), "tx-3", "bca", 5_000L, "pemasukan", OCCURRED_AT,
            )
        }
        assertFailsWith<IllegalArgumentException> {
            SyncEventFactory.balanceIncomeCreated(
                "event-4", "device-a", 4, clock(4), "tx-4", "bca", 0L, "saldo-awal", OCCURRED_AT,
            )
        }
    }

    @Test
    fun systemCategoriesNeverCountTowardsDailySpend() {
        val state = MergedState(
            transactions = mapOf(
                expense("ex-1", 15_000L, "tunai", category = "makan"),
                expense("ex-2", 40_000L, "tunai", category = "penyesuaian-saldo"),
                expense("ex-3", 7_000L, "tunai", category = "tunai-tak-tercatat"),
            ),
            settings = mapOf(AllowanceSettings.DAILY to SettingValue.Amount(50_000L)),
        )
        // Daftar kategori harian yang (keliru) memuat ID sistem tetap tidak menghitungnya.
        val dailyIds = setOf("makan", "penyesuaian-saldo", "tunai-tak-tercatat", "saldo-awal")

        assertEquals(15_000L, calculateDailySpend("2026-12-10", state.transactions.values, dailyIds))
        assertEquals(15_000L, state.dailyAllowance("2026-12-10", dailyIds).spent)
    }

    @Test
    fun oldDataWithSystemCategoriesReadsWithoutError() {
        // Fixture "data versi lama/baru": kategori sistem hanyalah nilai `category` biasa (§7).
        val fixture = """
            {"v":1,"id":"event-1","dev":"device-a","seq":1,"hlc":"2026-12-10T01:00:00.000Z-0001-device-a","type":"tx.created","data":{"txId":"tx-1","amount":100000,"kind":"income","account":"bca","category":"saldo-awal","note":"Saldo awal","tags":[],"occurredAt":"2026-12-10T08:00:00+07:00","source":"manual"}}
            {"v":1,"id":"event-2","dev":"device-a","seq":2,"hlc":"2026-12-10T01:00:01.000Z-0002-device-a","type":"tx.created","data":{"txId":"tx-2","amount":5000,"kind":"income","account":"tunai","category":"tunai-tak-tercatat","note":"Saldo tunai tak tercatat","tags":[],"occurredAt":"2026-12-10T08:01:00+07:00","source":"manual","futureField":"ignored"}}
            {"v":1,"id":"event-3","dev":"device-a","seq":3,"hlc":"2026-12-10T01:00:02.000Z-0003-device-a","type":"tx.created","data":{"txId":"tx-3","amount":5000,"kind":"expense","account":"tunai","category":"makan","note":"bakso","tags":[],"occurredAt":"2026-12-10T08:01:00+07:00","source":"quick"}}
        """.trimIndent()

        val state = EventMerger.merge(SyncEventJsonCodec.decodeJsonl(fixture))

        assertEquals(3, state.transactions.size)
        assertEquals("saldo-awal", state.transactions.getValue("tx-1").category)
        assertEquals(100_000L, calculateAccountBalance("bca", state.transactions.values, state.transfers.values))
        assertEquals(0L, calculateAccountBalance("tunai", state.transactions.values, state.transfers.values))
        assertTrue(state.unknownEvents.isEmpty())
    }

    private fun shortfall(amount: Long) = BalanceCheckResult.Insufficient(
        availableBalance = 0L,
        requiredAmount = amount,
        shortfall = amount,
    )

    private fun account(id: String, kind: AccountKind) = id to AccountDefinition(id, id.uppercase(), kind, emptyList())

    private fun income(id: String, amount: Long, account: String) =
        id to transaction(id, amount, TransactionKind.INCOME, account, "pemasukan")

    private fun expense(id: String, amount: Long, account: String, category: String = "makan") =
        id to transaction(id, amount, TransactionKind.EXPENSE, account, category)

    private fun transaction(id: String, amount: Long, kind: TransactionKind, account: String, category: String) =
        Transaction(
            id = id,
            amount = amount,
            kind = kind,
            account = account,
            category = category,
            note = id,
            tags = emptyList(),
            occurredAt = OCCURRED_AT,
            source = TransactionSource.MANUAL,
        )

    private fun clock(counter: Int) = HybridLogicalClock("2026-12-10T01:00:00.000Z", counter, "device-a")

    private companion object {
        const val OCCURRED_AT = "2026-12-10T08:00:00+07:00"
    }
}
