package com.corecraft.fieldsales.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.corecraft.fieldsales.data.local.entity.OutboxOp
import kotlinx.coroutines.flow.Flow

@Dao
interface OutboxDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueue(op: OutboxOp)

    @Query("SELECT COUNT(*) FROM outbox")
    fun observeCount(): Flow<Int>

    @Query("SELECT * FROM outbox ORDER BY createdAt ASC")
    suspend fun getAllPending(): List<OutboxOp>

    @Query("DELETE FROM outbox WHERE id = :id")
    suspend fun delete(id: Long)
}
