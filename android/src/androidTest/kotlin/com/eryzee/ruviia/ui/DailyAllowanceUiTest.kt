package com.eryzee.ruviia.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.eryzee.ruviia.core.AllowanceSettings
import com.eryzee.ruviia.core.MergedState
import com.eryzee.ruviia.core.SettingValue
import com.eryzee.ruviia.core.Transaction
import com.eryzee.ruviia.core.TransactionKind
import com.eryzee.ruviia.core.TransactionSource
import com.eryzee.ruviia.data.LedgerSnapshot
import com.eryzee.ruviia.theme.RuviiaTheme
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class DailyAllowanceUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun homeRecalculatesAllowanceWhenTheActiveDateChanges() {
        // #28: hemat Rp 20.000 pada 9 Des; saat tanggal aktif menjadi 10 Des, sisa jatah menjadi
        // jatah dasar + carry (Rp 70.000), bukan tertahan di angka kemarin.
        var activeDate by mutableStateOf(LocalDate.parse("2026-12-09"))
        val snapshot = snapshotOf(
            settings = mapOf(AllowanceSettings.DAILY to SettingValue.Amount(50_000L)),
            expense("tx-1", "2026-12-09", 30_000L),
        )
        composeRule.setContent {
            RuviiaTheme {
                HomeScreen(
                    snapshot = snapshot,
                    busy = false,
                    undoAvailable = false,
                    onSave = { _, _, _ -> },
                    onUndo = {},
                    onNavigateToHistory = {},
                    today = activeDate,
                )
            }
        }

        composeRule.onNodeWithText("Rp 20.000").assertIsDisplayed()
        composeRule.onNodeWithText("dari kemarin Rp 0", substring = true).assertIsDisplayed()

        activeDate = LocalDate.parse("2026-12-10")
        composeRule.onNodeWithText("Rp 70.000").assertIsDisplayed()
        composeRule.onNodeWithText("dari kemarin +Rp 20.000", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Sisa kemarin Rp 20.000 ditambahkan ke hari ini.", substring = true)
            .assertIsDisplayed()
    }

    @Test
    fun overspendExplainsTheReducedAllowanceAndCarryOffHidesIt() {
        var settings by mutableStateOf(
            mapOf<String, SettingValue>(AllowanceSettings.DAILY to SettingValue.Amount(50_000L)),
        )
        val transactions = arrayOf(expense("tx-1", "2026-12-09", 65_000L))
        composeRule.setContent {
            RuviiaTheme {
                HomeScreen(
                    snapshot = snapshotOf(settings, *transactions),
                    busy = false,
                    undoAvailable = false,
                    onSave = { _, _, _ -> },
                    onUndo = {},
                    onNavigateToHistory = {},
                    today = LocalDate.parse("2026-12-10"),
                )
            }
        }

        composeRule.onNodeWithText("Rp 35.000").assertIsDisplayed()
        composeRule.onNodeWithText("dari kemarin −Rp 15.000", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Kemarin lewat jatah Rp 15.000, jadi jatah hari ini berkurang.", substring = true)
            .assertIsDisplayed()

        settings = settings + (AllowanceSettings.CARRY_POLICY to SettingValue.Text("disabled"))
        composeRule.onNodeWithText("Rp 50.000").assertIsDisplayed()
        composeRule.onNodeWithText("carry mati", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Kemarin lewat jatah", substring = true).assertDoesNotExist()
    }

    @Test
    fun millisUntilNextDayHandlesLastSecondAndDaylightSaving() {
        val jakarta = ZoneId.of("Asia/Jakarta")
        assertEquals(
            500L,
            millisUntilNextDay(LocalDateTime.parse("2026-12-09T23:59:59.500").atZone(jakarta)),
        )
        assertEquals(
            86_400_000L,
            millisUntilNextDay(LocalDateTime.parse("2026-12-10T00:00:00").atZone(jakarta)),
        )
        // Hari pergantian ke jam musim panas hanya 23 jam.
        val newYork = ZoneId.of("America/New_York")
        assertEquals(
            23L * 3_600_000L,
            millisUntilNextDay(LocalDateTime.parse("2026-03-08T00:00:00").atZone(newYork)),
        )
    }

    private fun snapshotOf(settings: Map<String, SettingValue>, vararg transactions: Transaction): LedgerSnapshot =
        LedgerSnapshot(
            events = emptyList(),
            state = MergedState(transactions = transactions.associateBy(Transaction::id), settings = settings),
        )

    private fun expense(id: String, date: String, amount: Long): Transaction =
        Transaction(
            id = id,
            amount = amount,
            kind = TransactionKind.EXPENSE,
            account = "tunai",
            category = "makan",
            note = "makan",
            tags = emptyList(),
            occurredAt = "${date}T12:00:00+07:00",
            source = TransactionSource.QUICK,
        )
}
