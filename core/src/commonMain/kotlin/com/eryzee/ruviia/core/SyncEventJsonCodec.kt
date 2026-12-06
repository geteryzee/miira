package com.eryzee.ruviia.core

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonUnquotedLiteral
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.long
import kotlinx.serialization.json.put

object SyncEventJsonCodec {
    private val codecJson = Json { ignoreUnknownKeys = true }

    fun decodeJsonl(content: String): List<SyncEvent> =
        content.lineSequence().filter(String::isNotBlank).mapIndexed { index, line ->
            try {
                decode(line)
            } catch (error: IllegalArgumentException) {
                throw IllegalArgumentException("Event JSONL baris ${index + 1} tidak valid.", error)
            }
        }.toList()

    fun encodeJsonl(events: Iterable<SyncEvent>): String =
        events.sortedWith(compareBy(SyncEvent::deviceId, SyncEvent::sequence))
            .joinToString("\n", postfix = "\n", transform = ::encode)

    fun decode(line: String): SyncEvent {
        val root = codecJson.parseToJsonElement(line).jsonObject
        val versionValue = root.requiredLong("v")
        require(versionValue in 1L..Int.MAX_VALUE.toLong()) { "Versi event tidak valid." }
        val version = versionValue.toInt()
        val id = root.requiredString("id")
        val deviceId = root.requiredString("dev")
        val sequence = root.requiredLong("seq")
        val clock = HybridLogicalClock.parse(root.requiredString("hlc"))
        require(clock.deviceId == deviceId) { "Perangkat HLC harus sama dengan perangkat event." }
        val type = root.requiredString("type")
        val rawData = root["data"] ?: error("Field data wajib ada.")
        val data = if (version == 1) decodeData(type, rawData) else UnknownEventData(codecJson.encodeToString(rawData))
        return SyncEvent(version, id, deviceId, sequence, clock, type, data)
    }

    fun encode(event: SyncEvent): String =
        codecJson.encodeToString(
            buildJsonObject {
                put("v", event.version)
                put("id", event.id)
                put("dev", event.deviceId)
                put("seq", event.sequence)
                put("hlc", event.clock.toString())
                put("type", event.type)
                put("data", encodeData(event))
            },
        )

    private fun decodeData(type: String, rawData: JsonElement): SyncEventData {
        val data = rawData.jsonObject
        return when (type) {
            "tx.created" -> TransactionCreated(data.toTransaction())
            "tx.updated" -> TransactionUpdated(
                transactionId = data.requiredString("txId"),
                changes = data.changes(),
            )
            "tx.deleted" -> TransactionDeleted(data.requiredString("txId"))
            "transfer.created" -> TransferCreated(
                Transfer(
                    id = data.requiredString("transferId"),
                    from = data.requiredString("from"),
                    to = data.requiredString("to"),
                    amount = data.requiredLong("amount"),
                    occurredAt = data.requiredString("occurredAt"),
                    note = data.optionalString("note"),
                ),
            )
            "cash.recounted" -> CashRecounted(
                CashRecount(
                    account = data.requiredString("account"),
                    countedAmount = data.requiredLong("countedAmount"),
                    recordedAmount = data.requiredLong("recordedAmount"),
                    differenceTransactionId = data.requiredString("diffTxId"),
                    occurredAt = data.optionalString("occurredAt"),
                ),
            )
            "setting.changed" -> SettingChanged(
                data.requiredString("key"),
                data.requiredElement("value").toSettingValue(),
            )
            "category.upserted" -> CategoryUpserted(
                CategoryDefinition(
                    id = data.requiredString("categoryId"),
                    name = data.requiredString("name"),
                    keywords = data.requiredStringList("keywords"),
                    daily = data.requiredBoolean("daily"),
                ),
            )
            "account.upserted" -> AccountUpserted(
                AccountDefinition(
                    id = data.requiredString("accountId"),
                    name = data.requiredString("name"),
                    kind = data.requiredString("kind").toAccountKind(),
                    aliases = data.requiredStringList("aliases"),
                ),
            )
            "account.deleted" -> AccountDeleted(data.requiredString("accountId"))
            "route.upserted" -> RouteUpserted(
                RouteDefinition(
                    id = data.requiredString("routeId"),
                    name = data.requiredString("name"),
                    kilometers = data.requiredLong("km"),
                ),
            )
            else -> UnknownEventData(codecJson.encodeToString(rawData))
        }
    }

