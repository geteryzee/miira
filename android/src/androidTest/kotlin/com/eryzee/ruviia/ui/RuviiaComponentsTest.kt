package com.eryzee.ruviia.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.eryzee.ruviia.theme.RuviiaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RuviiaComponentsTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun textFieldShowsLabelErrorAndAcceptsInput() {
        var currentValue = ""
        composeRule.setContent {
            RuviiaTheme {
                var value by remember { mutableStateOf("") }
                TextField(
                    label = "Nominal",
                    value = value,
                    onValueChange = {
                        value = it
                        currentValue = it
                    },
                    error = "Wajib diisi",
                )
            }
        }

        composeRule.onNodeWithText("Nominal").assertIsDisplayed()
        composeRule.onNodeWithText("Wajib diisi").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Nominal")
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Error))
            .assert(hasSetTextAction())
            .performTextInput("15000")
        composeRule.runOnIdle {
            assertEquals("15000", currentValue)
        }
    }

    @Test
    fun segmentedControlExposesSelectedStateAndUpdates() {
        var selected = "out"
        composeRule.setContent {
            RuviiaTheme {
                var value by remember { mutableStateOf("out") }
                SegmentedControl(
                    label = "Jenis transaksi",
                    options = listOf(
                        SegmentOption("out", "Keluar"),
                        SegmentOption("in", "Masuk"),
                    ),
                    value = value,
                    onValueChange = {
                        value = it
                        selected = it
                    },
                )
            }
        }

        composeRule.onNodeWithContentDescription("Keluar").assertIsSelected()
        composeRule.onNodeWithContentDescription("Masuk").performClick()
        composeRule.onNodeWithContentDescription("Masuk").assertIsSelected()
        composeRule.runOnIdle {
            assertEquals("in", selected)
        }
    }

    @Test
    fun confirmDialogShowsActions() {
        var dismissed = false
        var confirmed = false
        composeRule.setContent {
            RuviiaTheme {
                ConfirmDialog(
                    title = "Hapus transaksi?",
                    description = "Tindakan ini tidak dapat dibatalkan.",
                    confirmLabel = "Hapus",
                    dismissLabel = "Batal",
                    onDismiss = { dismissed = true },
                    onConfirm = { confirmed = true },
                )
            }
        }

        composeRule.onNodeWithText("Hapus transaksi?").assertIsDisplayed()
        composeRule.onNodeWithText("Tindakan ini tidak dapat dibatalkan.").assertIsDisplayed()
        composeRule.onNodeWithText("Batal").performClick()
        composeRule.onNodeWithText("Hapus").performClick()
        composeRule.runOnIdle {
            assertTrue(dismissed)
            assertTrue(confirmed)
        }
    }

    @Test
    fun disabledButtonIsNotEnabled() {
        composeRule.setContent {
            RuviiaTheme {
                Button(onClick = {}, enabled = false) {
                    Text("Kirim")
                }
            }
        }

        composeRule.onNodeWithText("Kirim").assertIsNotEnabled()
    }

    @Test
    fun bottomNavDisplaysSlotsAndTriggersSelectAndMore() {
        var selectedId = "home"
        var moreOpened = false
        composeRule.setContent {
            RuviiaTheme {
                var active by remember { mutableStateOf("home") }
                BottomNav(
                    items = listOf(
                        BottomNavItem("home", "Beranda", icon = { Text("H") }),
                        BottomNavItem("income", "Pemasukan", icon = { Text("P") }),
                        BottomNavItem("history", "Riwayat", icon = { Text("R") }),
                        BottomNavItem("wallet", "Dompet", icon = { Text("D") }),
                    ),
                    activeId = active,
                    onSelect = {
                        active = it
                        selectedId = it
                    },
                    onOpenMore = { moreOpened = true },
                )
            }
        }

        composeRule.onNodeWithText("Beranda").assertIsSelected()
        composeRule.onNodeWithText("Pemasukan").assertIsDisplayed()
        composeRule.onNodeWithText("Riwayat").performClick()
        composeRule.onNodeWithText("Riwayat").assertIsSelected()
        composeRule.onNodeWithText("Dompet").assertIsDisplayed()
        composeRule.onNodeWithText("Lainnya").performClick()
        composeRule.runOnIdle {
            assertEquals("history", selectedId)
            assertTrue(moreOpened)
        }
    }

    @Test
    fun sheetAndNavItemDisplayContentAndCloseOnSelect() {
        var clickedItem = false
        composeRule.setContent {
            RuviiaTheme {
                var open by remember { mutableStateOf(true) }
                Sheet(
                    open = open,
                    onOpenChange = { open = it },
                    title = "Menu lainnya",
                ) {
                    NavItem(
                        label = "Bensin",
                        onClick = {
                            clickedItem = true
                            open = false
                        },
                    )
                }
            }
        }

        composeRule.onNodeWithText("Menu lainnya").assertIsDisplayed()
        composeRule.onNodeWithText("Bensin").performClick()
        composeRule.onNodeWithText("Menu lainnya").assertDoesNotExist()
        composeRule.runOnIdle {
            assertTrue(clickedItem)
        }
    }

    @Test
    fun toastBannerDisplaysTitleAndRunsAction() {
        var actionTriggered = false
        var dismissed = false
        composeRule.mainClock.autoAdvance = false
        try {
            composeRule.setContent {
                RuviiaTheme {
                    ToastBanner(
                        toast = ToastMessage(
                            id = 1L,
                            title = "Tersimpan",
                            description = "Rp 15.000",
                            tone = ToastTone.Success,
                            actionLabel = "Urungkan",
                            onAction = { actionTriggered = true },
                        ),
                        onDismiss = { dismissed = true },
                    )
                }
            }

            composeRule.mainClock.advanceTimeBy(300L)
            composeRule.onNodeWithText("Tersimpan").assertIsDisplayed()
            composeRule.onNodeWithText("Urungkan").performClick()
            composeRule.runOnIdle {
                assertTrue(actionTriggered)
                assertTrue(dismissed)
            }
        } finally {
            composeRule.mainClock.autoAdvance = true
        }
    }

    @Test
    fun sheetAcceptsTextInputAndKeepsSheetOpenOnPanelTap() {
        var openState = true
        var categoryValue = ""
        composeRule.setContent {
            RuviiaTheme {
                var open by remember { mutableStateOf(true) }
                var name by remember { mutableStateOf("") }
                Sheet(
                    open = open,
                    onOpenChange = {
                        open = it
                        openState = it
                    },
                    title = "Ubah kategori",
                    ground = SheetGround.Raised,
                ) {
                    TextField(
                        label = "Nama kategori",
                        value = name,
                        onValueChange = {
                            name = it
                            categoryValue = it
                        },
                        singleLine = true,
                    )
                }
            }
        }

        composeRule.onNodeWithText("Ubah kategori").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Nama kategori").performTextInput("Jajan malam")
        composeRule.onNodeWithText("Ubah kategori").performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Ubah kategori").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Ubah kategori").assertIsDisplayed()
        composeRule.runOnIdle {
            assertTrue(openState)
            assertEquals("Jajan malam", categoryValue)
        }
    }

    @Test
    fun comboboxFiltersOptionsAndSelectsMatch() {
        var selected: String? = null
        composeRule.setContent {
            RuviiaTheme {
                var value by remember { mutableStateOf<String?>(null) }
                Combobox(
                    label = "Kategori",
                    options = listOf(
                        ComboboxOption("makan", "Makan", "warung, bakso", testTag = "combo-makan"),
                        ComboboxOption("lain-lain", "Lain-lain", "umum", testTag = "combo-lain"),
                    ),
                    value = value,
                    onValueChange = {
                        value = it
                        selected = it
                    },
                    placeholder = "Cari kategori…",
                )
            }
        }

        composeRule.onNodeWithContentDescription("Kategori").performTextInput("lain")
        composeRule.onNodeWithTag("combo-lain").assertIsDisplayed()
        composeRule.onNodeWithTag("combo-makan").assertDoesNotExist()
        composeRule.onNodeWithTag("combo-lain").performClick()
        composeRule.runOnIdle {
            assertEquals("lain-lain", selected)
        }
    }

    @Test
    fun comboboxKeepsUnmatchedTextAndReportsItInsteadOfReverting() {
        var selected: String? = "makan"
        var unmatched: String? = null
        composeRule.setContent {
            RuviiaTheme {
                var value by remember { mutableStateOf<String?>("makan") }
                Combobox(
                    label = "Kategori",
                    options = listOf(
                        ComboboxOption("makan", "Makan"),
                        ComboboxOption("lain-lain", "Lain-lain"),
                    ),
                    value = value,
                    onValueChange = {
                        value = it
                        selected = it
                    },
                    onUnmatchedChange = { unmatched = it },
                )
            }
        }

        // #27: teks tanpa kecocokan tetap di field dan dilaporkan, pilihan lama tidak diam-diam dipakai.
        val field = composeRule.onNodeWithContentDescription("Kategori")
        field.performTextClearance()
        field.performTextInput("xyz")
        field.performImeAction()
        composeRule.runOnIdle {
            assertEquals("makan", selected)
            assertEquals("xyz", unmatched)
        }
        field.assert(hasText("xyz"))

        field.performTextClearance()
        field.performTextInput("lain")
        field.performImeAction()
        composeRule.runOnIdle {
            assertEquals("lain-lain", selected)
            assertEquals(null, unmatched)
        }
        field.assert(hasText("Lain-lain"))
    }

    @Test
    fun dialogAcceptsTextInputKeepsFooterVisibleAndClearsFocusOnCardTap() {
        var openState = true
        var savedAmount = ""
        var savedNote = ""
        var saveClicked = false
        composeRule.setContent {
            RuviiaTheme {
                var open by remember { mutableStateOf(true) }
                var amount by remember { mutableStateOf("") }
                var note by remember { mutableStateOf("") }
                if (open) {
                    Dialog(
                        onDismissRequest = {
                            open = false
                            openState = false
                        },
                        children = {
                            DialogContent(
                                title = "Ubah transaksi",
                                children = {
                                    TextField(
                                        label = "Nominal",
                                        value = amount,
                                        onValueChange = {
                                            amount = it
                                            savedAmount = it
                                        },
                                        singleLine = true,
                                    )
                                    TextField(
                                        label = "Catatan",
                                        value = note,
                                        onValueChange = {
                                            note = it
                                            savedNote = it
                                        },
                                        singleLine = true,
                                    )
                                },
                                footer = {
                                    Button(
                                        variant = ButtonVariant.Ghost,
                                        onClick = {
                                            open = false
                                            openState = false
                                        },
                                    ) {
                                        Text("Batal")
                                    }
                                    Button(
                                        variant = ButtonVariant.Primary,
                                        onClick = { saveClicked = true },
                                    ) {
                                        Text("Simpan")
                                    }
                                },
                            )
                        },
                    )
                }
            }
        }

        composeRule.onNodeWithText("Ubah transaksi").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Nominal").performTextInput("15000")
        composeRule.onNodeWithContentDescription("Catatan").performTextInput("Bakso")
        composeRule.onNodeWithText("Ubah transaksi").performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("Ubah transaksi").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Simpan").assertIsDisplayed().performClick()
        composeRule.runOnIdle {
            assertTrue(openState)
            assertEquals("15000", savedAmount)
            assertEquals("Bakso", savedNote)
            assertTrue(saveClicked)
        }
    }
}
