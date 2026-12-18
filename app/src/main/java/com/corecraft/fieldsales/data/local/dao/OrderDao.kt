package com.corecraft.fieldsales.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.corecraft.fieldsales.data.local.entity.Order
import com.corecraft.fieldsales.data.local.entity.OrderLine
import com.corecraft.fieldsales.data.local.entity.OrderWithLines
import kotlinx.coroutines.flow.Flow

@Dao
interface OrderDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOrder(order: Order)

    @Insert
    suspend fun insertLines(lines: List<OrderLine>)

    @Query("DELETE FROM order_lines WHERE orderId = :orderId")
    suspend fun deleteLines(orderId: String)

    /** Replaces the whole line set atomically; used when a draft is edited. */
    @Transaction
    suspend fun saveWithLines(order: Order, lines: List<OrderLine>) {
        upsertOrder(order)
        deleteLines(order.id)
        insertLines(lines)
    }

    @Update
    suspend fun updateLine(line: OrderLine)

    @Transaction
    @Query("SELECT * FROM orders WHERE id = :id")
    suspend fun getWithLines(id: String): OrderWithLines?

    @Transaction
    @Query("SELECT * FROM orders WHERE visitId = :visitId")
    fun observeForVisit(visitId: String): Flow<List<OrderWithLines>>

    @Transaction
    @Query("SELECT * FROM orders WHERE repId = :repId AND createdAt >= :sinceMillis ORDER BY createdAt DESC")
    fun observeSince(repId: String, sinceMillis: Long): Flow<List<OrderWithLines>>

    @Query("UPDATE orders SET syncStatus = :status, hasPriceChange = :hasPriceChange WHERE id = :id")
    suspend fun setSyncResult(id: String, status: String, hasPriceChange: Boolean)
}