    private fun encodeData(event: SyncEvent): JsonElement =
        when (val data = event.data) {
            is TransactionCreated -> buildJsonObject {
                put("txId", data.transaction.id)
                putTransactionFields(data.transaction)
            }
            is TransactionUpdated -> buildJsonObject {
                put("txId", data.transactionId)
                data.changes.forEach { change -> putChange(change) }
            }
            is TransactionDeleted -> buildJsonObject { put("txId", data.transactionId) }
            is TransferCreated -> buildJsonObject {
                put("transferId", data.transfer.id)
                put("from", data.transfer.from)
                put("to", data.transfer.to)
                put("amount", data.transfer.amount)
                put("occurredAt", data.transfer.occurredAt)
                data.transfer.note?.let { put("note", it) }
            }
            is CashRecounted -> buildJsonObject {
                put("account", data.recount.account)
                put("countedAmount", data.recount.countedAmount)
                put("recordedAmount", data.recount.recordedAmount)
                put("diffTxId", data.recount.differenceTransactionId)
                data.recount.occurredAt?.let { put("occurredAt", it) }
            }
            is SettingChanged -> buildJsonObject {
                put("key", data.key)
                put("value", data.value.toJsonElement())
            }
            is CategoryUpserted -> buildJsonObject {
                put("categoryId", data.category.id)
                put("name", data.category.name)
                put("keywords", JsonArray(data.category.keywords.map(::JsonPrimitive)))
                put("daily", data.category.daily)
            }
            is AccountUpserted -> buildJsonObject {
                put("accountId", data.account.id)
                put("name", data.account.name)
                put("kind", data.account.kind.toWireValue())
                put("aliases", JsonArray(data.account.aliases.map(::JsonPrimitive)))
            }
            is AccountDeleted -> buildJsonObject { put("accountId", data.accountId) }
            is RouteUpserted -> buildJsonObject {
                put("routeId", data.route.id)
                put("name", data.route.name)
                put("km", data.route.kilometers)
            }
            is UnknownEventData -> codecJson.parseToJsonElement(data.rawData)
        }

    private fun JsonObject.toTransaction(): Transaction {
        val fuel = this["fuel"]?.takeUnless { it == JsonNull }?.jsonObject?.let { value ->
            FuelDetails(
                litersMilli = value.optionalLitersMilli("liters"),
                litersEstimated = value.optionalBoolean("litersEstimated") ?: false,
                odometerKm = value.optionalLong("odometer"),
                full = value.optionalBoolean("full"),
            )
        }
        return Transaction(
            id = requiredString("txId"),
            amount = requiredLong("amount"),
            kind = requiredString("kind").toTransactionKind(),
            account = requiredString("account"),
            category = requiredString("category"),
            note = requiredString("note"),
            tags = requiredStringList("tags"),
            occurredAt = requiredString("occurredAt"),
            source = requiredString("source").toTransactionSource(),
            sourceRef = optionalString("sourceRef"),
            fuel = fuel,
        )
    }

    private fun JsonObject.changes(): List<TransactionChange> =
        entries.asSequence()
            .filterNot { (key, _) -> key == "txId" }
            .mapNotNull { (key, value) ->
                when (key) {
                    "amount" -> TransactionChange.Amount(
                        value.jsonPrimitive.longOrNull ?: error("amount harus bilangan bulat."),
                    )
                    "kind" -> TransactionChange.Kind(value.jsonPrimitive.content.toTransactionKind())
                    "account" -> TransactionChange.Account(value.jsonPrimitive.content)
                    "category" -> TransactionChange.Category(value.jsonPrimitive.content)
                    "note" -> TransactionChange.Note(value.jsonPrimitive.content)
                    "tags" -> TransactionChange.Tags(value.jsonArray.map { it.jsonPrimitive.content })
                    "occurredAt" -> TransactionChange.OccurredAt(value.jsonPrimitive.content)
                    "source" -> TransactionChange.Source(value.jsonPrimitive.content.toTransactionSource())
                    "sourceRef" -> TransactionChange.SourceRef(value.jsonPrimitive.contentOrNull)
                    "fuel" -> TransactionChange.Fuel(
                        value.takeUnless { it == JsonNull }?.jsonObject?.let { fuel ->
                            FuelDetails(
                                litersMilli = fuel.optionalLitersMilli("liters"),
                                litersEstimated = fuel.optionalBoolean("litersEstimated") ?: false,
                                odometerKm = fuel.optionalLong("odometer"),
                                full = fuel.optionalBoolean("full"),
                            )
                        },
                    )
                    else -> null
                }
            }.toList()

