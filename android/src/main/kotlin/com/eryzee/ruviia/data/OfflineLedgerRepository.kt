package com.eryzee.ruviia.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.eryzee.ruviia.core.AccountDefinition
import com.eryzee.ruviia.core.AccountKind
import com.eryzee.ruviia.core.AllowanceSettings
import com.eryzee.ruviia.core.BalanceCheckResult
import com.eryzee.ruviia.core.CategoryDefinition
import com.eryzee.ruviia.core.EventMerger
import com.eryzee.ruviia.core.FuelDetails
import com.eryzee.ruviia.core.HybridLogicalClock
import com.eryzee.ruviia.core.MergedState
import com.eryzee.ruviia.core.SettingValue
import com.eryzee.ruviia.core.SyncEvent
import com.eryzee.ruviia.core.SyncEventFactory
import com.eryzee.ruviia.core.SyncEventJsonCodec
import com.eryzee.ruviia.core.allowanceStartDate
import com.eryzee.ruviia.core.TransactionChange
import com.eryzee.ruviia.core.TransactionKind
import com.eryzee.ruviia.core.TransactionSource
import com.eryzee.ruviia.core.calculateAccountBalance
import com.eryzee.ruviia.core.validateAccountDebit
import com.eryzee.ruviia.core.validateTransactionUpdate
import java.text.NumberFormat
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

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
        require(amount > 0L) { "Nominal pengeluaran harus lebih dari nol." }
        val state = snapshot().state
        ensureSufficientBalance(account, amount, state)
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
    fun addIncome(amount: Long, account: String, note: String?): String {
        require(amount > 0L) { "Nominal pemasukan harus lebih dari nol." }
        val targetAccount = resolveAccountId(account, "penerima pemasukan", snapshot().state)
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
                kind = TransactionKind.INCOME,
                account = targetAccount,
                category = INCOME_CATEGORY,
                note = note?.trim().orEmpty(),
                tags = emptyList(),
                occurredAt = nowWithOffset(),
                source = TransactionSource.MANUAL,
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
        val state = snapshot().state
        val existing = state.transactions[transactionId]
        if (existing != null) {
            val newAccount = changes.filterIsInstance<TransactionChange.Account>()
                .lastOrNull()
                ?.value
                ?: existing.account
            val newAmount = changes.filterIsInstance<TransactionChange.Amount>()
                .lastOrNull()
                ?.value
                ?: existing.amount
            val check = validateTransactionUpdate(
                existing = existing,
                newAccount = newAccount,
                newAmount = newAmount,
                transactions = state.transactions.values,
                transfers = state.transfers.values,
            )
            if (check is BalanceCheckResult.Insufficient) {
                val affectedAccount = if (existing.kind == TransactionKind.EXPENSE) newAccount else existing.account
                throw IllegalArgumentException(
                    "Saldo ${accountDisplayName(affectedAccount, state)} tidak mencukupi " +
                        "(tersisa ${formatRupiah(check.availableBalance)}).",
                )
            }
        }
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
        require(amount > 0L) { "Nominal transfer harus lebih dari nol." }
        val state = snapshot().state
        val sourceAccount = resolveAccountId(from, "sumber transfer", state)
        val destinationAccount = resolveAccountId(to, "tujuan transfer", state)
        require(sourceAccount != destinationAccount) {
            "Akun sumber dan tujuan transfer harus berbeda."
        }
        ensureSufficientBalance(sourceAccount, amount, state)
        val context = nextContext()
        append(
            SyncEventFactory.transferCreated(
                ulid.next(),
                context.deviceId,
                context.sequence,
                context.clock,
                ulid.next(),
                sourceAccount,
                destinationAccount,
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

    /**
     * Menyimpan jatah harian. Bila `allowance.startDate` belum ada, tanggal [today] ikut disimpan
     * sebagai titik mulai carry (ADR-022 butir 4). Kedua event ditulis dalam satu transaksi.
     */
    @Synchronized
    fun setDailyAllowance(amount: Long, today: String) {
        java.time.LocalDate.parse(today)
        val db = writableDatabase
        db.beginTransaction()
        try {
            setAmountSetting(AllowanceSettings.DAILY, amount)
            if (EventMerger.merge(readEvents()).allowanceStartDate() == null) {
                setTextSetting(AllowanceSettings.START_DATE, today)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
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

    @Synchronized
    fun upsertAccount(account: AccountDefinition) {
        require(account.id != CASH_ACCOUNT_ID || account.kind == AccountKind.CASH) {
            "Akun tunai harus tetap berjenis tunai."
        }
        val state = snapshot().state
        val aliasesByOwner = mutableMapOf<String, MutableSet<String>>()
        aliasesByOwner.getOrPut(CASH_ACCOUNT_ID) { mutableSetOf() }.add(CASH_ACCOUNT_ID)
        state.accounts.values.forEach { existing ->
            aliasesByOwner.getOrPut(existing.id) { mutableSetOf() }
                .addAll(existing.aliases.map(String::lowercase))
            existing.id.takeIf(accountAliasPattern::matches)?.let { id ->
                aliasesByOwner.getOrPut(existing.id) { mutableSetOf() }.add(id.lowercase())
            }
        }
        state.accountUsage.forEach { usedId ->
            if (usedId !in state.accounts && accountAliasPattern.matches(usedId)) {
                aliasesByOwner.getOrPut(usedId) { mutableSetOf() }.add(usedId.lowercase())
            }
        }
        val duplicateAlias = account.aliases.firstOrNull { alias ->
            aliasesByOwner.any { (ownerId, aliases) ->
                ownerId != account.id && alias.lowercase() in aliases
            }
        }
        require(duplicateAlias == null) { "Alias @$duplicateAlias sudah dipakai akun lain." }

        val context = nextContext()
        append(
            SyncEventFactory.accountUpserted(
                ulid.next(),
                context.deviceId,
                context.sequence,
                context.clock,
                account,
            ),
        )
    }

    @Synchronized
    fun deleteAccount(accountId: String) {
        require(accountId != CASH_ACCOUNT_ID) { "Akun tunai bawaan tidak dapat dihapus." }
        val snapshot = snapshot()
        require(accountId in snapshot.state.accounts) { "Akun tidak ditemukan." }
        require(accountId !in snapshot.state.accountUsage) { "Akun yang sudah pernah dipakai tidak dapat dihapus." }
        val balance = calculateAccountBalance(
            accountId,
            snapshot.state.transactions.values,
            snapshot.state.transfers.values,
        )
        require(balance == 0L) { "Akun dengan saldo bukan nol tidak dapat dihapus." }

        if ((snapshot.state.settings[DEFAULT_ACCOUNT_SETTING] as? SettingValue.Text)?.value == accountId) {
            setTextSetting(DEFAULT_ACCOUNT_SETTING, CASH_ACCOUNT_ID)
        }
        val context = nextContext()
        append(
            SyncEventFactory.accountDeleted(
                ulid.next(),
                context.deviceId,
                context.sequence,
                context.clock,
                accountId,
            ),
        )
    }

    @Synchronized
    fun setDefaultAccount(accountId: String) {
        val state = snapshot().state
        require(
            accountId == CASH_ACCOUNT_ID ||
                accountId in state.accounts ||
                accountId in state.accountUsage,
        ) { "Akun default tidak ditemukan." }
        setTextSetting(DEFAULT_ACCOUNT_SETTING, accountId)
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

    private fun ensureSufficientBalance(accountId: String, amount: Long, state: MergedState) {
        val check = validateAccountDebit(
            account = accountId,
            amount = amount,
            transactions = state.transactions.values,
            transfers = state.transfers.values,
        )
        if (check is BalanceCheckResult.Insufficient) {
            throw IllegalArgumentException(
                "Saldo ${accountDisplayName(accountId, state)} tidak mencukupi " +
                    "(tersisa ${formatRupiah(check.availableBalance)}).",
            )
        }
    }

    private fun accountDisplayName(accountId: String, state: MergedState): String {
        val defined = state.accounts[accountId]
        return when {
            accountId == CASH_ACCOUNT_ID && (defined == null || defined.name == CASH_ACCOUNT_ID) -> "Tunai"
            defined != null -> defined.name
            else -> accountId
        }
    }

    private fun formatRupiah(amount: Long): String =
        "Rp ${NumberFormat.getIntegerInstance(INDONESIAN_LOCALE).format(amount)}"

    private fun resolveAccountId(
        rawAccount: String,
        role: String,
        state: MergedState,
    ): String {
        val account = rawAccount.trim()
        require(account.isNotEmpty()) { "Akun $role harus diisi." }

        val matches = state.accounts.values.filter { definition ->
            definition.id.equals(account, ignoreCase = true) ||
                definition.name.equals(account, ignoreCase = true) ||
                definition.aliases.any { it.equals(account, ignoreCase = true) }
        }
        if (account.equals(CASH_ACCOUNT_ID, ignoreCase = true) && matches.isEmpty()) {
            return CASH_ACCOUNT_ID
        }
        require(matches.size == 1) {
            if (matches.isEmpty()) {
                "Akun $role belum terdaftar di Dompet."
            } else {
                "Akun $role ambigu. Gunakan ID atau alias yang unik."
            }
        }
        return matches.single().id
    }

    private data class EventContext(
        val deviceId: String,
        val sequence: Long,
        val clock: HybridLogicalClock,
    )

    private companion object {
        const val DATABASE_NAME = "ruviia.db"
        const val DATABASE_VERSION = 1
        const val DEVICE_ID_KEY = "deviceId"
        const val CASH_ACCOUNT_ID = "tunai"
        const val INCOME_CATEGORY = "pemasukan"
        const val DEFAULT_ACCOUNT_SETTING = "account.default"
        val accountAliasPattern = Regex("""[A-Za-z0-9_-]+""")
        val HLC_FORMAT: DateTimeFormatter =
            DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC)
        val INDONESIAN_LOCALE: Locale = Locale.forLanguageTag("id-ID")
    }
}
