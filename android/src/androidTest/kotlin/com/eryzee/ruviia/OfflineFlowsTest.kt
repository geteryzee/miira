package com.eryzee.ruviia

import android.os.SystemClock
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.text.AnnotatedString
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.eryzee.ruviia.core.AccountDefinition
import com.eryzee.ruviia.core.AccountKind
import com.eryzee.ruviia.core.AllowanceSettings
import com.eryzee.ruviia.core.CategoryDefinition
import com.eryzee.ruviia.core.SettingValue
import com.eryzee.ruviia.core.SystemCategories
import com.eryzee.ruviia.core.TransactionChange
import com.eryzee.ruviia.core.TransactionKind
import com.eryzee.ruviia.core.TransactionSource
import com.eryzee.ruviia.core.calculateAccountBalance
import com.eryzee.ruviia.core.calculateDailySpend
import com.eryzee.ruviia.data.OfflineLedgerRepository
import com.eryzee.ruviia.ui.RupiahDigitGroupingTransformation
import org.junit.Assert.assertEquals
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.Assert.assertTrue

@RunWith(AndroidJUnit4::class)
class OfflineFlowsTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    private lateinit var scenario: ActivityScenario<MainActivity>

    @Before
    fun launchWithEmptyLocalDatabase() {
        InstrumentationRegistry.getInstrumentation().targetContext.deleteDatabase("ruviia.db")
        scenario = ActivityScenario.launch(MainActivity::class.java)
    }

    @After
    fun closeActivity() {
        scenario.close()
    }

    @Test
    fun quickEntryAndCashRecountPersistOffline() {
        scenario.close()
        val repository = OfflineLedgerRepository(InstrumentationRegistry.getInstrumentation().targetContext)
        try {
            repository.upsertAccount(
                AccountDefinition("bca", "BCA", AccountKind.BANK, listOf("bca")),
            )
            repository.addIncome(50_000L, "bca", "Saldo awal BCA")
        } finally {
            repository.close()
        }
        scenario = ActivityScenario.launch(MainActivity::class.java)

        waitForEnabledNode("Catat pengeluaran")
        composeRule.onNodeWithContentDescription("Catat pengeluaran").performTextInput("bakso 15rb @bca")

        composeRule.waitForIdle()
        waitForEnabledNode("Simpan")
        composeRule.onNodeWithText("Simpan").performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("bakso").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Dompet").performClick()
        scrollWalletToBottom()
        composeRule.onNodeWithContentDescription("Jumlah tunai sekarang").performTextInput("5000")
        composeRule.onNodeWithText("Hitung ulang tunai").performScrollTo().performClick()
        scrollWalletToBottom()
        composeRule.onNodeWithText("Catat selisih tunai").performScrollTo().performClick()
        composeRule.onNodeWithTag("wallet_screen_list")
            .performScrollToNode(hasText("Saldo tunai tercatat", substring = true))
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Saldo tunai tercatat: Rp 5.000").fetchSemanticsNodes().isNotEmpty()
        }

        scenario.recreate()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Beranda").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Dompet").performClick()
        scrollWalletToBottom()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Saldo tunai tercatat: Rp 5.000").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(
            InstrumentationRegistry.getInstrumentation().targetContext
                .getDatabasePath("ruviia.db")
                .exists(),
        )
    }

    @Test
    fun readyHomeToQuickSaveMeetsTwoSecondTarget() {
        scenario.close()
        val repository = OfflineLedgerRepository(InstrumentationRegistry.getInstrumentation().targetContext)
        try {
            repository.addIncome(50_000L, "tunai", "Saldo awal")
        } finally {
            repository.close()
        }
        scenario = ActivityScenario.launch(MainActivity::class.java)

        waitForEnabledNode("Catat pengeluaran")
        val homeReadyAt = SystemClock.elapsedRealtime()
        composeRule.onNodeWithContentDescription("Catat pengeluaran").performTextInput("bakso 15rb")
        val entryEnteredAt = SystemClock.elapsedRealtime()

        composeRule.waitForIdle()
        waitForEnabledNode("Simpan")
        composeRule.onNodeWithText("Simpan").performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("bakso").fetchSemanticsNodes().isNotEmpty()
        }
        val savedAt = SystemClock.elapsedRealtime()
        val durationMillis = savedAt - homeReadyAt
        assertTrue(
            "Home-ready-to-save took ${durationMillis}ms " +
                "(entryInput=${entryEnteredAt - homeReadyAt}ms, " +
                "saveAndRender=${savedAt - entryEnteredAt}ms)",
            durationMillis <= 2_000L,
        )
    }

    @Test
    fun rupiahDigitGroupingFormatsDigitsAndPreservesCursorOffsets() {
        val transformed = RupiahDigitGroupingTransformation.filter(AnnotatedString("1234567"))

        assertEquals("1.234.567", transformed.text.text)
        assertEquals(6, transformed.offsetMapping.originalToTransformed(4))
        assertEquals(4, transformed.offsetMapping.transformedToOriginal(6))
        assertEquals(7, transformed.offsetMapping.transformedToOriginal(9))
    }

    @Test
    fun accountDefaultIsStoredAndUsedAccountsCannotBeDeleted() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repository = OfflineLedgerRepository(context)
        try {
            repository.upsertAccount(
                AccountDefinition("gopay-wallet", "GoPay", AccountKind.EWALLET, listOf("gopay")),
            )
            repository.setDefaultAccount("gopay-wallet")
            repository.addIncome(50_000L, "gopay-wallet", "Saldo awal")
            repository.addQuickEntry(
                amount = 25_000L,
                account = "gopay-wallet",
                category = "makan",
                note = "kopi",
                tags = emptyList(),
                fuel = null,
            )

            assertEquals(
                "gopay-wallet",
                (repository.snapshot().state.settings["account.default"] as SettingValue.Text).value,
            )
            assertTrue(runCatching { repository.deleteAccount("gopay-wallet") }.isFailure)
            assertTrue("gopay-wallet" in repository.snapshot().state.accounts)
        } finally {
            repository.close()
        }
    }

    @Test
    fun deletingUnusedDefaultAccountFallsBackToCash() {
        val repository = OfflineLedgerRepository(InstrumentationRegistry.getInstrumentation().targetContext)
        try {
            repository.upsertAccount(
                AccountDefinition("bank-mandiri", "Mandiri", AccountKind.BANK, listOf("mandiri")),
            )
            repository.setDefaultAccount("bank-mandiri")
            repository.deleteAccount("bank-mandiri")

            val state = repository.snapshot().state
            assertEquals("tunai", (state.settings["account.default"] as SettingValue.Text).value)
            assertTrue("bank-mandiri" !in state.accounts)
        } finally {
            repository.close()
        }
    }

    @Test
    fun transfersRequireRegisteredAccountsAndResolveEwalletAliases() {
        val repository = OfflineLedgerRepository(InstrumentationRegistry.getInstrumentation().targetContext)
        try {
            assertTrue(runCatching {
                repository.createTransfer("tunai", "gopay", 25_000L, "Top up")
            }.isFailure)
            assertTrue(repository.snapshot().events.isEmpty())

            repository.upsertAccount(
                AccountDefinition("gopay-wallet", "GoPay", AccountKind.EWALLET, listOf("gopay")),
            )
            repository.addIncome(50_000L, "tunai", "Saldo awal")
            repository.createTransfer(" Tunai ", "GoPay", 25_000L, "Top up")
            repository.createTransfer("tunai", "gopay", 1_000L, "Top up alias")

            val state = repository.snapshot().state
            assertEquals(2, state.transfers.size)
            assertTrue(state.transfers.values.all { it.from == "tunai" && it.to == "gopay-wallet" })
            assertEquals(
                26_000L,
                calculateAccountBalance(
                    "gopay-wallet",
                    state.transactions.values,
                    state.transfers.values,
                ),
            )
            assertEquals(
                0L,
                calculateDailySpend("2026-12-06", state.transactions.values, setOf("jajan")),
            )
        } finally {
            repository.close()
        }
    }

    @Test
    fun thirdPartyEwalletAndStoredValueCardTopUpsAreOrdinaryExpenses() {
        val repository = OfflineLedgerRepository(InstrumentationRegistry.getInstrumentation().targetContext)
        try {
            assertTrue(runCatching {
                repository.createTransfer("tunai", "friend-gopay", 25_000L, "Top up teman")
            }.isFailure)

            repository.addIncome(100_000L, "tunai", "Saldo awal")
            repository.addQuickEntry(
                amount = 25_000L,
                account = "tunai",
                category = "jajan",
                note = "Top up GoPay teman",
                tags = emptyList(),
                fuel = null,
            )
            repository.addQuickEntry(
                amount = 50_000L,
                account = "tunai",
                category = "jajan",
                note = "Top up Flazz",
                tags = emptyList(),
                fuel = null,
            )

            val state = repository.snapshot().state
            val expenses = state.transactions.values.filter { it.kind == TransactionKind.EXPENSE }
            assertEquals(3, state.transactions.size)
            assertEquals(2, expenses.size)
            assertTrue(state.transfers.isEmpty())
            assertTrue(state.accounts.isEmpty())
        } finally {
            repository.close()
        }
    }

    @Test
    fun manualIncomeAddsToRegisteredAccountWithoutAffectingDailySpend() {
        val repository = OfflineLedgerRepository(InstrumentationRegistry.getInstrumentation().targetContext)
        try {
            repository.upsertAccount(
                AccountDefinition("bank-mandiri", "Mandiri", AccountKind.BANK, listOf("mandiri")),
            )
            assertTrue(runCatching {
                repository.addIncome(100_000L, "unknown", "Saldo awal")
            }.isFailure)
            assertTrue(repository.snapshot().events.none { it.type == "tx.created" })

            val transactionId = repository.addIncome(100_000L, "mandiri", "Saldo awal")
            val state = repository.snapshot().state
            val income = state.transactions.getValue(transactionId)

            assertEquals(TransactionKind.INCOME, income.kind)
            assertEquals(TransactionSource.MANUAL, income.source)
            assertEquals("bank-mandiri", income.account)
            assertEquals("pemasukan", income.category)
            assertEquals(
                100_000L,
                calculateAccountBalance("bank-mandiri", state.transactions.values, state.transfers.values),
            )
            assertEquals(
                0L,
                calculateDailySpend("2026-12-06", state.transactions.values, setOf("makan", "jajan")),
            )
        } finally {
            repository.close()
        }
    }

    @Test
    fun savingDailyAllowanceSetsStartDateOnlyOnce() {
        // ADR-022 butir 4: tanggal mulai jatah diisi saat jatah pertama kali disimpan, lalu tetap.
        scenario.close()
        val repository = OfflineLedgerRepository(InstrumentationRegistry.getInstrumentation().targetContext)
        try {
            repository.setDailyAllowance(50_000L, "2026-12-01")
            repository.setDailyAllowance(60_000L, "2026-12-05")
            val state = repository.snapshot().state
            assertEquals(SettingValue.Amount(60_000L), state.settings[AllowanceSettings.DAILY])
            assertEquals(SettingValue.Text("2026-12-01"), state.settings[AllowanceSettings.START_DATE])
            assertEquals(3, repository.snapshot().events.size)
        } finally {
            repository.close()
        }
    }

    @Test
    fun saveToastNamesTheAccountAndChangesItAfterTheBalanceCheck() {
        // #32: toast simpan menyebut dompet; "Ganti dompet" mengubahnya lewat tx.updated (ADR-021).
        scenario.close()
        val repository = OfflineLedgerRepository(InstrumentationRegistry.getInstrumentation().targetContext)
        try {
            repository.upsertAccount(AccountDefinition("bca", "BCA", AccountKind.BANK, listOf("bca")))
            repository.upsertAccount(AccountDefinition("gopay", "GoPay", AccountKind.EWALLET, listOf("gopay")))
            repository.addIncome(50_000L, "tunai", "Saldo awal")
            repository.addIncome(10_000L, "bca", "Saldo awal BCA")
            repository.addIncome(30_000L, "gopay", "Saldo awal GoPay")
        } finally {
            repository.close()
        }
        scenario = ActivityScenario.launch(MainActivity::class.java)

        waitForEnabledNode("Catat pengeluaran")
        composeRule.onNodeWithContentDescription("Catat pengeluaran").performTextInput("bakso 15rb")
        composeRule.waitForIdle()
        waitForEnabledNode("Simpan")
        // Jam uji dihentikan agar timer toast (6 detik) tidak langsung habis saat menunggu idle.
        composeRule.mainClock.autoAdvance = false
        try {
            composeRule.onNodeWithText("Simpan").performClick()
            waitForToast("Dari Tunai")
            composeRule.onNodeWithText("Ganti dompet").performClick()
        } finally {
            composeRule.mainClock.autoAdvance = true
        }

        // Mengetuk dompet hanya memilih; tanpa konfirmasi transaksi belum berubah.
        composeRule.onNodeWithText("Ganti ke Tunai").assertIsNotEnabled()
        composeRule.onNodeWithTag("change-account-option-bca").performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Saldo BCA tidak mencukupi (tersisa Rp 10.000).")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Ganti ke BCA").assertIsNotEnabled()

        composeRule.onNodeWithTag("change-account-option-gopay").performClick()
        composeRule.onNodeWithText("Ganti ke GoPay").assertIsEnabled()
        assertTrue(
            composeRule.onAllNodesWithText("Saldo BCA tidak mencukupi", substring = true)
                .fetchSemanticsNodes().isEmpty(),
        )
        composeRule.mainClock.autoAdvance = false
        try {
            composeRule.onNodeWithText("Ganti ke GoPay").performClick()
            waitForToast("Sumber dana diganti ke GoPay")
        } finally {
            composeRule.mainClock.autoAdvance = true
        }
        assertTrue(composeRule.onAllNodesWithTag("change-account-option-gopay").fetchSemanticsNodes().isEmpty())

        scenario.close()
        val reopened = OfflineLedgerRepository(InstrumentationRegistry.getInstrumentation().targetContext)
        try {
            val snapshot = reopened.snapshot()
            val saved = snapshot.state.transactions.values.single { it.kind == TransactionKind.EXPENSE }
            assertEquals("gopay", saved.account)
            assertEquals(15_000L, saved.amount)
            assertEquals(1, snapshot.events.count { it.type == "tx.updated" })
        } finally {
            reopened.close()
        }
    }

    @Test
    fun incomeMenuAddsMoneyToTheSelectedAccount() {
        scenario.close()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repository = OfflineLedgerRepository(context)
        try {
            repository.upsertAccount(
                AccountDefinition("bank-mandiri", "Mandiri", AccountKind.BANK, listOf("mandiri")),
            )
        } finally {
            repository.close()
        }
        scenario = ActivityScenario.launch(MainActivity::class.java)

        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Pemasukan").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNode(hasText("Pemasukan") and hasClickAction()).performClick()
        composeRule.onNodeWithText("Tunai · Tunai").performClick()
        composeRule.onNodeWithTag("account-option-bank-mandiri").performClick()
        composeRule.onNodeWithContentDescription("Nominal pemasukan (rupiah)").performTextInput("150000")
        composeRule.onNodeWithContentDescription("Catatan (opsional)").performTextInput("Saldo awal")
        composeRule.onNodeWithText("Simpan pemasukan").performClick()

        composeRule.onNodeWithText("Dompet").performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Rp 150.000").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun transferDropdownsUseRegisteredAccountsAndSaveCanonicalIds() {
        scenario.close()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repository = OfflineLedgerRepository(context)
        try {
            repository.upsertAccount(
                AccountDefinition("bank-mandiri", "Mandiri", AccountKind.BANK, listOf("mandiri")),
            )
            repository.addIncome(100_000L, "bank-mandiri", "Saldo awal")
        } finally {
            repository.close()
        }
        scenario = ActivityScenario.launch(MainActivity::class.java)

        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Dompet").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Dompet").performClick()
        composeRule.onNodeWithTag("wallet_screen_list")
            .performScrollToNode(hasText("Transfer antar akun"))
        composeRule.onNodeWithText("Tunai · Tunai").performScrollTo().performClick()
        composeRule.onNodeWithTag("account-option-bank-mandiri").performClick()
        composeRule.onNodeWithContentDescription("Nominal (rupiah)").performTextInput("25000")
        composeRule.onNodeWithText("Simpan transfer").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Rp 75.000").fetchSemanticsNodes().isNotEmpty()
        }
        scenario.close()

        val savedRepository = OfflineLedgerRepository(context)
        try {
            val transfer = savedRepository.snapshot().state.transfers.values.single()
            assertEquals("bank-mandiri", transfer.from)
            assertEquals("tunai", transfer.to)
        } finally {
            savedRepository.close()
        }
    }

    @Test
    fun accountCanBeAddedSetAsDefaultAndOverriddenByAtAlias() {
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Lewati").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("onboarding_screen_list")
            .performScrollToNode(hasText("Lewati"))
        composeRule.onNodeWithText("Lewati").performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Catat pengeluaran").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Dompet").performClick()
        composeRule.onNodeWithText("Tambah akun").performClick()
        composeRule.onNodeWithContentDescription("Nama akun").performTextInput("GoPay")
        composeRule.onNodeWithContentDescription("Alias akun").performTextInput("gopay")
        composeRule.onNodeWithText("E-wallet").performClick()
        composeRule.onNodeWithText("Simpan").performClick()
        composeRule.onNodeWithText("Jadikan default").performClick()

        composeRule.onNode(hasText("Pemasukan") and hasClickAction()).performClick()
        composeRule.onNodeWithContentDescription("Nominal pemasukan (rupiah)").performTextInput("50000")
        composeRule.onNodeWithText("Simpan pemasukan").performClick()

        composeRule.onNodeWithText("Beranda").performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Sumber default: GoPay").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Tunai").performClick()
        val input = composeRule.onNodeWithContentDescription("Catat pengeluaran")
        input.performTextInput("kopi 25rb @gopya")
        composeRule.onNodeWithText("Simpan").performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText(
                "Alias akun tidak dikenal. Periksa alias yang terdaftar di Dompet.",
            ).fetchSemanticsNodes().isNotEmpty()
        }

        input.performTextClearance()
        input.performTextInput("makan 25rb @gopay")
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Sumber terkunci dari input: GoPay").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("GoPay").assertIsEnabled()
        composeRule.onNodeWithText("Tunai").assertIsNotEnabled()
        input.performTextClearance()
        composeRule.onNodeWithText("Tunai").assertIsEnabled()
        input.performTextInput("makan 25rb @gopay")
        composeRule.onNodeWithText("Simpan").performClick()

        composeRule.onNodeWithText("Dompet").performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Rp 25.000").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun unmatchedQuickEntryRequiresManualCategorySelection() {
        scenario.close()
        val repository = OfflineLedgerRepository(InstrumentationRegistry.getInstrumentation().targetContext)
        try {
            repository.addIncome(50_000L, "tunai", "Saldo awal")
        } finally {
            repository.close()
        }
        scenario = ActivityScenario.launch(MainActivity::class.java)

        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Catat pengeluaran").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Catat pengeluaran").performTextInput("barang-unik 7rb")

        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText(
                "Kategori belum tertebak. Pilih kategori sebelum menyimpan.",
            ).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Simpan").assertIsNotEnabled()

        composeRule.onNodeWithText("Makan").performScrollTo().performClick()
        composeRule.onNodeWithText("Simpan").assertIsEnabled().performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("barang-unik").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun categoryDefinitionCanBeUpdatedWithoutChangingItsId() {
        scenario.close()
        val repository = OfflineLedgerRepository(InstrumentationRegistry.getInstrumentation().targetContext)
        try {
            repository.upsertCategory(
                CategoryDefinition("makan", "Makan pagi", listOf("sarapan", "breakfast"), daily = false),
            )
            val category = repository.snapshot().state.categories["makan"]
            assertEquals("makan", category?.id)
            assertEquals("Makan pagi", category?.name)
            assertEquals(listOf("sarapan", "breakfast"), category?.keywords)
            assertEquals(false, category?.daily)
        } finally {
            repository.close()
        }
        scenario = ActivityScenario.launch(MainActivity::class.java)
    }

    @Test
    fun historyShowsIndonesianDateHeaderAndTime() {
        scenario.close()
        val repository = OfflineLedgerRepository(InstrumentationRegistry.getInstrumentation().targetContext)
        try {
            repository.addIncome(50_000L, "tunai", "Saldo awal")
        } finally {
            repository.close()
        }
        scenario = ActivityScenario.launch(MainActivity::class.java)

        waitForEnabledNode("Catat pengeluaran")
        composeRule.onNodeWithContentDescription("Catat pengeluaran").performTextInput("bakso 15rb")
        composeRule.waitForIdle()
        waitForEnabledNode("Simpan")
        composeRule.onNodeWithText("Simpan").performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("bakso").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Riwayat").performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Hari ini •", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Makan • Tunai • ", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun historyEditDialogChangesTransactionCategoryFromList() {
        scenario.close()
        val repository = OfflineLedgerRepository(InstrumentationRegistry.getInstrumentation().targetContext)
        try {
            repository.setAmountSetting("allowance.daily", 50_000L)
            repository.upsertAccount(
                AccountDefinition("gopay-wallet", "GoPay", AccountKind.EWALLET, listOf("gopay")),
            )
            repository.addIncome(50_000L, "tunai", "Saldo awal tunai")
            repository.addIncome(50_000L, "gopay-wallet", "Saldo awal gopay")
        } finally {
            repository.close()
        }
        scenario = ActivityScenario.launch(MainActivity::class.java)

        waitForEnabledNode("Catat pengeluaran")
        composeRule.onNodeWithContentDescription("Catat pengeluaran").performTextInput("bakso 15rb")
        composeRule.waitForIdle()
        waitForEnabledNode("Simpan")
        composeRule.onNodeWithText("Simpan").performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Rp 35.000").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Riwayat").performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Ubah").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Ubah")[0].performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithContentDescription("Sumber dana", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        // #27 / ADR-018: sumber dana dipilih lewat dropdown akun terdaftar, bukan diketik.
        composeRule.onNodeWithContentDescription("Sumber dana", substring = true).performClick()
        composeRule.onNodeWithTag("edit-account-option-gopay-wallet").performScrollTo().performClick()

        composeRule.onNodeWithContentDescription("Kategori,", substring = true).performClick()
        composeRule.onNodeWithTag("edit-category-option-lain-lain").performScrollTo().performClick()
        composeRule.onNodeWithText("Simpan").performClick()

        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Lain-lain • GoPay • ", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Beranda").performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Rp 50.000").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Dompet").performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Rp 35.000").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun insufficientBalanceRejectsExpenseAndAllowsExactZeroRemaining() {
        scenario.close()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repository = OfflineLedgerRepository(context)
        try {
            repository.addIncome(10_000L, "tunai", "Saldo awal")
            assertTrue(
                runCatching {
                    repository.addQuickEntry(
                        amount = 15_000L,
                        account = "tunai",
                        category = "makan",
                        note = "bakso",
                        tags = emptyList(),
                        fuel = null,
                    )
                }.isFailure,
            )
            assertEquals(1, repository.snapshot().events.size)
        } finally {
            repository.close()
        }
        scenario = ActivityScenario.launch(MainActivity::class.java)

        waitForEnabledNode("Catat pengeluaran")
        val input = composeRule.onNodeWithContentDescription("Catat pengeluaran")
        input.performTextInput("bakso 15rb")
        composeRule.waitForIdle()
        waitForEnabledNode("Simpan")
        composeRule.onNodeWithText("Simpan").performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Saldo Tunai kurang Rp 5.000.").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Catat sebagai saldo tak tercatat & simpan")
                .fetchSemanticsNodes().isNotEmpty()
        }
        // Tanpa menekan aksi jaring pengaman, pengeluaran tetap ditolak (ADR-021).
        val afterReject = OfflineLedgerRepository(context)
        try {
            assertEquals(1, afterReject.snapshot().events.size)
        } finally {
            afterReject.close()
        }

        input.performTextClearance()
        input.performTextInput("bakso 10rb")
        composeRule.waitForIdle()
        waitForEnabledNode("Simpan")
        composeRule.onNodeWithText("Simpan").performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("bakso").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Dompet").performClick()
        scrollWalletToBottom()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Saldo tunai tercatat: Rp 0").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun walletTransferRejectsInsufficientSourceBalance() {
        scenario.close()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repository = OfflineLedgerRepository(context)
        try {
            repository.upsertAccount(
                AccountDefinition("gopay-wallet", "GoPay", AccountKind.EWALLET, listOf("gopay")),
            )
            repository.addIncome(20_000L, "tunai", "Saldo awal")
            assertTrue(
                runCatching {
                    repository.createTransfer("tunai", "gopay-wallet", 25_000L, "Melebihi saldo")
                }.isFailure,
            )
        } finally {
            repository.close()
        }
        scenario = ActivityScenario.launch(MainActivity::class.java)

        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Dompet").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Dompet").performClick()
        composeRule.onNodeWithTag("wallet_screen_list")
            .performScrollToNode(hasText("Transfer antar akun"))
        composeRule.onNodeWithContentDescription("Nominal (rupiah)").performTextInput("25000")
        composeRule.onNodeWithText("Simpan transfer").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText(
                "Saldo Tunai tidak mencukupi (tersisa Rp 20.000).",
            ).fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(
            composeRule.onAllNodesWithText("Catat sebagai saldo tak tercatat & simpan")
                .fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun editTransactionDialogRejectsInsufficientTargetWalletBalance() {
        scenario.close()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repository = OfflineLedgerRepository(context)
        try {
            repository.upsertAccount(
                AccountDefinition("gopay-wallet", "GoPay", AccountKind.EWALLET, listOf("gopay")),
            )
            repository.addIncome(30_000L, "tunai", "Saldo tunai")
            val txId = repository.addQuickEntry(
                amount = 15_000L,
                account = "tunai",
                category = "makan",
                note = "bakso",
                tags = emptyList(),
                fuel = null,
            )
            assertTrue(
                runCatching {
                    repository.updateTransaction(
                        txId,
                        listOf(TransactionChange.Account("gopay-wallet")),
                    )
                }.isFailure,
            )
        } finally {
            repository.close()
        }
        scenario = ActivityScenario.launch(MainActivity::class.java)

        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Riwayat").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Riwayat").performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Ubah").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Ubah")[0].performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithContentDescription("Sumber dana", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        // #27 / ADR-018: sumber dana dipilih lewat dropdown akun terdaftar, bukan diketik.
        composeRule.onNodeWithContentDescription("Sumber dana", substring = true).performClick()
        composeRule.onNodeWithTag("edit-account-option-gopay-wallet").performScrollTo().performClick()
        composeRule.onNodeWithText("Simpan").performClick()

        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Saldo GoPay kurang Rp 15.000.").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Catat sebagai saldo tak tercatat & simpan")
                .fetchSemanticsNodes().isNotEmpty()
        }
        val afterReject = OfflineLedgerRepository(context)
        try {
            assertEquals(0, afterReject.snapshot().events.count { it.type == "tx.updated" })
        } finally {
            afterReject.close()
        }
    }

    @Test
    fun walletShowsCombinedTotalBalanceAcrossAccounts() {
        scenario.close()
        val repository = OfflineLedgerRepository(InstrumentationRegistry.getInstrumentation().targetContext)
        try {
            repository.upsertAccount(
                AccountDefinition("gopay-wallet", "GoPay", AccountKind.EWALLET, listOf("gopay")),
            )
            repository.addIncome(150_000L, "gopay-wallet", "Saldo awal gopay")
            repository.addIncome(50_000L, "tunai", "Saldo awal tunai")
        } finally {
            repository.close()
        }
        scenario = ActivityScenario.launch(MainActivity::class.java)

        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Dompet").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Dompet").performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Total saldo gabungan").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithText("Rp 200.000").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithText("Gabungan 2 akun").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun onboardingStartSavesOpeningBalancesAccountsAndAllowance() {
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Atur saldo awal").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Uang tunai di dompet sekarang").performTextInput("100000")

        composeRule.onNodeWithTag("onboarding_screen_list")
            .performScrollToNode(hasText("Tambah akun"))
        composeRule.onNodeWithText("Tambah akun").performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Tambah akun awal").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Nama akun").performTextInput("BCA")
        composeRule.onNodeWithContentDescription("Saldo sekarang (rupiah)").performTextInput("250000")
        composeRule.onNodeWithText("Simpan").performClick()

        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("BCA").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithText("Tambah akun awal").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag("onboarding_screen_list")
            .performScrollToNode(hasText("Tambah akun"))
        composeRule.onNodeWithText("Tambah akun").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Tambah akun awal").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Nama akun").performTextInput("GoPay")
        composeRule.onNodeWithContentDescription("Jenis akun", substring = true).performClick()
        composeRule.onNodeWithTag("onboarding-account-kind-ewallet").performClick()
        composeRule.onNodeWithText("Simpan").performClick()

        composeRule.onNodeWithTag("onboarding_screen_list")
            .performScrollToNode(hasText("Jatah harian (rupiah)"))
        composeRule.onNodeWithContentDescription("Jatah harian (rupiah)").performTextInput("50000")

        composeRule.onNodeWithTag("onboarding_screen_list")
            .performScrollToNode(hasText("Mulai"))
        composeRule.onNodeWithText("Mulai").performClick()

        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Sisa jatah hari ini").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithText("Rp 50.000").fetchSemanticsNodes().isNotEmpty()
        }

        scenario.recreate()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Sisa jatah hari ini").fetchSemanticsNodes().isNotEmpty()
        }

        val repository = OfflineLedgerRepository(InstrumentationRegistry.getInstrumentation().targetContext)
        try {
            val snapshot = repository.snapshot()
            val state = snapshot.state
            assertEquals(100_000L, calculateAccountBalance("tunai", state.transactions.values, state.transfers.values))
            assertEquals(250_000L, calculateAccountBalance("bca", state.transactions.values, state.transfers.values))
            assertEquals(0L, calculateAccountBalance("gopay", state.transactions.values, state.transfers.values))
            assertTrue("bca" in state.accounts && "gopay" in state.accounts)
            assertEquals(2, state.transactions.values.count { it.category == SystemCategories.OPENING_BALANCE })
            assertEquals(SettingValue.Amount(50_000L), state.settings[AllowanceSettings.DAILY])
            assertTrue(AllowanceSettings.START_DATE in state.settings)
        } finally {
            repository.close()
        }
    }

    @Test
    fun onboardingSkipStoresMetadataWithoutEventsAndDoesNotReappear() {
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Atur saldo awal").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("onboarding_screen_list")
            .performScrollToNode(hasText("Lewati"))
        composeRule.onNodeWithText("Lewati").performClick()

        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Sisa jatah hari ini").fetchSemanticsNodes().isNotEmpty()
        }
        scenario.recreate()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Sisa jatah hari ini").fetchSemanticsNodes().isNotEmpty()
        }

        val repository = OfflineLedgerRepository(InstrumentationRegistry.getInstrumentation().targetContext)
        try {
            val snapshot = repository.snapshot()
            assertTrue(snapshot.events.isEmpty())
            assertTrue(snapshot.onboardingDismissed)
        } finally {
            repository.close()
        }
    }

    @Test
    fun homeAdjustmentSavesPairLeavesZeroAndUndoDeletesBoth() {
        scenario.close()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repository = OfflineLedgerRepository(context)
        try {
            repository.addIncome(10_000L, "tunai", "Saldo awal")
        } finally {
            repository.close()
        }
        scenario = ActivityScenario.launch(MainActivity::class.java)

        waitForEnabledNode("Catat pengeluaran")
        composeRule.onNodeWithContentDescription("Catat pengeluaran").performTextInput("bakso 15rb")
        composeRule.waitForIdle()
        waitForEnabledNode("Simpan")
        composeRule.onNodeWithText("Simpan").performClick()

        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Saldo Tunai kurang Rp 5.000.").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Catat sebagai saldo tak tercatat & simpan").performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("bakso").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithText("Urungkan transaksi terakhir").fetchSemanticsNodes().isNotEmpty()
        }

        val afterSave = OfflineLedgerRepository(context)
        try {
            val state = afterSave.snapshot().state
            assertEquals(0L, calculateAccountBalance("tunai", state.transactions.values, state.transfers.values))
            val adjustment = state.transactions.values.single { it.category == SystemCategories.UNRECORDED_CASH }
            assertEquals(TransactionKind.INCOME, adjustment.kind)
            assertEquals(5_000L, adjustment.amount)
        } finally {
            afterSave.close()
        }

        composeRule.onNodeWithText("Urungkan transaksi terakhir").performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Urungkan transaksi terakhir").fetchSemanticsNodes().isEmpty()
        }

        val afterUndo = OfflineLedgerRepository(context)
        try {
            val snapshot = afterUndo.snapshot()
            val state = snapshot.state
            assertEquals(10_000L, calculateAccountBalance("tunai", state.transactions.values, state.transfers.values))
            assertEquals(2, snapshot.events.count { it.type == "tx.deleted" })
            assertTrue(state.transactions.values.none { it.category == SystemCategories.UNRECORDED_CASH })
            assertTrue(state.transactions.values.none { it.note == "bakso" })
        } finally {
            afterUndo.close()
        }
    }

    @Test
    fun historyEditAdjustmentSavesIncomeAndUpdateLeavingZeroBalance() {
        scenario.close()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repository = OfflineLedgerRepository(context)
        try {
            repository.upsertAccount(AccountDefinition("bca", "BCA", AccountKind.BANK, listOf("bca")))
            repository.addIncome(30_000L, "tunai", "Saldo tunai")
            repository.addQuickEntry(
                amount = 15_000L,
                account = "tunai",
                category = "makan",
                note = "bakso",
                tags = emptyList(),
                fuel = null,
            )
        } finally {
            repository.close()
        }
        scenario = ActivityScenario.launch(MainActivity::class.java)

        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Riwayat").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Riwayat").performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Ubah").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Ubah")[0].performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithContentDescription("Sumber dana", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Sumber dana", substring = true).performClick()
        composeRule.onNodeWithTag("edit-account-option-bca").performScrollTo().performClick()
        composeRule.onNodeWithText("Simpan").performClick()

        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Saldo BCA kurang Rp 15.000.").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Catat sebagai saldo tak tercatat & simpan").performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Penyesuaian saldo • BCA • ", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }

        val afterEdit = OfflineLedgerRepository(context)
        try {
            val state = afterEdit.snapshot().state
            assertEquals(0L, calculateAccountBalance("bca", state.transactions.values, state.transfers.values))
            assertEquals(30_000L, calculateAccountBalance("tunai", state.transactions.values, state.transfers.values))
            val adjustment = state.transactions.values.single { it.category == SystemCategories.BALANCE_ADJUSTMENT }
            assertEquals(15_000L, adjustment.amount)
        } finally {
            afterEdit.close()
        }
    }

    @Test
    fun systemCategoriesAreHiddenRejectedInEditorAndRenderedReadable() {
        scenario.close()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repository = OfflineLedgerRepository(context)
        try {
            repository.completeOnboarding(
                cashBalance = 20_000L,
                accounts = listOf(
                    com.eryzee.ruviia.data.OnboardingAccountInput(
                        account = AccountDefinition("bca", "BCA", AccountKind.BANK, listOf("bca")),
                        openingBalance = 0L,
                    ),
                ),
                dailyAllowance = null,
                today = "2026-12-10",
            )
            // Editor repository menolak kategori sistem.
            SystemCategories.ids.forEach { id ->
                assertTrue(
                    runCatching {
                        repository.upsertCategory(CategoryDefinition(id, id, listOf("uji"), daily = false))
                    }.isFailure,
                )
            }
            // Tanpa jatah harian di onboarding, allowance.startDate belum ditulis.
            assertTrue(AllowanceSettings.START_DATE !in repository.snapshot().state.settings)
        } finally {
            repository.close()
        }
        scenario = ActivityScenario.launch(MainActivity::class.java)

        waitForEnabledNode("Catat pengeluaran")
        // Kategori sistem tidak muncul di pemilih kategori Beranda.
        assertTrue(composeRule.onAllNodesWithText("saldo-awal").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("penyesuaian-saldo").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("tunai-tak-tercatat").fetchSemanticsNodes().isEmpty())

        // Riwayat menampilkan nama terbaca ("Saldo awal"), bukan ID mentah.
        composeRule.onNodeWithText("Riwayat").performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Saldo awal • Tunai • ", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(composeRule.onAllNodesWithText("saldo-awal", substring = true).fetchSemanticsNodes().isEmpty())

        // Editor kategori di Pengaturan menolak nama yang menghasilkan ID kategori sistem.
        composeRule.onNodeWithText("Lainnya").performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Atur").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Atur").performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Tambah kategori").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Tambah kategori").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithContentDescription("Nama kategori").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Nama kategori").performTextInput("Saldo awal")
        composeRule.onNodeWithContentDescription("Kata kunci, pisahkan dengan koma").performTextInput("awal")
        composeRule.onAllNodesWithText("Tambah kategori").fetchSemanticsNodes()
        // Klik tombol konfirmasi di dalam sheet (node terakhir berlabel "Tambah kategori").
        val addButtons = composeRule.onAllNodesWithText("Tambah kategori")
        addButtons[addButtons.fetchSemanticsNodes().lastIndex].performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Nama ini dipakai kategori sistem. Gunakan nama lain.")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Batal").performClick()
        composeRule.waitForIdle()
    }

    private fun scrollWalletToBottom() {
        composeRule.onNodeWithTag("wallet_screen_list")
            .performScrollToNode(hasText("Catat selisih tunai"))
    }

    private fun waitForToast(text: String) {
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.mainClock.advanceTimeByFrame()
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForEnabledNode(text: String) {
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            val describedNodes = composeRule.onAllNodesWithContentDescription(text).fetchSemanticsNodes()
            val nodes = if (describedNodes.isNotEmpty()) describedNodes else {
                composeRule.onAllNodesWithText(text).fetchSemanticsNodes()
            }
            nodes.any { node ->
                !node.config.contains(SemanticsProperties.Disabled)
            }
        }
    }
}
