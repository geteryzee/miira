package com.eryzee.ruviia.core

object SyncEventFactory {
    fun transactionCreated(
        eventId: String,
        deviceId: String,
        sequence: Long,
        clock: HybridLogicalClock,
        transactionId: String,
        amount: Long,
        kind: TransactionKind,
        account: String,
        category: String,
        note: String,
        tags: List<String>,
        occurredAt: String,
        source: TransactionSource,
        sourceRef: String? = null,
        fuel: FuelDetails? = null,
    ): SyncEvent = event(
        eventId,
        deviceId,
        sequence,
        clock,
        TransactionCreated(
            Transaction(
                id = transactionId,
                amount = amount,
                kind = kind,
                account = account,
                category = category,
                note = note,
                tags = tags,
                occurredAt = occurredAt,
                source = source,
                sourceRef = sourceRef,
                fuel = fuel,
            ),
        ),
    )

    /**
     * Pemasukan berkategori sistem: saldo awal (onboarding) atau penyesuaian saldo kurang
     * (ADR-022). Catatan diisi otomatis dari kategori.
     */
    fun balanceIncomeCreated(
        eventId: String,
        deviceId: String,
        sequence: Long,
        clock: HybridLogicalClock,
        transactionId: String,
        account: String,
        amount: Long,
        category: String,
        occurredAt: String,
    ): SyncEvent {
        require(SystemCategories.isSystem(category)) { "Bukan kategori sistem: $category" }
        require(amount > 0L) { "Nominal harus lebih dari nol." }
        return transactionCreated(
            eventId = eventId,
            deviceId = deviceId,
            sequence = sequence,
            clock = clock,
            transactionId = transactionId,
            amount = amount,
            kind = TransactionKind.INCOME,
            account = account,
            category = category,
            note = SystemCategories.noteFor(category),
            tags = emptyList(),
            occurredAt = occurredAt,
            source = TransactionSource.MANUAL,
        )
    }

    fun transactionUpdated(
        eventId: String,
        deviceId: String,
        sequence: Long,
        clock: HybridLogicalClock,
        transactionId: String,
        changes: List<TransactionChange>,
    ): SyncEvent = event(
        eventId,
        deviceId,
        sequence,
        clock,
        TransactionUpdated(transactionId, changes),
    )

    fun transactionDeleted(
        eventId: String,
        deviceId: String,
        sequence: Long,
        clock: HybridLogicalClock,
        transactionId: String,
    ): SyncEvent = event(
        eventId,
        deviceId,
        sequence,
        clock,
        TransactionDeleted(transactionId),
    )

    fun transferCreated(
        eventId: String,
        deviceId: String,
        sequence: Long,
        clock: HybridLogicalClock,
        transferId: String,
        from: String,
        to: String,
        amount: Long,
        occurredAt: String,
        note: String? = null,
    ): SyncEvent = event(
        eventId,
        deviceId,
        sequence,
        clock,
        TransferCreated(Transfer(transferId, from, to, amount, occurredAt, note)),
    )

    fun cashRecounted(
        eventId: String,
        deviceId: String,
        sequence: Long,
        clock: HybridLogicalClock,
        account: String,
        countedAmount: Long,
        recordedAmount: Long,
        differenceTransactionId: String,
        occurredAt: String,
    ): SyncEvent = event(
        eventId,
        deviceId,
        sequence,
        clock,
        CashRecounted(
            CashRecount(
                account = account,
                countedAmount = countedAmount,
                recordedAmount = recordedAmount,
                differenceTransactionId = differenceTransactionId,
                occurredAt = occurredAt,
            ),
        ),
    )

    fun settingChanged(
        eventId: String,
        deviceId: String,
        sequence: Long,
        clock: HybridLogicalClock,
        key: String,
        value: SettingValue,
    ): SyncEvent = event(eventId, deviceId, sequence, clock, SettingChanged(key, value))

    fun categoryUpserted(
        eventId: String,
        deviceId: String,
        sequence: Long,
        clock: HybridLogicalClock,
        category: CategoryDefinition,
    ): SyncEvent = event(eventId, deviceId, sequence, clock, CategoryUpserted(category))

    fun accountUpserted(
        eventId: String,
        deviceId: String,
        sequence: Long,
        clock: HybridLogicalClock,
        account: AccountDefinition,
    ): SyncEvent = event(eventId, deviceId, sequence, clock, AccountUpserted(account))

    fun accountDeleted(
        eventId: String,
        deviceId: String,
        sequence: Long,
        clock: HybridLogicalClock,
        accountId: String,
    ): SyncEvent = event(eventId, deviceId, sequence, clock, AccountDeleted(accountId))

    private fun event(
        eventId: String,
        deviceId: String,
        sequence: Long,
        clock: HybridLogicalClock,
        data: SyncEventData,
    ): SyncEvent = SyncEvent(
        id = eventId,
        deviceId = deviceId,
        sequence = sequence,
        clock = clock,
        type = when (data) {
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
            is UnknownEventData -> error("Event tidak dikenal tidak dapat dibuat lewat factory.")
        },
        data = data,
    )
}