    private fun JsonObjectBuilderScope.putTransactionFields(transaction: Transaction) {
        put("amount", transaction.amount)
        put("kind", transaction.kind.toWireValue())
        put("account", transaction.account)
        put("category", transaction.category)
        put("note", transaction.note)
        put("tags", JsonArray(transaction.tags.map(::JsonPrimitive)))
        put("occurredAt", transaction.occurredAt)
        put("source", transaction.source.toWireValue())
        transaction.sourceRef?.let { put("sourceRef", it) }
        transaction.fuel?.let { put("fuel", it.toJsonObject()) }
    }

    private fun JsonObjectBuilderScope.putChange(change: TransactionChange) {
        when (change) {
            is TransactionChange.Amount -> put("amount", change.value)
            is TransactionChange.Kind -> put("kind", change.value.toWireValue())
            is TransactionChange.Account -> put("account", change.value)
            is TransactionChange.Category -> put("category", change.value)
            is TransactionChange.Note -> put("note", change.value)
            is TransactionChange.Tags -> put("tags", JsonArray(change.value.map(::JsonPrimitive)))
            is TransactionChange.OccurredAt -> put("occurredAt", change.value)
            is TransactionChange.Source -> put("source", change.value.toWireValue())
            is TransactionChange.SourceRef -> put("sourceRef", change.value?.let(::JsonPrimitive) ?: JsonNull)
            is TransactionChange.Fuel -> put("fuel", change.value?.toJsonObject() ?: JsonNull)
        }
    }

    private fun FuelDetails.toJsonObject(): JsonObject = buildJsonObject {
        litersMilli?.let { put("liters", JsonUnquotedLiteral(it.toLitersJsonNumber())) }
        put("litersEstimated", litersEstimated)
        odometerKm?.let { put("odometer", it) }
        full?.let { put("full", it) }
    }

    private fun SettingValue.toJsonElement(): JsonElement =
        when (this) {
            is SettingValue.Amount -> JsonPrimitive(rupiah)
            is SettingValue.Text -> JsonPrimitive(value)
            is SettingValue.Flag -> JsonPrimitive(value)
            is SettingValue.Structured -> codecJson.parseToJsonElement(json)
        }

    private fun JsonElement.toSettingValue(): SettingValue =
        when {
            this is JsonObject || this is JsonArray || this == JsonNull -> SettingValue.Structured(codecJson.encodeToString(this))
            jsonPrimitive.booleanOrNull != null -> SettingValue.Flag(jsonPrimitive.boolean)
            jsonPrimitive.longOrNull != null -> SettingValue.Amount(jsonPrimitive.long)
            else -> SettingValue.Text(jsonPrimitive.content)
        }

    private fun TransactionKind.toWireValue(): String =
        when (this) {
            TransactionKind.EXPENSE -> "expense"
            TransactionKind.INCOME -> "income"
        }

    private fun String.toTransactionKind(): TransactionKind =
        when (lowercase()) {
            "expense" -> TransactionKind.EXPENSE
            "income" -> TransactionKind.INCOME
            else -> error("Jenis transaksi tidak dikenal.")
        }

    private fun TransactionSource.toWireValue(): String =
        when (this) {
            TransactionSource.MANUAL -> "manual"
            TransactionSource.QUICK -> "quick"
            TransactionSource.SCREENSHOT -> "screenshot"
            TransactionSource.NOTIFICATION -> "notification"
            TransactionSource.RECOUNT -> "recount"
        }

