package com.eryzee.ruviia.core

enum class TransactionSource {
    MANUAL,
    QUICK,
    SCREENSHOT,
    NOTIFICATION,
    RECOUNT,
}

data class FuelDetails(
    val litersMilli: Long? = null,
    val litersEstimated: Boolean = false,
    val odometerKm: Long? = null,
    val full: Boolean? = null,
) {
    init {
        require(litersMilli == null || litersMilli > 0L)
        require(odometerKm == null || odometerKm >= 0L)
    }
}

data class Transaction(
    val id: String,
    val amount: Long,
    val kind: TransactionKind,
    val account: String,
    val category: String,
    val note: String,
    val tags: List<String>,
    val occurredAt: String,
    val source: TransactionSource,
    val sourceRef: String? = null,
    val fuel: FuelDetails? = null,
) {
    init {
        require(amount > 0L)
        require(occurredAt.matches(occurredAtPattern))
    }
}

data class Transfer(
    val id: String,
    val from: String,
    val to: String,
    val amount: Long,
    val occurredAt: String,
    val note: String? = null,
) {
    init {
        require(amount > 0L)
        require(from != to)
        require(occurredAt.matches(occurredAtPattern))
    }
}

enum class AccountKind {
    CASH,
    BANK,
    EWALLET,
    OTHER,
}

data class AccountDefinition(
    val id: String,
    val name: String,
    val kind: AccountKind,
    val aliases: List<String>,
) {
    init {
        require(id.isNotBlank())
        require(name.isNotBlank())
        require(aliases.distinctBy(String::lowercase).size == aliases.size)
        require(aliases.all { Regex("""[A-Za-z0-9_-]+""").matches(it) })
    }
}

data class CategoryDefinition(
    val id: String,
    val name: String,
    val keywords: List<String>,
    val daily: Boolean,
)

data class RouteDefinition(
    val id: String,
    val name: String,
    val kilometers: Long,
) {
    init {
        require(kilometers > 0L)
    }
}

sealed interface SettingValue {
    data class Amount(val rupiah: Long) : SettingValue
    data class Text(val value: String) : SettingValue
    data class Flag(val value: Boolean) : SettingValue
    data class Structured(val json: String) : SettingValue
}

data class HybridLogicalClock(
    val timestampUtc: String,
    val counter: Int,
    val deviceId: String,
) : Comparable<HybridLogicalClock> {
    init {
        require(Regex("""\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}\.\d{3}Z""").matches(timestampUtc))
        require(counter >= 0)
    }

    override fun compareTo(other: HybridLogicalClock): Int =
        compareValuesBy(this, other, HybridLogicalClock::timestampUtc, HybridLogicalClock::counter, HybridLogicalClock::deviceId)

    override fun toString(): String = "$timestampUtc-${counter.toString().padStart(4, '0')}-$deviceId"

    companion object {
        fun parse(value: String): HybridLogicalClock {
            require(value.length > 26 && value[24] == '-') { "Format HLC tidak valid." }
            val deviceSeparator = value.indexOf('-', 25)
            require(deviceSeparator > 25) { "Format HLC tidak valid." }
            val timestamp = value.substring(0, 24)
            val counter = value.substring(25, deviceSeparator).toIntOrNull()
                ?: error("Counter HLC tidak valid.")
            val deviceId = value.substring(deviceSeparator + 1)
            return HybridLogicalClock(timestamp, counter, deviceId)
        }

        fun next(
            physicalTimeUtc: String,
            deviceId: String,
            previous: HybridLogicalClock? = null,
            observed: HybridLogicalClock? = null,
        ): HybridLogicalClock {
            val now = HybridLogicalClock(physicalTimeUtc, 0, deviceId)
            val latestTimestamp = listOfNotNull(now.timestampUtc, previous?.timestampUtc, observed?.timestampUtc).maxOrNull()
                ?: physicalTimeUtc
            val counter = when {
                previous?.timestampUtc == latestTimestamp && observed?.timestampUtc == latestTimestamp ->
                    nextCounter(maxOf(previous.counter, observed.counter))
                previous?.timestampUtc == latestTimestamp -> nextCounter(previous.counter)
                observed?.timestampUtc == latestTimestamp -> nextCounter(observed.counter)
                else -> 0
            }
            return HybridLogicalClock(latestTimestamp, counter, deviceId)
        }

        private fun nextCounter(counter: Int): Int {
            require(counter < Int.MAX_VALUE) { "Counter HLC melampaui batas Int." }
            return counter + 1
        }
    }
}

