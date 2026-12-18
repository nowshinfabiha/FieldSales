package com.corecraft.fieldsales.data

import androidx.room.withTransaction
import com.corecraft.fieldsales.OutboxType
import com.corecraft.fieldsales.data.local.AppDatabase
import com.corecraft.fieldsales.data.local.entity.OutboxOp
import com.corecraft.fieldsales.data.local.entity.Visit

class VisitRepository(private val db: AppDatabase) {

    /**
     * Saves the visit AND queues its uploads in ONE transaction.
     * Either both happen or neither does, so a crash or a killed app can never leave
     * a visit that is saved locally but will never be sent.
     * Order matters: the VISIT row is queued before its PHOTO row (outbox is oldest-first).
     */
    suspend fun checkIn(visit: Visit) {
        db.withTransaction {
            db.visitDao().insert(visit)
            val now = System.currentTimeMillis()
            db.outboxDao().enqueue(OutboxOp(type = OutboxType.VISIT, entityId = visit.id, createdAt = now))
            if (visit.photoPath != null) {
                db.outboxDao().enqueue(OutboxOp(type = OutboxType.PHOTO, entityId = visit.id, createdAt = now))
            }
        }
    }
}