    private fun String.toTransactionSource(): TransactionSource =
        when (lowercase()) {
            "manual" -> TransactionSource.MANUAL
            "quick" -> TransactionSource.QUICK
            "screenshot" -> TransactionSource.SCREENSHOT
            "notification" -> TransactionSource.NOTIFICATION
            "recount" -> TransactionSource.RECOUNT
            else -> error("Sumber transaksi tidak dikenal.")
        }

    private fun AccountKind.toWireValue(): String =
        when (this) {
            AccountKind.CASH -> "cash"
            AccountKind.BANK -> "bank"
            AccountKind.EWALLET -> "ewallet"
            AccountKind.OTHER -> "other"
        }

    private fun String.toAccountKind(): AccountKind =
        when (lowercase()) {
            "cash" -> AccountKind.CASH
            "bank" -> AccountKind.BANK
            "ewallet" -> AccountKind.EWALLET
            "other" -> AccountKind.OTHER
            else -> error("Jenis akun tidak dikenal.")
        }

    private fun JsonObject.requiredElement(key: String): JsonElement =
        this[key] ?: error("Field $key wajib ada.")

    private fun JsonObject.requiredString(key: String): String =
        requiredElement(key).jsonPrimitive.content

    private fun JsonObject.optionalString(key: String): String? =
        this[key]?.takeUnless { it == JsonNull }?.jsonPrimitive?.contentOrNull

    private fun JsonObject.requiredLong(key: String): Long =
        requiredElement(key).jsonPrimitive.longOrNull ?: error("Field $key harus bilangan bulat.")

    private fun JsonObject.optionalLong(key: String): Long? {
        val value = this[key]?.takeUnless { it == JsonNull } ?: return null
        return value.jsonPrimitive.longOrNull ?: error("Field $key harus bilangan bulat.")
    }

    private fun JsonObject.optionalLitersMilli(key: String): Long? {
        val value = this[key]?.takeUnless { it == JsonNull } ?: return null
        return value.jsonPrimitive.content.toLitersMilli()
            ?: error("Field $key harus angka liter yang valid.")
    }

    private fun String.toLitersMilli(): Long? {
        val parts = split('.')
        if (parts.size > 2 || parts.any(String::isEmpty)) return null
        val whole = parts[0].toLongOrNull() ?: return null
        if (whole < 0L || whole > Long.MAX_VALUE / 1_000L) return null
        val fractionText = parts.getOrNull(1) ?: ""
        if (fractionText.length > 3 || !fractionText.all(Char::isDigit)) return null
        val fraction = if (fractionText.isEmpty()) 0L else {
            fractionText.toLongOrNull()?.times(powerOfTen(3 - fractionText.length)) ?: return null
        }
        return safeAdd(whole * 1_000L, fraction)
    }

    private fun Long.toLitersJsonNumber(): String {
        val whole = this / 1_000L
        val remainder = (this % 1_000L).toString().padStart(3, '0').trimEnd('0')
        return if (remainder.isEmpty()) whole.toString() else "$whole.$remainder"
    }

    private fun powerOfTen(exponent: Int): Long {
        var result = 1L
        repeat(exponent) { result *= 10L }
        return result
    }

    private fun JsonObject.requiredBoolean(key: String): Boolean =
        requiredElement(key).jsonPrimitive.booleanOrNull ?: error("Field $key harus boolean.")

    private fun JsonObject.optionalBoolean(key: String): Boolean? =
        this[key]?.takeUnless { it == JsonNull }?.jsonPrimitive?.booleanOrNull

    private fun JsonObject.requiredStringList(key: String): List<String> =
        requiredElement(key).jsonArray.map { it.jsonPrimitive.content }

    private fun JsonObjectBuilderScope.put(key: String, value: String) = put(key, JsonPrimitive(value))
    private fun JsonObjectBuilderScope.put(key: String, value: Long) = put(key, JsonPrimitive(value))
    private fun JsonObjectBuilderScope.put(key: String, value: Boolean) = put(key, JsonPrimitive(value))
}

private typealias JsonObjectBuilderScope = kotlinx.serialization.json.JsonObjectBuilder
