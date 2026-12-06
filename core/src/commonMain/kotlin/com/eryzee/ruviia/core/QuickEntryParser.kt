package com.eryzee.ruviia.core

data class ParsedQuickEntry(
    val amount: Long,
    val note: String,
    val account: String,
    val tags: List<String>,
    val fuel: FuelInput?,
    val suggestedCategoryId: String?,
    val accountWasExplicit: Boolean = false,
)

data class FuelInput(
    val litersMilli: Long? = null,
    val litersEstimated: Boolean = false,
    val odometerKm: Long? = null,
    val full: Boolean = false,
)

sealed interface QuickEntryResult {
    data class Success(val entry: ParsedQuickEntry) : QuickEntryResult
    data class Failure(val reason: QuickEntryFailure) : QuickEntryResult
}

enum class QuickEntryFailure {
    EMPTY_INPUT,
    MISSING_AMOUNT,
    INVALID_AMOUNT,
    AMBIGUOUS_AMOUNT,
    MULTIPLE_AMOUNTS,
    INVALID_SPECIAL_TOKEN,
    UNKNOWN_ACCOUNT,
}

object QuickEntryParser {
    private val numberPattern = Regex(
        """(\d+(?:[.,]\d+)?)(?:\s*(ribu|rb|k|juta|jt))?""",
        RegexOption.IGNORE_CASE,
    )
    private val literPattern = Regex("""\d+(?:[.,]\d+)?\s*L\b""", RegexOption.IGNORE_CASE)
    private val odometerPattern = Regex("""\bodo\s+(\d+)\b""", RegexOption.IGNORE_CASE)
    private val tagPattern = Regex("""#([A-Za-z0-9_-]+)""")
    private val accountPattern = Regex("""@([A-Za-z0-9_-]+)""")
    private val fullPattern = Regex("""\bpenuh\b""", RegexOption.IGNORE_CASE)
    private val fuelPattern = Regex("""\b(?:bensin|bbm|pertalite|pertamax)\b""", RegexOption.IGNORE_CASE)

    fun parse(
        input: String,
        fuelPricePerLiter: Long? = null,
        defaultAccount: String = "tunai",
        accounts: List<AccountDefinition> = emptyList(),
    ): QuickEntryResult {
        if (input.isBlank()) return QuickEntryResult.Failure(QuickEntryFailure.EMPTY_INPUT)

        val literMatches = literPattern.findAll(input).toList()
        val odometerMatches = odometerPattern.findAll(input).toList()
        val numberMatches = numberPattern.findAll(input).filterNot { match ->
            isInsideOdometer(input, match.range.first) ||
                literMatches.any { match.range.first >= it.range.first && match.range.last <= it.range.last }
        }.toList()

        if (numberMatches.isEmpty()) return QuickEntryResult.Failure(QuickEntryFailure.MISSING_AMOUNT)
        if (numberMatches.any { input.getOrNull(it.range.first - 1) == '-' }) {
            return QuickEntryResult.Failure(QuickEntryFailure.INVALID_AMOUNT)
        }

        val amount = when (numberMatches.size) {
            1 -> parseAmount(numberMatches.single())
                ?: return QuickEntryResult.Failure(
                    if (numberMatches.single().groupValues[2].isEmpty()) {
                        QuickEntryFailure.AMBIGUOUS_AMOUNT
                    } else {
                        QuickEntryFailure.INVALID_AMOUNT
                    },
                )
            2 -> parseCombinedAmount(numberMatches[0], numberMatches[1], input)
                ?: return QuickEntryResult.Failure(QuickEntryFailure.MULTIPLE_AMOUNTS)
            else -> return QuickEntryResult.Failure(QuickEntryFailure.MULTIPLE_AMOUNTS)
        }
        if (amount <= 0L) return QuickEntryResult.Failure(QuickEntryFailure.INVALID_AMOUNT)

        val liters = literMatches.singleOrNull()?.let { parseLitersMilli(it.value) }
        val odometer = odometerMatches.singleOrNull()?.groupValues?.get(1)?.toLongOrNull()
        if ((literMatches.isNotEmpty() && (liters == null || liters <= 0L)) ||
            (odometerMatches.isNotEmpty() && odometer == null) ||
            literMatches.size > 1 || odometerMatches.size > 1
        ) {
            return QuickEntryResult.Failure(QuickEntryFailure.INVALID_SPECIAL_TOKEN)
        }

        val accountAlias = accountPattern.find(input)?.groupValues?.get(1)?.lowercase()
        val matchedAccount = accountAlias?.let { alias ->
            accounts.firstOrNull { account ->
                account.aliases.any { it.equals(alias, ignoreCase = true) }
            }
        }
        if (accountAlias != null && matchedAccount == null) {
            return QuickEntryResult.Failure(QuickEntryFailure.UNKNOWN_ACCOUNT)
        }
        val account = matchedAccount?.id ?: defaultAccount
        val tags = tagPattern.findAll(input).map { it.groupValues[1] }.toList()
        val note = removeTokens(input, numberMatches, literMatches, odometerMatches)
        val hasFuel = fuelPattern.containsMatchIn(input)
        val isEstimated = hasFuel && literMatches.isEmpty()
        val fuel = if (hasFuel || literMatches.isNotEmpty() || odometerMatches.isNotEmpty() || fullPattern.containsMatchIn(input)) {
            FuelInput(
                litersMilli = liters ?: if (isEstimated) estimateLitersMilli(amount, fuelPricePerLiter) else null,
                litersEstimated = isEstimated,
                odometerKm = odometer,
                full = fullPattern.containsMatchIn(input),
            )
        } else {
            null
        }

        return QuickEntryResult.Success(
            ParsedQuickEntry(
                amount = amount,
                note = note,
                account = account,
                tags = tags,
                fuel = fuel,
                suggestedCategoryId = CategoryGuesser.guess(note)?.id,
                accountWasExplicit = accountAlias != null,
            ),
        )
    }

