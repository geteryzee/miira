package com.eryzee.ruviia.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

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
    @Test
    fun carryChainsFromFirstTransactionWhenStartDateIsMissing() {
        // Perilaku lama (tanpa allowance.startDate): rantai carry mulai dari transaksi pertama.
        val state = state(
            settings = mapOf(AllowanceSettings.DAILY to SettingValue.Amount(50_000L)),
            expense("2026-12-07", 30_000L), // sisa 20.000 -> carry +20.000
            expense("2026-12-08", 90_000L), // 50.000 + 20.000 - 90.000 = -20.000 -> carry -20.000
            expense("2026-12-10", 10_000L),
        )
        // 12-09 tanpa pengeluaran: 50.000 - 20.000 = 30.000 -> carry +30.000 ke 12-10.
        val allowance = state.dailyAllowance("2026-12-10", dailyIds)
        assertEquals(DailyAllowance(50_000L, 30_000L, 10_000L, 70_000L), allowance)
    }

    @Test
    fun overspendReducesNextDayAndLeftoverAddsToIt() {
        val base = mapOf(AllowanceSettings.DAILY to SettingValue.Amount(50_000L))
        val over = state(base, expense("2026-12-09", 65_000L))
        assertEquals(-15_000L, over.dailyAllowance("2026-12-10", dailyIds).carry)
        assertEquals(35_000L, over.dailyAllowance("2026-12-10", dailyIds).remaining)

        val under = state(base, expense("2026-12-09", 45_000L))
        assertEquals(5_000L, under.dailyAllowance("2026-12-10", dailyIds).carry)
        assertEquals(55_000L, under.dailyAllowance("2026-12-10", dailyIds).remaining)
    }

    @Test
    fun startDateIgnoresHistoryBeforeIt() {
        // ADR-022 butir 4: jatah baru diisi 12-09, pengeluaran lama tidak menghasilkan carry raksasa.
        val state = state(
            settings = mapOf(
                AllowanceSettings.DAILY to SettingValue.Amount(50_000L),
                AllowanceSettings.START_DATE to SettingValue.Text("2026-12-09"),
            ),
            expense("2026-11-01", 400_000L),
            expense("2026-12-01", 5_000L),
            expense("2026-12-09", 60_000L),
        )
        val allowance = state.dailyAllowance("2026-12-10", dailyIds)
        assertEquals(-10_000L, allowance.carry)
        assertEquals(40_000L, allowance.remaining)
    }

    @Test
    fun startDateTodayOrLaterMeansNoCarry() {
        val today = state(
            settings = mapOf(
                AllowanceSettings.DAILY to SettingValue.Amount(50_000L),
                AllowanceSettings.START_DATE to SettingValue.Text("2026-12-10"),
            ),
            expense("2026-12-09", 90_000L),
            expense("2026-12-10", 10_000L),
        )
        assertEquals(DailyAllowance(50_000L, 0L, 10_000L, 40_000L), today.dailyAllowance("2026-12-10", dailyIds))

        val future = today.copy(
            settings = today.settings + (AllowanceSettings.START_DATE to SettingValue.Text("2026-12-20")),
        )
        assertEquals(0L, future.dailyAllowance("2026-12-10", dailyIds).carry)
    }

    @Test
    fun newDayStartsFromBasePlusCarryWithoutTodaySpend() {
        // #28: hari baru tanpa transaksi = jatah dasar + carry kemarin, bukan angka kemarin.
        val state = state(
            settings = mapOf(
                AllowanceSettings.DAILY to SettingValue.Amount(50_000L),
                AllowanceSettings.CARRY_POLICY to SettingValue.Text("disabled"),
            ),
            expense("2026-12-09", 70_000L),
        )
        assertEquals(DailyAllowance(50_000L, 0L, 0L, 50_000L), state.dailyAllowance("2026-12-10", dailyIds))
        assertEquals(-20_000L, state.dailyAllowance("2026-12-09", dailyIds).remaining)
    }

    @Test
    fun cappedCarryIsAppliedEveryDayOfTheChain() {
        val state = state(
            settings = mapOf(
                AllowanceSettings.DAILY to SettingValue.Amount(50_000L),
                AllowanceSettings.CARRY_POLICY to SettingValue.Text("capped"),
                AllowanceSettings.CARRY_CAP to SettingValue.Amount(10_000L),
            ),
            expense("2026-12-07", 100_000L), // sisa -50.000
            expense("2026-12-08", 10_000L), // carry dibatasi -10.000: 50.000 - 10.000 - 10.000 = 30.000
        )
        // 12-09: carry dibatasi +10.000, sisa 60.000; 12-10: carry dibatasi lagi +10.000.
        val allowance = state.dailyAllowance("2026-12-10", dailyIds)
        assertEquals(10_000L, allowance.carry)
        assertEquals(60_000L, allowance.remaining)
    }

    @Test
    fun onlyDailyCategoryExpensesCount() {
        val state = state(
            settings = mapOf(AllowanceSettings.DAILY to SettingValue.Amount(50_000L)),
            expense("2026-12-09", 200_000L, category = "langganan"),
            income("2026-12-09", 1_000_000L),
            expense("2026-12-10", 15_000L),
        )
        assertEquals(DailyAllowance(50_000L, 50_000L, 15_000L, 85_000L), state.dailyAllowance("2026-12-10", dailyIds))
    }

    @Test
    fun leftoverOfYesterdayBecomesTodaysCarry() {
        // #28: hemat Rp 20.000 kemarin -> hari ini Rp 70.000, bukan tetap Rp 20.000.
        val state = state(
            settings = mapOf(AllowanceSettings.DAILY to SettingValue.Amount(50_000L)),
            expense("2026-12-09", 30_000L),
        )
        assertEquals(DailyAllowance(50_000L, 20_000L, 0L, 70_000L), state.dailyAllowance("2026-12-10", dailyIds))
    }

    @Test
    fun longRangesAndInvalidSettingsAreHandled() {
        val state = state(
            settings = mapOf(
                AllowanceSettings.DAILY to SettingValue.Amount(10_000L),
                AllowanceSettings.START_DATE to SettingValue.Text("bukan-tanggal"),
            ),
            expense("2024-02-28", 10_000L),
        )
        assertNull(state.allowanceStartDate())
        // Start date tidak valid -> mulai dari transaksi pertama; 2024-02-29 s.d. 2026-12-09 = 1015 hari
        // tanpa pengeluaran, masing-masing menambah carry 10.000.
        assertEquals(10_150_000L, state.dailyAllowance("2026-12-10", dailyIds).carry)
        assertFailsWith<IllegalArgumentException> { state.dailyAllowance("2026-13-01", dailyIds) }
    }

    @Test
    fun epochDayMatchesTheGregorianCalendar() {
        assertEquals(0L, epochDayOf("1970-01-01"))
        assertEquals(-1L, epochDayOf("1969-12-31"))
        assertEquals(11_017L, epochDayOf("2000-03-01"))
        assertEquals(19_782L, epochDayOf("2024-02-29"))
        assertEquals(20_797L, epochDayOf("2026-12-10"))
        assertNull(epochDayOf("2023-02-29"))
        assertNull(epochDayOf("1900-02-29"))
        assertEquals(epochDayOf("2000-02-28")!! + 1, epochDayOf("2000-02-29"))
        assertNull(epochDayOf("2026-04-31"))
        assertNull(epochDayOf("2026-1-01"))
        assertNull(epochDayOf("+026-01-01"))
    }

    private val dailyIds = setOf("makan", "jajan")

    private var nextId = 0

    private fun state(settings: Map<String, SettingValue>, vararg transactions: Transaction): MergedState =
        MergedState(transactions = transactions.associateBy(Transaction::id), settings = settings)

    private fun expense(date: String, amount: Long, category: String = "makan"): Transaction =
        transaction(date, amount, TransactionKind.EXPENSE, category)

    private fun income(date: String, amount: Long): Transaction =
        transaction(date, amount, TransactionKind.INCOME, "pemasukan")

    private fun transaction(date: String, amount: Long, kind: TransactionKind, category: String): Transaction =
        Transaction(
            id = "tx-${nextId++}",
            amount = amount,
            kind = kind,
            account = "tunai",
            category = category,
            note = "",
            tags = emptyList(),
            occurredAt = "${date}T12:00:00+07:00",
            source = TransactionSource.MANUAL,
        )
}
