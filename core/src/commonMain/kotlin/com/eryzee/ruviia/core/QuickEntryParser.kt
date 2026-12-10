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
    private data class AmountToken(
        val range: IntRange,
        val valueText: String,
        val suffix: String,
        val isFraction: Boolean = false,
        val numeratorText: String = "",
        val denominatorText: String = "",
    )

    private val numberPattern = Regex(
        """(\d+(?:[.,]\d+)?)(?:\s*(ribu|rb|k|juta|jt))?""",
        RegexOption.IGNORE_CASE,
    )
    private val fractionPattern = Regex(
        """(\d+)\s*/\s*(\d+)(?:\s*(ribu|rb|k|juta|jt))?""",
        RegexOption.IGNORE_CASE,
    )
    private val literPattern = Regex("""\d+(?:[.,]\d+)?\s*L\b""", RegexOption.IGNORE_CASE)
    private val unitPattern = Regex(
        """(?:\d+\s*/\s*\d+|\d+(?:[.,]\d+)?)\s*(?:gr|gram|g|kg|mg|ons|ml|cc|pcs|buah|biji|bks|bungkus|pak|pack|box|dus|btl|botol|klg|kaleng|sct|sachet|porsi|gelas|cup|lbr|lembar|roll|lusin|kodi|kali|cm|mm|km|gb|mb|tb|x|ikat|butir|potong|ekor|papan|siung|batang|helai|pasang|piring|mangkuk|mangkok|cangkir|kantong|strip|sisir|unit|set|tiket|orang|org|hari|jam|menit|malam|bulan|tahun)\b""",
        RegexOption.IGNORE_CASE,
    )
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
        val tagMatches = tagPattern.findAll(input).toList()
        val accountMatches = accountPattern.findAll(input).toList()
        val unitMatches = unitPattern.findAll(input).filter { match ->
            input.getOrNull(match.range.first - 1)?.isLetterOrDigit() != true
        }.toList()

        val fractionTokens = fractionPattern.findAll(input).filterNot { match ->
            isInsideOdometer(input, match.range.first) ||
                overlapsAny(match, literMatches) ||
                overlapsAny(match, tagMatches) ||
                overlapsAny(match, accountMatches) ||
                overlapsAny(match, unitMatches) ||
                input.getOrNull(match.range.last + 1)?.isLetter() == true ||
                !hasValidLeadingBoundary(match.range.first, input, emptyList())
        }.map { match ->
            AmountToken(
                range = match.range,
                valueText = match.value,
                suffix = match.groupValues[3],
                isFraction = true,
                numeratorText = match.groupValues[1],
                denominatorText = match.groupValues[2],
            )
        }.toList()

        val fractionRanges = fractionTokens.map(AmountToken::range)
        val rawNumberMatches = numberPattern.findAll(input).toList()
        val numberTokens = rawNumberMatches.filterNot { match ->
            isInsideOdometer(input, match.range.first) ||
                overlapsAny(match, literMatches) ||
                overlapsAny(match, tagMatches) ||
                overlapsAny(match, accountMatches) ||
                overlapsAny(match, unitMatches) ||
                overlapsRanges(match.range, fractionRanges) ||
                input.getOrNull(match.range.last + 1)?.isLetter() == true ||
                !hasValidLeadingBoundary(match.range.first, input, rawNumberMatches)
        }.map { match ->
            AmountToken(
                range = match.range,
                valueText = match.groupValues[1],
                suffix = match.groupValues[2],
            )
        }.toList()

        val candidates = (fractionTokens + numberTokens).sortedBy { it.range.first }
        if (candidates.isEmpty()) return QuickEntryResult.Failure(QuickEntryFailure.MISSING_AMOUNT)
        if (candidates.any { input.getOrNull(it.range.first - 1) == '-' }) {
            return QuickEntryResult.Failure(QuickEntryFailure.INVALID_AMOUNT)
        }

        val selectedTokens = selectAmountTokens(candidates, input)
        val amount = when (selectedTokens.size) {
            1 -> parseAmount(selectedTokens.single())
                ?: return QuickEntryResult.Failure(
                    if (!selectedTokens.single().isFraction &&
                        selectedTokens.single().suffix.isEmpty() &&
                        (selectedTokens.single().valueText.contains(',') || selectedTokens.single().valueText.contains('.')) &&
                        !Regex("""\d{1,3}(?:\.\d{3})+""").matches(selectedTokens.single().valueText)
                    ) {
                        QuickEntryFailure.AMBIGUOUS_AMOUNT
                    } else {
                        QuickEntryFailure.INVALID_AMOUNT
                    },
                )
            2 -> parseCombinedAmount(selectedTokens[0], selectedTokens[1], input)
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
        val note = removeTokens(input, selectedTokens.map(AmountToken::range), literMatches, odometerMatches)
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

    private fun overlapsAny(match: MatchResult, spans: List<MatchResult>): Boolean =
        spans.any { match.range.first <= it.range.last && match.range.last >= it.range.first }

    private fun overlapsRanges(range: IntRange, ranges: List<IntRange>): Boolean =
        ranges.any { range.first <= it.last && range.last >= it.first }

    private fun hasValidLeadingBoundary(
        start: Int,
        input: String,
        rawNumberMatches: List<MatchResult>,
    ): Boolean {
        val previous = input.getOrNull(start - 1) ?: return true
        if (!previous.isLetterOrDigit()) return true
        if (start >= 2 &&
            input.substring(start - 2, start).equals("Rp", ignoreCase = true) &&
            input.getOrNull(start - 3)?.isLetterOrDigit() != true
        ) {
            return true
        }
        return rawNumberMatches.any { prior ->
            prior.range.last == start - 1 &&
                prior.groupValues[2].lowercase() in setOf("jt", "juta")
        }
    }

    private fun selectAmountTokens(candidates: List<AmountToken>, input: String): List<AmountToken> {
        if (candidates.size <= 1) return candidates
        val nonQuantity = candidates.filterNot { isSmallQuantityBeforeWord(it, input) }
        if (nonQuantity.isEmpty() || nonQuantity.size == candidates.size) return candidates
        val resolved = when (nonQuantity.size) {
            1 -> parseAmount(nonQuantity.single())
            2 -> parseCombinedAmount(nonQuantity[0], nonQuantity[1], input)
            else -> null
        }
        return if (resolved != null && resolved > 0L) nonQuantity else candidates
    }

    private fun isSmallQuantityBeforeWord(token: AmountToken, input: String): Boolean {
        if (token.suffix.isNotEmpty()) return false
        if (hasRpPrefixWithOptionalSpace(input, token.range.first)) return false

        val isSmall = if (token.isFraction) {
            val num = token.numeratorText.toLongOrNull() ?: return false
            val den = token.denominatorText.toLongOrNull() ?: return false
            num > 0L && den > 0L && num / den < 100L
        } else {
            val text = token.valueText
            if (text.all(Char::isDigit)) {
                val whole = text.toLongOrNull() ?: return false
                whole in 1L..99L
            } else {
                if (Regex("""\d{1,3}(?:\.\d{3})+""").matches(text)) return false
                val separator = text.firstOrNull { it == ',' || it == '.' } ?: return false
                if (text.count { it == separator } != 1) return false
                val whole = text.substringBefore(separator).toLongOrNull() ?: return false
                whole in 0L..99L
            }
        }
        if (!isSmall) return false

        val after = input.substring(token.range.last + 1)
        if (after.isEmpty() || !after[0].isWhitespace()) return false
        val trimmed = after.trimStart()
        if (trimmed.isEmpty() || !trimmed[0].isLetter()) return false
        val followingWord = trimmed.takeWhile(Char::isLetter).lowercase()
        return followingWord != "rp"
    }

    private fun hasRpPrefixWithOptionalSpace(input: String, start: Int): Boolean {
        val before = input.substring(0, start).trimEnd()
        val endWithoutDot = if (before.endsWith('.')) before.dropLast(1) else before
        if (endWithoutDot.length < 2) return false
        val tail = endWithoutDot.takeLast(2)
        if (!tail.equals("rp", ignoreCase = true)) return false
        val charBeforeRp = endWithoutDot.getOrNull(endWithoutDot.length - 3)
        return charBeforeRp == null || !charBeforeRp.isLetterOrDigit()
    }

    private fun parseAmount(token: AmountToken): Long? {
        val suffix = token.suffix.lowercase()
        if (token.isFraction) {
            val multiplier = when (suffix) {
                "rb", "ribu", "k" -> 1_000L
                "jt", "juta" -> 1_000_000L
                else -> return null
            }
            return parseFractionAmount(token.numeratorText, token.denominatorText, multiplier)
        }
        val number = token.valueText
        return when (suffix) {
            "rb", "ribu", "k" -> parseThousands(number)
            "jt", "juta" -> parseMillions(number)
            else -> parsePlainRupiah(number)
        }
    }

    private fun parseCombinedAmount(first: AmountToken, second: AmountToken, input: String): Long? {
        if (first.isFraction || second.isFraction) return null
        val firstSuffix = first.suffix.lowercase()
        val secondSuffix = second.suffix.lowercase()
        if (firstSuffix !in setOf("jt", "juta")) return null
        if (second.valueText.contains(',') || second.valueText.contains('.')) return null
        if (secondSuffix !in setOf("", "rb", "ribu", "k")) return null

        val between = input.substring(first.range.last + 1, second.range.first)
        if (between.isNotEmpty() && !between.all(Char::isWhitespace)) return null

        val millions = parseMillions(first.valueText) ?: return null
        val remainder = parseInteger(second.valueText)?.multiplyOrNull(1_000L) ?: return null
        return millions.addOrNull(remainder)
    }

    private fun parseFractionAmount(numeratorText: String, denominatorText: String, multiplier: Long): Long? {
        val num = parseInteger(numeratorText) ?: return null
        val den = parseInteger(denominatorText) ?: return null
        if (num <= 0L || den <= 0L) return null
        val divisor = gcd(num, den)
        val reducedNum = num / divisor
        val reducedDen = den / divisor
        if (multiplier % reducedDen != 0L) return null
        return reducedNum.multiplyOrNull(multiplier / reducedDen)
    }

    private fun parseThousands(number: String): Long? {
        val separator = number.firstOrNull { it == ',' || it == '.' }
        if (separator == null) return parseInteger(number)?.multiplyOrNull(1_000L)
        if (number.count { it == separator } != 1) return null

        val parts = number.split(separator)
        if (parts.size != 2 || parts[0].isEmpty() || parts[1].isEmpty() || parts[1].length > 2) return null
        val whole = parseInteger(parts[0])?.multiplyOrNull(1_000L) ?: return null
        val fraction = parseInteger(parts[1]) ?: return null
        val scale = powerOfTen(parts[1].length) ?: return null
        val fractionalRupiah = fraction.multiplyOrNull(1_000L / scale) ?: return null
        return whole.addOrNull(fractionalRupiah)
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
        amountRanges: List<IntRange>,
        liters: List<MatchResult>,
        odometers: List<MatchResult>,
    ): String {
        val chars = input.toCharArray()
        (amountRanges + (liters + odometers + tagPattern.findAll(input).toList() +
            accountPattern.findAll(input).toList() + fullPattern.findAll(input).toList()
        ).map(MatchResult::range)).forEach { range ->
            for (index in range) chars[index] = ' '
        }
        Regex("""\bRp\.?(?=\s|\d)""", RegexOption.IGNORE_CASE).findAll(chars.concatToString()).forEach { match ->
            for (index in match.range) chars[index] = ' '
        }
        return chars.concatToString().replace(Regex("""\s+"""), " ").trim().trim(',', '.', '-', ':')
    }

    private fun gcd(a: Long, b: Long): Long {
        var x = a
        var y = b
        while (y != 0L) {
            val t = x % y
            x = y
            y = t
        }
        return x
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