    private fun isInsideOdometer(input: String, index: Int): Boolean =
        odometerPattern.findAll(input).any { index >= it.range.first && index <= it.range.last }

    private fun parseAmount(match: MatchResult): Long? {
        val number = match.groupValues[1]
        val suffix = match.groupValues[2].lowercase()
        return when (suffix) {
            "rb", "ribu", "k" -> parseInteger(number)?.multiplyOrNull(1_000L)
            "jt", "juta" -> parseMillions(number)
            else -> parsePlainRupiah(number)
        }
    }

    private fun parseCombinedAmount(first: MatchResult, second: MatchResult, input: String): Long? {
        val firstSuffix = first.groupValues[2].lowercase()
        val secondSuffix = second.groupValues[2].lowercase()
        if (firstSuffix !in setOf("jt", "juta")) return null
        if (second.groupValues[1].contains(',') || second.groupValues[1].contains('.')) return null
        if (secondSuffix !in setOf("", "rb", "ribu", "k")) return null

        val between = input.substring(first.range.last + 1, second.range.first)
        if (between.isNotEmpty() && !between.all(Char::isWhitespace)) return null

        val millions = parseMillions(first.groupValues[1]) ?: return null
        val remainder = parseInteger(second.groupValues[1])?.multiplyOrNull(1_000L) ?: return null
        return millions.addOrNull(remainder)
    }

    private fun parsePlainRupiah(number: String): Long? {
        if (number.all(Char::isDigit)) return number.toLongOrNull()
        if (!Regex("""\d{1,3}(?:\.\d{3})+""").matches(number)) return null
        return number.replace(".", "").toLongOrNull()
    }

    private fun parseInteger(number: String): Long? =
        if (number.all(Char::isDigit)) number.toLongOrNull() else null

    private fun parseMillions(number: String): Long? {
        val separator = number.firstOrNull { it == ',' || it == '.' }
        if (separator == null) return parseInteger(number)?.multiplyOrNull(1_000_000L)
        if (number.count { it == separator } != 1) return null

        val parts = number.split(separator)
        if (parts.size != 2 || parts[0].isEmpty() || parts[1].isEmpty() || parts[1].length > 6) return null
        val whole = parseInteger(parts[0])?.multiplyOrNull(1_000_000L) ?: return null
        val fraction = parseInteger(parts[1]) ?: return null
        val scale = powerOfTen(parts[1].length) ?: return null
        val fractionalRupiah = fraction.multiplyOrNull(1_000_000L / scale) ?: return null
        return whole.addOrNull(fractionalRupiah)
    }

    private fun parseLitersMilli(value: String): Long? {
        val number = value.dropLastWhile { it.isLetter() }.trim()
        val separator = number.firstOrNull { it == ',' || it == '.' }
        if (separator == null) return parseInteger(number)?.multiplyOrNull(1_000L)
        if (number.count { it == separator } != 1) return null
        val parts = number.split(separator)
        if (parts.size != 2 || parts[0].isEmpty() || parts[1].isEmpty() || parts[1].length > 3) return null
        val whole = parseInteger(parts[0])?.multiplyOrNull(1_000L) ?: return null
        val fraction = parseInteger(parts[1]) ?: return null
        val scale = powerOfTen(parts[1].length) ?: return null
        return whole.addOrNull(fraction.multiplyOrNull(1_000L / scale) ?: return null)
    }

    private fun powerOfTen(exponent: Int): Long? {
        var result = 1L
        repeat(exponent) { result = result.multiplyOrNull(10L) ?: return null }
        return result
    }

    private fun removeTokens(
        input: String,
        amounts: List<MatchResult>,
        liters: List<MatchResult>,
        odometers: List<MatchResult>,
    ): String {
        val chars = input.toCharArray()
        (amounts + liters + odometers + tagPattern.findAll(input).toList() +
            accountPattern.findAll(input).toList() + fullPattern.findAll(input).toList()
        ).forEach { match ->
            for (index in match.range) chars[index] = ' '
        }
        Regex("""\bRp(?=\s|\d)""", RegexOption.IGNORE_CASE).findAll(chars.concatToString()).forEach { match ->
            for (index in match.range) chars[index] = ' '
        }
        return chars.concatToString().replace(Regex("""\s+"""), " ").trim().trim(',', '.', '-', ':')
    }
}

private fun Long.multiplyOrNull(other: Long): Long? {
    if (this < 0L || other < 0L) return null
    if (other != 0L && this > Long.MAX_VALUE / other) return null
    return this * other
}

private fun Long.addOrNull(other: Long): Long? {
    if (other < 0L || this > Long.MAX_VALUE - other) return null
    return this + other
}
