package com.eryzee.ruviia.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.eryzee.ruviia.core.CategoryDefinition
import com.eryzee.ruviia.core.EventMerger
import com.eryzee.ruviia.core.FuelDetails
import com.eryzee.ruviia.core.HybridLogicalClock
import com.eryzee.ruviia.core.MergedState
import com.eryzee.ruviia.core.SettingValue
import com.eryzee.ruviia.core.SyncEvent
import com.eryzee.ruviia.core.SyncEventFactory
import com.eryzee.ruviia.core.SyncEventJsonCodec
import com.eryzee.ruviia.core.TransactionChange
import com.eryzee.ruviia.core.TransactionKind
import com.eryzee.ruviia.core.TransactionSource
import com.eryzee.ruviia.core.calculateAccountBalance
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

data class LedgerSnapshot(
    val events: List<SyncEvent>,
    val state: MergedState,
)

class OfflineLedgerRepository(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DATABASE_NAME,
    null,
    DATABASE_VERSION,
) {
    private val ulid = UlidGenerator()

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE events (
                id TEXT PRIMARY KEY NOT NULL,
                device_id TEXT NOT NULL,
                sequence INTEGER NOT NULL,
                clock TEXT NOT NULL,
                payload TEXT NOT NULL,
                UNIQUE(device_id, sequence)
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE metadata (
                key TEXT PRIMARY KEY NOT NULL,
                value TEXT NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX events_by_device_sequence ON events(device_id, sequence)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        error("Migrasi database ${oldVersion} ke $newVersion belum tersedia.")
    }

    @Synchronized
    fun snapshot(): LedgerSnapshot {
        val events = readEvents()
        return LedgerSnapshot(events, EventMerger.merge(events))
    }

    @Synchronized
    fun addQuickEntry(
        amount: Long,
        account: String,
        category: String,
        note: String,
        tags: List<String>,
        fuel: FuelDetails?,
    ): String {
        val context = nextContext()
        val transactionId = ulid.next()
        append(
            SyncEventFactory.transactionCreated(
                eventId = ulid.next(),
                deviceId = context.deviceId,
                sequence = context.sequence,
                clock = context.clock,
                transactionId = transactionId,
                amount = amount,
                kind = TransactionKind.EXPENSE,
                account = account,
                category = category,
                note = note,
                tags = tags,
                occurredAt = nowWithOffset(),
                source = TransactionSource.QUICK,
                fuel = fuel,
            ),
        )
        return transactionId
    }

    @Synchronized
    fun undoTransaction(transactionId: String) {
        val context = nextContext()
        append(
            SyncEventFactory.transactionDeleted(
                ulid.next(),
                context.deviceId,
                context.sequence,
                context.clock,
                transactionId,
            ),
        )
    }

    @Synchronized
    fun updateTransaction(transactionId: String, changes: List<TransactionChange>) {
        val context = nextContext()
        append(
            SyncEventFactory.transactionUpdated(
                ulid.next(),
                context.deviceId,
                context.sequence,
                context.clock,
                transactionId,
                changes,
            ),
        )
    }

    @Synchronized
    fun deleteTransaction(transactionId: String) {
        undoTransaction(transactionId)
    }

    @Synchronized
    fun createTransfer(from: String, to: String, amount: Long, note: String?) {
        val context = nextContext()
        append(
            SyncEventFactory.transferCreated(
                ulid.next(),
                context.deviceId,
                context.sequence,
                context.clock,
                ulid.next(),
                from,
                to,
                amount,
                nowWithOffset(),
                note,
            ),
        )
    }

    @Synchronized
    fun recountCash(account: String, countedAmount: Long) {
        val snapshot = snapshot()
        val recordedAmount = calculateAccountBalance(
            account,
            snapshot.state.transactions.values,
            snapshot.state.transfers.values,
        )
        require(recordedAmount >= 0L) { "Saldo tercatat tidak boleh negatif saat hitung ulang." }
        val context = nextContext()
        append(
            SyncEventFactory.cashRecounted(
                ulid.next(),
                context.deviceId,
                context.sequence,
                context.clock,
                account,
                countedAmount,
                recordedAmount,
                ulid.next(),
                nowWithOffset(),
            ),
        )
    }

    @Synchronized
    fun setAmountSetting(key: String, amount: Long) {
        val context = nextContext()
        append(
            SyncEventFactory.settingChanged(
                ulid.next(),
                context.deviceId,
                context.sequence,
                context.clock,
                key,
                SettingValue.Amount(amount),
            ),
        )
    }

    @Synchronized
    fun setTextSetting(key: String, value: String) {
        val context = nextContext()
        append(
            SyncEventFactory.settingChanged(
                ulid.next(),
                context.deviceId,
                context.sequence,
                context.clock,
                key,
                SettingValue.Text(value),
            ),
        )
    }

    @Synchronized
    fun setFuelPrice(effectiveFrom: String, amount: Long) {
        java.time.LocalDate.parse(effectiveFrom)
        setAmountSetting("fuel.pricePerLiter:$effectiveFrom", amount)
    }

    @Synchronized
    fun upsertCategory(category: CategoryDefinition) {
        val context = nextContext()
        append(
            SyncEventFactory.categoryUpserted(
                ulid.next(),
                context.deviceId,
                context.sequence,
                context.clock,
                category,
            ),
        )
    }

    private fun append(event: SyncEvent) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.execSQL(
                "INSERT INTO events(id, device_id, sequence, clock, payload) VALUES(?, ?, ?, ?, ?)",
                arrayOf<Any?>(
                    event.id,
                    event.deviceId,
                    event.sequence,
                    event.clock.toString(),
                    SyncEventJsonCodec.encode(event),
                ),
            )
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun readEvents(): List<SyncEvent> {
        val result = mutableListOf<SyncEvent>()
        readableDatabase.rawQuery("SELECT payload FROM events ORDER BY device_id, sequence", null).use { cursor ->
            while (cursor.moveToNext()) {
                result += SyncEventJsonCodec.decode(cursor.getString(0))
            }
        }
        return result
    }

    private fun nextContext(): EventContext {
        val deviceId = getDeviceId()
        val previous = readableDatabase.rawQuery(
            "SELECT payload FROM events WHERE device_id = ? ORDER BY sequence DESC LIMIT 1",
            arrayOf(deviceId),
        ).use { cursor ->
            if (cursor.moveToFirst()) SyncEventJsonCodec.decode(cursor.getString(0)) else null
        }
        val sequence = (previous?.sequence ?: 0L) + 1L
        check(sequence > 0L) { "Urutan event lokal melampaui batas." }
        val physicalTimeUtc = Instant.now().atOffset(ZoneOffset.UTC).format(HLC_FORMAT)
        return EventContext(
            deviceId = deviceId,
            sequence = sequence,
            clock = HybridLogicalClock.next(physicalTimeUtc, deviceId, previous?.clock),
        )
    }

    private fun getDeviceId(): String {
        readableDatabase.rawQuery(
            "SELECT value FROM metadata WHERE key = ?",
            arrayOf(DEVICE_ID_KEY),
        ).use { cursor ->
            if (cursor.moveToFirst()) return cursor.getString(0)
        }
        val deviceId = ulid.next()
        writableDatabase.execSQL(
            "INSERT OR IGNORE INTO metadata(key, value) VALUES(?, ?)",
            arrayOf(DEVICE_ID_KEY, deviceId),
        )
        return readableDatabase.rawQuery(
            "SELECT value FROM metadata WHERE key = ?",
            arrayOf(DEVICE_ID_KEY),
        ).use { cursor ->
            check(cursor.moveToFirst()) { "Gagal menyimpan ID perangkat." }
            cursor.getString(0)
        }
    }

    private fun nowWithOffset(): String = OffsetDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)

    private data class EventContext(
        val deviceId: String,
        val sequence: Long,
        val clock: HybridLogicalClock,
    )

    private companion object {
        const val DATABASE_NAME = "ruviia.db"
        const val DATABASE_VERSION = 1
        const val DEVICE_ID_KEY = "deviceId"
        val HLC_FORMAT: DateTimeFormatter =
            DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC)
    }
}
