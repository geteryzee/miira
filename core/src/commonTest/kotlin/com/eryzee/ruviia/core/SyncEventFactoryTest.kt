package com.eryzee.ruviia.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SyncEventFactoryTest {
    @Test
    fun createsTypedTransactionEventsWithConsistentEnvelope() {
        val created = SyncEventFactory.transactionCreated(
            eventId = "event-1",
            deviceId = deviceId,
            sequence = 1L,
            clock = clock(0),
            transactionId = "transaction-1",
            amount = 15_000L,
            kind = TransactionKind.EXPENSE,
            account = "tunai",
            category = "makan",
            note = "bakso",
            tags = emptyList(),
            occurredAt = occurredAt,
            source = TransactionSource.QUICK,
        )
        val updated = SyncEventFactory.transactionUpdated(
            eventId = "event-2",
            deviceId = deviceId,
            sequence = 2L,
            clock = clock(1),
            transactionId = "transaction-1",
            changes = listOf(TransactionChange.Note("bakso urat")),
        )

        assertEquals("tx.created", created.type)
        assertEquals(deviceId, created.deviceId)
        assertEquals(1L, created.sequence)
        assertEquals("bakso", (created.data as TransactionCreated).transaction.note)
        assertEquals("tx.updated", updated.type)
        assertEquals("transaction-1", (updated.data as TransactionUpdated).transactionId)
    }

    @Test
    fun rejectsEnvelopeWhoseDeviceDoesNotMatchClock() {
        assertFailsWith<IllegalArgumentException> {
            SyncEventFactory.transactionDeleted(
                eventId = "event-1",
                deviceId = deviceId,
                sequence = 1L,
                clock = clock(0).copy(deviceId = "another-device"),
                transactionId = "transaction-1",
            )
        }
    }

    private fun clock(counter: Int) =
        HybridLogicalClock("2026-12-06T12:00:00.000Z", counter, deviceId)

    private companion object {
        const val deviceId = "01JEXAMPLE000000000000000000"
        const val occurredAt = "2026-12-06T12:00:00+07:00"
    }
}
