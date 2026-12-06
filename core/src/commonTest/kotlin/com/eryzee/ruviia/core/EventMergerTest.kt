package com.eryzee.ruviia.core

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

class EventMergerTest {
    @Test
    fun shuffledEventOrderProducesIdenticalStateAndDuplicateIdsAreIgnored() {
        val events = listOf(
            event("create", "device-a", 1, 1, TransactionCreated(transaction())),
            event("edit-note", "device-b", 1, 2, TransactionUpdated("tx-1", listOf(TransactionChange.Note("kopi")))),
            event("setting", "device-a", 2, 3, SettingChanged("allowance.daily", SettingValue.Amount(30_000L))),
            event("transfer", "device-a", 3, 4, TransferCreated(Transfer("transfer-1", "bank", "tunai", 50_000L, occurredAt))),
            event("future", "device-b", 2, 5, UnknownEventData("""{"extra":true}"""), type = "future.event"),
        )
        val expected = EventMerger.merge(events)

        listOf(1, 5, 19, 42).forEach { seed ->
            assertEquals(expected, EventMerger.merge(events.shuffled(Random(seed))))
        }
        assertEquals(expected, EventMerger.merge(events + events.first()))
        assertEquals(listOf("future"), expected.unknownEvents.map(SyncEvent::id))
    }

    @Test
    fun transactionFieldsUseLastWriterWinsAndDeletedTransactionsStayDeleted() {
        val events = listOf(
            event("create", "device-a", 1, 1, TransactionCreated(transaction())),
            event("older-account", "device-c", 1, 2, TransactionUpdated("tx-1", listOf(TransactionChange.Account("bca")))),
            event("newer-account", "device-b", 1, 3, TransactionUpdated("tx-1", listOf(TransactionChange.Account("gopay")))),
        )
        val merged = EventMerger.merge(events)
        assertEquals("gopay", merged.transactions.getValue("tx-1").account)
        assertEquals("bakso", merged.transactions.getValue("tx-1").note)

        val deleted = EventMerger.merge(
            events + event("delete", "device-c", 2, 4, TransactionDeleted("tx-1")) +
                event("late-edit", "device-b", 2, 5, TransactionUpdated("tx-1", listOf(TransactionChange.Note("baru")))),
        )
        assertEquals(emptyMap(), deleted.transactions)
    }

    @Test
    fun snapshotPlusLaterEventsMatchesFullMerge() {
        val firstBatch = listOf(
            event("create", "device-a", 1, 1, TransactionCreated(transaction())),
            event("setting", "device-a", 2, 2, SettingChanged("allowance.daily", SettingValue.Amount(30_000L))),
            event(
                "account-create",
                "device-a",
                3,
                3,
                AccountUpserted(AccountDefinition("gopay", "GoPay", AccountKind.EWALLET, listOf("gopay"))),
            ),
        )
        val laterEvents = listOf(
            event("edit", "device-a", 4, 4, TransactionUpdated("tx-1", listOf(TransactionChange.Amount(20_000L)))),
            event("delete", "device-b", 1, 5, TransactionDeleted("another-tx")),
            event("account-delete", "device-a", 5, 6, AccountDeleted("gopay")),
        )

        val snapshot = EventMerger.snapshot(firstBatch)
        assertEquals(
            EventMerger.merge(firstBatch + laterEvents),
            EventMerger.merge(laterEvents, snapshot),
        )
    }

    @Test
    fun accountUpsertAndDeleteUseLastWriterWinsDeterministically() {
        val account = AccountDefinition("gopay", "GoPay", AccountKind.EWALLET, listOf("gopay"))
        val events = listOf(
            event("account-create", "device-a", 1, 1, AccountUpserted(account)),
            event("account-delete", "device-b", 1, 2, AccountDeleted(account.id)),
            event(
                "account-restore",
                "device-c",
                1,
                3,
                AccountUpserted(account.copy(name = "GoPay Utama")),
            ),
        )
        val expected = EventMerger.merge(events)

        listOf(1, 5, 19, 42).forEach { seed ->
            assertEquals(expected, EventMerger.merge(events.shuffled(Random(seed))))
        }
        assertEquals(expected, EventMerger.merge(events + events.first()))
        assertEquals("GoPay Utama", expected.accounts.getValue(account.id).name)
    }

    @Test
    fun cashRecountAddsAReconciliationTransaction() {
        val state = EventMerger.merge(
            listOf(
                event(
                    "recount",
                    "device-a",
                    1,
                    1,
                    CashRecounted(CashRecount("tunai", 25_000L, 20_000L, "recount-tx", occurredAt)),
                ),
            ),
        )
        assertEquals(TransactionKind.INCOME, state.transactions.getValue("recount-tx").kind)
        assertEquals(5_000L, state.transactions.getValue("recount-tx").amount)
        assertEquals("tunai-tak-tercatat", state.transactions.getValue("recount-tx").category)
    }

    @Test
    fun snapshotPreservesCashRecountOrderingForLaterEvents() {
        val recount = event(
            "recount",
            "device-a",
            1,
            3,
            CashRecounted(CashRecount("tunai", 25_000L, 20_000L, "recount-tx", occurredAt)),
        )
        val olderUpdate = event(
            "old-update",
            "device-b",
            1,
            2,
            TransactionUpdated("recount-tx", listOf(TransactionChange.Amount(1_000L))),
        )
        val snapshot = EventMerger.snapshot(listOf(recount))

        assertEquals(
            EventMerger.merge(listOf(recount, olderUpdate)),
            EventMerger.merge(listOf(olderUpdate), snapshot),
        )
    }

    @Test
    fun hybridLogicalClockAdvancesPastPhysicalAndObservedTime() {
        val previous = HybridLogicalClock("2026-12-06T12:00:00.000Z", 2, "device-a")
        val observed = HybridLogicalClock("2026-12-06T12:00:00.000Z", 4, "device-b")

        assertEquals(
            HybridLogicalClock("2026-12-06T12:00:00.000Z", 5, "device-c"),
            HybridLogicalClock.next("2026-12-06T11:59:00.000Z", "device-c", previous, observed),
        )
    }

    private fun transaction() = Transaction(
        id = "tx-1",
        amount = 15_000L,
        kind = TransactionKind.EXPENSE,
        account = "tunai",
        category = "makan",
        note = "bakso",
        tags = emptyList(),
        occurredAt = occurredAt,
        source = TransactionSource.QUICK,
    )

    private fun event(
        id: String,
        device: String,
        sequence: Long,
        counter: Int,
        data: SyncEventData,
        type: String = when (data) {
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
            is UnknownEventData -> "unknown"
        },
    ) = SyncEvent(
        id = id,
        deviceId = device,
        sequence = sequence,
        clock = HybridLogicalClock("2026-12-06T12:00:00.000Z", counter, device),
        type = type,
        data = data,
    )

    private companion object {
        const val occurredAt = "2026-12-06T12:00:00+07:00"
    }
}
