package com.eryzee.ruviia.core

enum class TransactionKind {
    EXPENSE,
    INCOME,
}

sealed interface CarryPolicy {
    data object Enabled : CarryPolicy
    data object Disabled : CarryPolicy
    data class Capped(val maximumAbsoluteCarry: Long) : CarryPolicy {
        init {
            require(maximumAbsoluteCarry >= 0L)
        }
    }
}

data class DailyAllowance(
    val baseAllowance: Long,
    val carry: Long,
    val spent: Long,
    val remaining: Long,
)

fun calculateDailyAllowance(
    baseAllowance: Long,
    carry: Long,
    spent: Long,
    policy: CarryPolicy = CarryPolicy.Enabled,
): DailyAllowance {
    require(baseAllowance >= 0L && spent >= 0L)
    val effectiveCarry = when (policy) {
        CarryPolicy.Enabled -> carry
        CarryPolicy.Disabled -> 0L
        is CarryPolicy.Capped -> carry.coerceIn(-policy.maximumAbsoluteCarry, policy.maximumAbsoluteCarry)
    }
    val remaining = safeAdd(safeAdd(baseAllowance, -spent), effectiveCarry)
    return DailyAllowance(baseAllowance, effectiveCarry, spent, remaining)
}

data class CashRecountAdjustment(
    val amount: Long,
    val kind: TransactionKind?,
)

data class FuelPrice(
    val effectiveFrom: String,
    val rupiahPerLiter: Long,
) {
    init {
        require(rupiahPerLiter > 0L)
    }
}

fun calculateCashRecount(countedAmount: Long, recordedAmount: Long): CashRecountAdjustment {
    require(countedAmount >= 0L && recordedAmount >= 0L)
    val difference = countedAmount - recordedAmount
    return CashRecountAdjustment(
        amount = kotlin.math.abs(difference),
        kind = when {
            difference > 0L -> TransactionKind.INCOME
            difference < 0L -> TransactionKind.EXPENSE
            else -> null
        },
    )
}

fun calculateAccountBalance(
    account: String,
    transactions: Iterable<Transaction>,
    transfers: Iterable<Transfer>,
): Long {
    var balance = 0L
    transactions.forEach { transaction ->
        if (transaction.account == account) {
            val amount = if (transaction.kind == TransactionKind.INCOME) transaction.amount else -transaction.amount
            balance = safeAdd(balance, amount)
        }
    }
    transfers.forEach { transfer ->
        if (transfer.to == account) balance = safeAdd(balance, transfer.amount)
        if (transfer.from == account) balance = safeAdd(balance, -transfer.amount)
    }
    return balance
}

fun calculateTotalBalance(
    accountIds: Iterable<String>,
    transactions: Iterable<Transaction>,
    transfers: Iterable<Transfer>,
): Long {
    var total = 0L
    accountIds.distinct().forEach { accountId ->
        total = safeAdd(total, calculateAccountBalance(accountId, transactions, transfers))
    }
    return total
}

fun calculateDailySpend(
    date: String,
    transactions: Iterable<Transaction>,
    dailyCategoryIds: Set<String>,
): Long {
    var spent = 0L
    transactions.forEach { transaction ->
        if (transaction.kind == TransactionKind.EXPENSE &&
            transaction.category in dailyCategoryIds &&
            transaction.occurredAt.startsWith(date)
        ) {
            spent = safeAdd(spent, transaction.amount)
        }
    }
    return spent
}

fun fuelPriceAt(date: String, history: Iterable<FuelPrice>): Long? =
    history.filter { it.effectiveFrom <= date }.maxByOrNull(FuelPrice::effectiveFrom)?.rupiahPerLiter

fun estimateLitersMilli(amountRupiah: Long, pricePerLiter: Long?): Long? {
    require(amountRupiah >= 0L)
    if (pricePerLiter == null || pricePerLiter <= 0L) return null
    val whole = amountRupiah / pricePerLiter
    val remainder = amountRupiah % pricePerLiter
    if (remainder > Long.MAX_VALUE / 1_000L) return null
    val fractionNumerator = remainder * 1_000L
    val fraction = fractionNumerator / pricePerLiter
    if (whole > (Long.MAX_VALUE - fraction) / 1_000L) return null
    return whole * 1_000L + fraction
}

fun calculateFuelEfficiencyMilliKmPerLiter(
    previousFullOdometerKm: Long,
    currentFullOdometerKm: Long,
    litersBetweenFillsMilli: Long,
): Long? {
    if (previousFullOdometerKm < 0L || currentFullOdometerKm <= previousFullOdometerKm ||
        litersBetweenFillsMilli <= 0L
    ) return null
    val distanceKm = currentFullOdometerKm - previousFullOdometerKm
    if (distanceKm > Long.MAX_VALUE / 1_000_000L) return null
    return distanceKm * 1_000_000L / litersBetweenFillsMilli
}

internal fun safeAdd(left: Long, right: Long): Long {
    if (right > 0L) require(left <= Long.MAX_VALUE - right) { "Nilai jatah melampaui batas Long." }
    if (right < 0L) require(left >= Long.MIN_VALUE - right) { "Nilai jatah melampaui batas Long." }
    return left + right
}