enum class TransactionField {
    AMOUNT,
    KIND,
    ACCOUNT,
    CATEGORY,
    NOTE,
    TAGS,
    OCCURRED_AT,
    SOURCE,
    SOURCE_REF,
    FUEL,
}

sealed interface TransactionChange {
    val field: TransactionField

    data class Amount(val value: Long) : TransactionChange {
        override val field = TransactionField.AMOUNT

        init {
            require(value > 0L)
        }
    }

    data class Kind(val value: TransactionKind) : TransactionChange {
        override val field = TransactionField.KIND
    }

    data class Account(val value: String) : TransactionChange {
        override val field = TransactionField.ACCOUNT
    }

    data class Category(val value: String) : TransactionChange {
        override val field = TransactionField.CATEGORY
    }

    data class Note(val value: String) : TransactionChange {
        override val field = TransactionField.NOTE
    }

    data class Tags(val value: List<String>) : TransactionChange {
        override val field = TransactionField.TAGS
    }

    data class OccurredAt(val value: String) : TransactionChange {
        override val field = TransactionField.OCCURRED_AT
    }

    data class Source(val value: TransactionSource) : TransactionChange {
        override val field = TransactionField.SOURCE
    }

    data class SourceRef(val value: String?) : TransactionChange {
        override val field = TransactionField.SOURCE_REF
    }

    data class Fuel(val value: FuelDetails?) : TransactionChange {
        override val field = TransactionField.FUEL
    }
}

data class CashRecount(
    val account: String,
    val countedAmount: Long,
    val recordedAmount: Long,
    val differenceTransactionId: String,
    val occurredAt: String? = null,
) {
    init {
        require(countedAmount >= 0L && recordedAmount >= 0L)
        require(occurredAt == null || occurredAt.matches(occurredAtPattern))
    }
}

sealed interface SyncEventData

data class TransactionCreated(val transaction: Transaction) : SyncEventData
data class TransactionUpdated(val transactionId: String, val changes: List<TransactionChange>) : SyncEventData {
    init {
        require(changes.map(TransactionChange::field).distinct().size == changes.size)
    }
}
data class TransactionDeleted(val transactionId: String) : SyncEventData
data class TransferCreated(val transfer: Transfer) : SyncEventData
data class CashRecounted(val recount: CashRecount) : SyncEventData
data class SettingChanged(val key: String, val value: SettingValue) : SyncEventData
data class CategoryUpserted(val category: CategoryDefinition) : SyncEventData
data class AccountUpserted(val account: AccountDefinition) : SyncEventData
data class AccountDeleted(val accountId: String) : SyncEventData
data class RouteUpserted(val route: RouteDefinition) : SyncEventData
data class UnknownEventData(val rawData: String) : SyncEventData

data class SyncEvent(
    val version: Int = 1,
    val id: String,
    val deviceId: String,
    val sequence: Long,
    val clock: HybridLogicalClock,
    val type: String,
    val data: SyncEventData,
) {
    init {
        require(version > 0)
        require(sequence > 0L)
        require(deviceId == clock.deviceId)
        require(id.isNotBlank() && deviceId.isNotBlank() && type.isNotBlank())
        val expectedType = when (data) {
            is TransactionCreated -> "tx.created"
            is TransactionUpdated -> "tx.updated"
            is TransactionDeleted -> "tx.deleted"
            is TransferCreated -> "transfer.created"
            is CashRecounted -> "cash.recounted"
            is SettingChanged -> "setting.changed"
            is CategoryUpserted -> "category.upserted"
            is AccountUpserted -> "account.upserted"
            is AccountDeleted -> "account.deleted"
            is RouteUpserted -> "route.upserted"
            is UnknownEventData -> type
        }
        require(type == expectedType)
    }
}

private val occurredAtPattern =
    Regex("""\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(?:\.\d+)?(?:Z|[+-]\d{2}:\d{2})""")
