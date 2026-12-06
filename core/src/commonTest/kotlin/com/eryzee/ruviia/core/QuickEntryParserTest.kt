package com.eryzee.ruviia.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class QuickEntryParserTest {
    @Test
    fun parsesRequiredAmounts() {
        val cases = listOf(
            "15000" to 15_000L,
            "15.000" to 15_000L,
            "15rb" to 15_000L,
            "15 rb" to 15_000L,
            "15ribu" to 15_000L,
            "15k" to 15_000L,
            "15K" to 15_000L,
            "1,5jt" to 1_500_000L,
            "1.5jt" to 1_500_000L,
            "1,5 juta" to 1_500_000L,
            "2jt500" to 2_500_000L,
            "2jt 500rb" to 2_500_000L,
            "500" to 500L,
            "Rp 15.000" to 15_000L,
            "Rp15rb" to 15_000L,
        )

        cases.forEach { (input, amount) ->
            val result = assertIs<QuickEntryResult.Success>(QuickEntryParser.parse(input))
            assertEquals(amount, result.entry.amount, input)
        }
    }

    @Test
    fun rejectsAmbiguousAndInvalidAmounts() {
        listOf(
            "",
            "   ",
            "bakso",
            "1,5",
            "15.00",
            "bakso 15rb 20rb",
            "0",
            "-15",
            "999999999999999999999999",
        ).forEach { input ->
            assertIs<QuickEntryResult.Failure>(QuickEntryParser.parse(input), input)
        }
    }

    @Test
    fun parsesSpecialTokensWithoutTreatingThemAsAmounts() {
        val result = assertIs<QuickEntryResult.Success>(
            QuickEntryParser.parse(
                "bensin 50rb 3,2L odo 12450 penuh #motor @gopay",
                accounts = listOf(
                    AccountDefinition("gopay-wallet", "GoPay", AccountKind.EWALLET, listOf("gopay")),
                ),
            ),
        ).entry

        assertEquals(50_000L, result.amount)
        assertEquals("gopay-wallet", result.account)
        assertEquals(true, result.accountWasExplicit)
        assertEquals(listOf("motor"), result.tags)
        assertEquals(
            FuelInput(litersMilli = 3_200L, odometerKm = 12_450L, full = true),
            result.fuel,
        )
        assertEquals("bensin", result.note)
    }

    @Test
    fun estimatesFuelLitersOnlyFromAProvidedPrice() {
        val result = assertIs<QuickEntryResult.Success>(
            QuickEntryParser.parse("bensin 30rb", fuelPricePerLiter = 15_000L),
        ).entry
        assertEquals(FuelInput(litersMilli = 2_000L, litersEstimated = true), result.fuel)

        val withoutPrice = assertIs<QuickEntryResult.Success>(
            QuickEntryParser.parse("bensin 30rb"),
        ).entry
        assertEquals(FuelInput(litersEstimated = true), withoutPrice.fuel)
    }

    @Test
    fun defaultsAccountAndKeepsUnrecognizedWordsAsNote() {
        val result = assertIs<QuickEntryResult.Success>(
            QuickEntryParser.parse("bakso pedas 15rb"),
        ).entry

        assertEquals("tunai", result.account)
        assertEquals("bakso pedas", result.note)
        assertEquals("makan", result.suggestedCategoryId)
    }

    @Test
    fun usesSelectedAccountUnlessAnExplicitAccountAliasOverridesIt() {
        val accounts = listOf(
            AccountDefinition("mandiri-main", "Mandiri", AccountKind.BANK, listOf("mandiri")),
            AccountDefinition("gopay-wallet", "GoPay", AccountKind.EWALLET, listOf("gopay")),
        )

        val selected = assertIs<QuickEntryResult.Success>(
            QuickEntryParser.parse(
                "beli kopi 25k",
                defaultAccount = "mandiri-main",
                accounts = accounts,
            ),
        ).entry
        assertEquals("mandiri-main", selected.account)
        assertEquals(false, selected.accountWasExplicit)
        assertEquals("beli kopi", selected.note)

        val explicit = assertIs<QuickEntryResult.Success>(
            QuickEntryParser.parse(
                "beli kopi 25k @gopay",
                defaultAccount = "mandiri-main",
                accounts = accounts,
            ),
        ).entry
        assertEquals("gopay-wallet", explicit.account)
        assertEquals(true, explicit.accountWasExplicit)
        assertEquals("beli kopi", explicit.note)

        val unknownAlias = assertIs<QuickEntryResult.Failure>(
            QuickEntryParser.parse("kopi 25k @legacy", defaultAccount = "mandiri-main", accounts = accounts),
        )
        assertEquals(QuickEntryFailure.UNKNOWN_ACCOUNT, unknownAlias.reason)
    }
}
