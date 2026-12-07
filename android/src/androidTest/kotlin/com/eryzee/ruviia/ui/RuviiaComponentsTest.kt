package com.eryzee.ruviia.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eryzee.ruviia.theme.RuviiaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RuviiaComponentsTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun outlinedTextFieldShowsLabelAndError() {
        composeRule.setContent {
            RuviiaTheme {
                OutlinedTextField(
                    value = "",
                    onValueChange = {},
                    label = "Nominal",
                    isError = true,
                    errorMessage = "Nominal tidak valid",
                )
            }
        }

        composeRule.onNodeWithText("Nominal").assertIsDisplayed()
        composeRule.onNodeWithText("Nominal tidak valid").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Nominal").assertIsDisplayed()
    }

    @Test
    fun segmentedControlExposesSelectedStateAndUpdates() {
        var selected = "a"
        composeRule.setContent {
            RuviiaTheme {
                RuviiaSegmentedControl(
                    options = listOf(
                        SegmentOption("a", "A"),
                        SegmentOption("b", "B"),
                    ),
                    selectedValue = selected,
                    onSelected = { selected = it },
                )
            }
        }

        composeRule.onNodeWithText("A").assertIsSelected()
        composeRule.onNodeWithText("B").performClick()
        composeRule.runOnIdle { assertEquals("b", selected) }
    }

    @Test
    fun confirmDialogShowsActions() {
        var confirmed = false
        composeRule.setContent {
            RuviiaTheme {
                ConfirmDialog(
                    title = "Hapus",
                    message = "Yakin hapus?",
                    confirmLabel = "Hapus",
                    dismissLabel = "Batal",
                    onDismiss = {},
                    onConfirm = { confirmed = true },
                    destructive = true,
                )
            }
        }

        composeRule.onNodeWithText("Hapus").assertIsDisplayed()
        composeRule.onNodeWithText("Yakin hapus?").assertIsDisplayed()
        composeRule.onNodeWithText("Batal").assertIsDisplayed()
        composeRule.onNode(hasText("Hapus") and androidx.compose.ui.test.hasClickAction()).performClick()
        composeRule.runOnIdle { assertEquals(true, confirmed) }
    }

    @Test
    fun disabledButtonIsNotEnabled() {
        composeRule.setContent {
            RuviiaTheme {
                Button(onClick = {}, enabled = false) {
                    androidx.compose.material3.Text("Simpan")
                }
            }
        }

        composeRule.onNodeWithText("Simpan").assertIsNotEnabled()
    }
}
