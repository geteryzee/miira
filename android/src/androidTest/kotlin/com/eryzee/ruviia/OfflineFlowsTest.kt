package com.eryzee.ruviia

import android.os.SystemClock
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.text.AnnotatedString
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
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
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Catat pengeluaran").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Catat pengeluaran").performTextInput("bakso 15rb @bca")

        composeRule.onNodeWithText("Simpan").performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("bakso").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Dompet").performClick()
        composeRule.onNodeWithText("Jumlah tunai sekarang").performTextInput("5000")
        composeRule.onNodeWithText("Catat selisih tunai").performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Saldo tunai tercatat: Rp 5.000").fetchSemanticsNodes().isNotEmpty()
        }

        scenario.recreate()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Beranda").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Dompet").performClick()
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
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Catat pengeluaran").fetchSemanticsNodes().isNotEmpty()
        }
        val homeReadyAt = SystemClock.elapsedRealtime()
        composeRule.onNodeWithText("Catat pengeluaran").performTextInput("bakso 15rb @bca")
        val entryEnteredAt = SystemClock.elapsedRealtime()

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
}
