package com.corecraft.fieldsales.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.corecraft.fieldsales.data.local.entity.OutboxOp
import kotlinx.coroutines.flow.Flow

@Dao
interface OutboxDao {
    /** IGNORE: queuing the same (type, entityId) twice is harmless; one row is enough. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun enqueue(op: OutboxOp)

    /** Oldest first, so VISIT is always processed before its PHOTO and ORDER. */
    @Query("SELECT * FROM outbox ORDER BY id ASC LIMIT :limit")
    suspend fun next(limit: Int = 20): List<OutboxOp>

    @Query("DELETE FROM outbox WHERE id = :id")
    suspend fun remove(id: Long)

    @Query("UPDATE outbox SET attempts = attempts + 1, lastError = :error WHERE id = :id")
    suspend fun recordFailure(id: Long, error: String?)

    /** "Upload now": give parked (failed) uploads a fresh set of attempts. */
    @Query("UPDATE outbox SET attempts = 0")
    suspend fun resetAttempts()

    @Query("SELECT COUNT(*) FROM outbox")
    fun observeCount(): Flow<Int>
}
