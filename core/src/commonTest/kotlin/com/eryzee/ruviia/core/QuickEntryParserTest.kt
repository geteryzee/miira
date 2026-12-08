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

    @Test
    fun ignoresWeightAndQuantityUnitsWhenParsingAmount() {
        val accounts = listOf(
            AccountDefinition("kas", "Kas", AccountKind.CASH, listOf("kas")),
        )
        val cases = listOf(
            Triple("Garam 500gr 11k @kas", 11_000L, "Garam 500gr"),
            Triple("Garam 500 gr 11k", 11_000L, "Garam 500 gr"),
            Triple("beras 5kg 75rb", 75_000L, "beras 5kg"),
            Triple("beras 5 kg 75rb", 75_000L, "beras 5 kg"),
            Triple("air 600ml 5k", 5_000L, "air 600ml"),
            Triple("kopi 2pcs 30rb", 30_000L, "kopi 2pcs"),
            Triple("mie 2x 15k", 15_000L, "mie 2x"),
            Triple("gula 250g 6000", 6_000L, "gula 250g"),
            Triple("roti 1,5kg 25rb", 25_000L, "roti 1,5kg"),
        )

        cases.forEach { (input, expectedAmount, expectedNote) ->
            val parsed = assertIs<QuickEntryResult.Success>(
                QuickEntryParser.parse(input, accounts = accounts),
                input,
            ).entry
            assertEquals(expectedAmount, parsed.amount, input)
            assertEquals(expectedNote, parsed.note, input)
        }

        val withTagNumber = assertIs<QuickEntryResult.Success>(
            QuickEntryParser.parse("kopi 25k #klien2 @kas", accounts = accounts),
        ).entry
        assertEquals(25_000L, withTagNumber.amount)
        assertEquals("kas", withTagNumber.account)
        assertEquals(listOf("klien2"), withTagNumber.tags)
        assertEquals("kopi", withTagNumber.note)

        val unitOnly = assertIs<QuickEntryResult.Failure>(QuickEntryParser.parse("Garam 500gr"))
        assertEquals(QuickEntryFailure.MISSING_AMOUNT, unitOnly.reason)

        val multiple = assertIs<QuickEntryResult.Failure>(QuickEntryParser.parse("bakso 15rb 20rb"))
        assertEquals(QuickEntryFailure.MULTIPLE_AMOUNTS, multiple.reason)

        val ambiguous = assertIs<QuickEntryResult.Failure>(QuickEntryParser.parse("1,5"))
        assertEquals(QuickEntryFailure.AMBIGUOUS_AMOUNT, ambiguous.reason)
    }

    @Test
    fun parsesSpacedUnitsSmallQuantitiesRpDotDecimalsAndFractions() {
        val cases = listOf(
            Triple("kangkung 3 ikat 5k", 5_000L, "kangkung 3 ikat"),
            Triple("kangkung 3 ikat 5000", 5_000L, "kangkung 3 ikat"),
            Triple("telur 6 butir tempe 2 papan 25rb", 25_000L, "telur 6 butir tempe 2 papan"),
            Triple("kue 2 loyang 80rb", 80_000L, "kue 2 loyang"),
            Triple("gula 1/2 kg 8k", 8_000L, "gula 1/2 kg"),
            Triple("kangkung 1/2 ikat 3k", 3_000L, "kangkung 1/2 ikat"),
            Triple("kue 1/2 loyang 40k", 40_000L, "kue 1/2 loyang"),
            Triple("bakso rp 15 k", 15_000L, "bakso"),
            Triple("bakso rp. 5000", 5_000L, "bakso"),
            Triple("bakso Rp.5000", 5_000L, "bakso"),
            Triple("es teh 5 rb", 5_000L, "es teh"),
            Triple("cicilan 1 jt", 1_000_000L, "cicilan"),
            Triple("cicilan 0.5 jt", 500_000L, "cicilan"),
            Triple("cicilan 0,5 jt", 500_000L, "cicilan"),
            Triple("cicilan 1/2 jt", 500_000L, "cicilan"),
            Triple("cicilan 1/2jt", 500_000L, "cicilan"),
            Triple("cicilan 1/4 juta", 250_000L, "cicilan"),
            Triple("cicilan 3/4 jt", 750_000L, "cicilan"),
            Triple("parkir 1/2 rb", 500L, "parkir"),
            Triple("parkir 1/2 k", 500L, "parkir"),
            Triple("parkir 0.5 k", 500L, "parkir"),
            Triple("kopi 1,5 rb", 1_500L, "kopi"),
            Triple("kangkung 3 ikat rp. 5000", 5_000L, "kangkung 3 ikat"),
            Triple("kangkung 3 ikat 2 jt 500 rb", 2_500_000L, "kangkung 3 ikat"),
        )

        cases.forEach { (input, expectedAmount, expectedNote) ->
            val parsed = assertIs<QuickEntryResult.Success>(
                QuickEntryParser.parse(input),
                input,
            ).entry
            assertEquals(expectedAmount, parsed.amount, input)
            assertEquals(expectedNote, parsed.note, input)
        }

        assertEquals(
            QuickEntryFailure.MISSING_AMOUNT,
            assertIs<QuickEntryResult.Failure>(QuickEntryParser.parse("kangkung 3 ikat")).reason,
        )
        assertEquals(
            QuickEntryFailure.MULTIPLE_AMOUNTS,
            assertIs<QuickEntryResult.Failure>(QuickEntryParser.parse("nasi 2 15rb")).reason,
        )
        assertEquals(
            QuickEntryFailure.MULTIPLE_AMOUNTS,
            assertIs<QuickEntryResult.Failure>(QuickEntryParser.parse("parkir 500 makan 15rb")).reason,
        )
        assertEquals(
            QuickEntryFailure.MULTIPLE_AMOUNTS,
            assertIs<QuickEntryResult.Failure>(QuickEntryParser.parse("parkir 2000 makan 15rb")).reason,
        )
        assertEquals(
            QuickEntryFailure.INVALID_AMOUNT,
            assertIs<QuickEntryResult.Failure>(QuickEntryParser.parse("cicilan 1/3 jt")).reason,
        )
        assertEquals(
            QuickEntryFailure.INVALID_AMOUNT,
            assertIs<QuickEntryResult.Failure>(QuickEntryParser.parse("cicilan 1/0 jt")).reason,
        )
        assertIs<QuickEntryResult.Failure>(QuickEntryParser.parse("diskon 1/2"))
        assertEquals(
            QuickEntryFailure.INVALID_AMOUNT,
            assertIs<QuickEntryResult.Failure>(QuickEntryParser.parse("bakso 15.000rb")).reason,
        )
    }
}
