package com.eryzee.ruviia.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SyncEventJsonCodecTest {
    @Test
    fun readsJsonlWithUnknownFieldsAndKeepsUnknownEventTypes() {
        val fixture = """
            {"v":1,"id":"event-1","dev":"device-a","seq":1,"hlc":"2026-12-06T12:00:00.000Z-0001-device-a","type":"tx.created","data":{"txId":"tx-1","amount":15000,"kind":"expense","account":"tunai","category":"makan","note":"bakso","tags":[],"occurredAt":"2026-12-06T12:00:00+07:00","source":"quick","newField":"ignored"},"newRootField":true}
            {"v":1,"id":"event-2","dev":"device-a","seq":2,"hlc":"2026-12-06T12:00:01.000Z-0002-device-a","type":"future.event","data":{"futureValue":"retained"}}
        """.trimIndent()

        val events = SyncEventJsonCodec.decodeJsonl(fixture)
        val state = EventMerger.merge(events)
        val knownOnly = EventMerger.merge(events.take(1))

        assertEquals(2, events.size)
        assertEquals(knownOnly.transactions, state.transactions)
        assertEquals(listOf("event-2"), state.unknownEvents.map(SyncEvent::id))

        val reread = SyncEventJsonCodec.decodeJsonl(SyncEventJsonCodec.encodeJsonl(events))
        assertEquals(events, reread)
    }

    @Test
    fun serializesTransactionChangesForRoundTrip() {
        val event = SyncEvent(
            id = "event-3",
            deviceId = "device-a",
            sequence = 3,
            clock = HybridLogicalClock("2026-12-06T12:00:02.000Z", 3, "device-a"),
            type = "tx.updated",
            data = TransactionUpdated(
                transactionId = "tx-1",
                changes = listOf(
                    TransactionChange.Amount(20_000L),
                    TransactionChange.SourceRef(null),
                    TransactionChange.Fuel(FuelDetails(litersMilli = 1_500L, litersEstimated = true)),
                ),
            ),
        )

        val encoded = SyncEventJsonCodec.encode(event)
        assertTrue(encoded.contains("\"liters\":1.5"))
        assertEquals(event, SyncEventJsonCodec.decode(encoded))
    }

    @Test
    fun serializesAccountUpsertAndDeleteEventsForRoundTrip() {
        val account = AccountDefinition("gopay-wallet", "GoPay", AccountKind.EWALLET, listOf("gopay", "go-pay"))
        val events = listOf(
            SyncEvent(
                id = "account-upsert",
                deviceId = "device-a",
                sequence = 1,
                clock = HybridLogicalClock("2026-12-06T12:00:00.000Z", 1, "device-a"),
                type = "account.upserted",
                data = AccountUpserted(account),
            ),
            SyncEvent(
                id = "account-delete",
                deviceId = "device-a",
                sequence = 2,
                clock = HybridLogicalClock("2026-12-06T12:00:01.000Z", 2, "device-a"),
                type = "account.deleted",
                data = AccountDeleted(account.id),
            ),
        )

        assertEquals(events, SyncEventJsonCodec.decodeJsonl(SyncEventJsonCodec.encodeJsonl(events)))
    }
}
