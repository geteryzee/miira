package com.eryzee.ruviia.core

data class EventOrder(
    val clock: HybridLogicalClock,
    val deviceId: String,
    val sequence: Long,
) : Comparable<EventOrder> {
    override fun compareTo(other: EventOrder): Int {
        val clockOrder = clock.compareTo(other.clock)
        if (clockOrder != 0) return clockOrder
        val deviceOrder = deviceId.compareTo(other.deviceId)
        if (deviceOrder != 0) return deviceOrder
        return sequence.compareTo(other.sequence)
    }
}

data class MergedState(
    val transactions: Map<String, Transaction> = emptyMap(),
    val transfers: Map<String, Transfer> = emptyMap(),
    val settings: Map<String, SettingValue> = emptyMap(),
    val categories: Map<String, CategoryDefinition> = emptyMap(),
    val accounts: Map<String, AccountDefinition> = emptyMap(),
    val routes: Map<String, RouteDefinition> = emptyMap(),
    val accountUsage: Set<String> = emptySet(),
    val unknownEvents: List<SyncEvent> = emptyList(),
    val eventIds: Set<String> = emptySet(),
    val transactionFieldOrders: Map<String, Map<TransactionField, EventOrder>> = emptyMap(),
    val deletedTransactions: Map<String, EventOrder> = emptyMap(),
    val settingOrders: Map<String, EventOrder> = emptyMap(),
    val categoryOrders: Map<String, EventOrder> = emptyMap(),
    val accountOrders: Map<String, EventOrder> = emptyMap(),
    val routeOrders: Map<String, EventOrder> = emptyMap(),
)

data class MergeSnapshot(
    val state: MergedState,
    val basedOn: Map<String, Long>,
)

object EventMerger {
    fun merge(events: Iterable<SyncEvent>, snapshot: MergeSnapshot? = null): MergedState {
        val base = snapshot?.state ?: MergedState()
        val seen = base.eventIds.toMutableSet()
        val candidates = events
            .filter { event -> event.sequence > (snapshot?.basedOn?.get(event.deviceId) ?: 0L) }
            .sortedWith(eventComparator)
            .distinctBy(SyncEvent::id)
            .filter { seen.add(it.id) }

        val transactions = base.transactions.toMutableMap()
        val transfers = base.transfers.toMutableMap()
        val settings = base.settings.toMutableMap()
        val categories = base.categories.toMutableMap()
        val accounts = base.accounts.toMutableMap()
        val routes = base.routes.toMutableMap()
        val accountUsage = base.accountUsage.toMutableSet()
        val unknownEvents = base.unknownEvents.toMutableList()
        val fieldOrders = base.transactionFieldOrders.mapValues { it.value.toMutableMap() }.toMutableMap()
        val deleted = base.deletedTransactions.toMutableMap()
        val settingOrders = base.settingOrders.toMutableMap()
        val categoryOrders = base.categoryOrders.toMutableMap()
        val accountOrders = base.accountOrders.toMutableMap()
        val routeOrders = base.routeOrders.toMutableMap()

        candidates.forEach { event ->
            val order = EventOrder(event.clock, event.deviceId, event.sequence)
            when (val data = event.data) {
                is TransactionCreated -> {
                    accountUsage += data.transaction.account
                    val transactionId = data.transaction.id
                    if (transactionId !in deleted && transactionId !in transactions) {
                        transactions[transactionId] = data.transaction
                        fieldOrders[transactionId] = TransactionField.entries.associateWith { order }.toMutableMap()
                    }
                }
                is TransactionUpdated -> {
                    data.changes.filterIsInstance<TransactionChange.Account>()
                        .forEach { change -> accountUsage += change.value }
                    val transaction = transactions[data.transactionId] ?: return@forEach
                    if (data.transactionId in deleted) return@forEach
                    val orders = fieldOrders.getOrPut(data.transactionId) { mutableMapOf() }
                    var updated = transaction
                    data.changes.forEach { change ->
                        if (order > (orders[change.field] ?: minimumEventOrder)) {
                            applyChange(updated, change)?.let { changed ->
                                updated = changed
                                orders[change.field] = order
                            }
                        }
                    }
                    transactions[data.transactionId] = updated
                }
                is TransactionDeleted -> {
                    val previousDelete = deleted[data.transactionId]
                    if (previousDelete == null || order > previousDelete) {
                        deleted[data.transactionId] = order
                        transactions.remove(data.transactionId)
                    }
                }
                is TransferCreated -> {
                    accountUsage += data.transfer.from
                    accountUsage += data.transfer.to
                    if (data.transfer.id !in transfers) transfers[data.transfer.id] = data.transfer
                }
                is CashRecounted -> {
                    accountUsage += data.recount.account
                    if (data.recount.differenceTransactionId !in deleted) {
                        applyCashRecount(
                            data.recount,
                            event.clock.timestampUtc,
                            order,
                            transactions,
                            fieldOrders,
                        )
                    }
                }
                is SettingChanged -> {
                    if (order > (settingOrders[data.key] ?: minimumEventOrder)) {
                        settings[data.key] = data.value
                        settingOrders[data.key] = order
                    }
                }
                is CategoryUpserted -> {
                    val id = data.category.id
                    if (order > (categoryOrders[id] ?: minimumEventOrder)) {
                        categories[id] = data.category
                        categoryOrders[id] = order
                    }
                }
                is AccountUpserted -> {
                    val id = data.account.id
                    if (order > (accountOrders[id] ?: minimumEventOrder)) {
                        accounts[id] = data.account
                        accountOrders[id] = order
                    }
                }
                is AccountDeleted -> {
                    if (order > (accountOrders[data.accountId] ?: minimumEventOrder)) {
                        accounts.remove(data.accountId)
                        accountOrders[data.accountId] = order
                    }
                }
                is RouteUpserted -> {
                    val id = data.route.id
                    if (order > (routeOrders[id] ?: minimumEventOrder)) {
                        routes[id] = data.route
                        routeOrders[id] = order
                    }
                }
                is UnknownEventData -> unknownEvents += event
            }
        }

        return MergedState(
            transactions = transactions.toMap(),
            transfers = transfers.toMap(),
            settings = settings.toMap(),
            categories = categories.toMap(),
            accounts = accounts.toMap(),
            routes = routes.toMap(),
            accountUsage = accountUsage.toSet(),
            unknownEvents = unknownEvents.distinctBy(SyncEvent::id).sortedWith(eventComparator),
            eventIds = seen.toSet(),
            transactionFieldOrders = fieldOrders.mapValues { it.value.toMap() },
            deletedTransactions = deleted.toMap(),
            settingOrders = settingOrders.toMap(),
            categoryOrders = categoryOrders.toMap(),
            accountOrders = accountOrders.toMap(),
            routeOrders = routeOrders.toMap(),
        )
    }

    fun snapshot(events: Iterable<SyncEvent>): MergeSnapshot {
        val list = events.toList()
        val state = merge(list)
        val basedOn = list.groupBy(SyncEvent::deviceId)
            .mapValues { (_, deviceEvents) -> deviceEvents.maxOfOrNull(SyncEvent::sequence) ?: 0L }
        return MergeSnapshot(state, basedOn)
    }

    private fun applyChange(transaction: Transaction, change: TransactionChange): Transaction? =
        when (change) {
            is TransactionChange.Amount -> if (change.value > 0L) transaction.copy(amount = change.value) else null
            is TransactionChange.Kind -> transaction.copy(kind = change.value)
            is TransactionChange.Account -> transaction.copy(account = change.value)
            is TransactionChange.Category -> transaction.copy(category = change.value)
            is TransactionChange.Note -> transaction.copy(note = change.value)
            is TransactionChange.Tags -> transaction.copy(tags = change.value)
            is TransactionChange.OccurredAt -> transaction.copy(occurredAt = change.value)
            is TransactionChange.Source -> transaction.copy(source = change.value)
            is TransactionChange.SourceRef -> transaction.copy(sourceRef = change.value)
            is TransactionChange.Fuel -> transaction.copy(fuel = change.value)
        }

    private fun applyCashRecount(
        recount: CashRecount,
        fallbackOccurredAt: String,
        order: EventOrder,
        transactions: MutableMap<String, Transaction>,
        fieldOrders: MutableMap<String, MutableMap<TransactionField, EventOrder>>,
    ) {
        val adjustment = calculateCashRecount(recount.countedAmount, recount.recordedAmount)
        val kind = adjustment.kind ?: return
        if (recount.differenceTransactionId !in transactions) {
            transactions[recount.differenceTransactionId] = Transaction(
                id = recount.differenceTransactionId,
                amount = adjustment.amount,
                kind = kind,
                account = recount.account,
                category = SystemCategories.UNRECORDED_CASH,
                note = "Hitung ulang tunai",
                tags = emptyList(),
                occurredAt = recount.occurredAt ?: fallbackOccurredAt,
                source = TransactionSource.RECOUNT,
            )
            fieldOrders[recount.differenceTransactionId] =
                TransactionField.entries.associateWith { order }.toMutableMap()
        }
    }

    private val eventComparator = Comparator<SyncEvent> { left, right ->
        val order = EventOrder(left.clock, left.deviceId, left.sequence)
            .compareTo(EventOrder(right.clock, right.deviceId, right.sequence))
        if (order != 0) order else {
            val idOrder = left.id.compareTo(right.id)
            if (idOrder != 0) idOrder else left.toString().compareTo(right.toString())
        }
    }

    private val minimumEventOrder = EventOrder(
        HybridLogicalClock("0000-01-01T00:00:00.000Z", 0, ""),
        "",
        0L,
    )
}
