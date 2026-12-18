package com.corecraft.fieldsales.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.corecraft.fieldsales.data.local.entity.Order
import com.corecraft.fieldsales.data.local.entity.OrderLine
import com.corecraft.fieldsales.data.local.entity.OrderWithLines
import kotlinx.coroutines.flow.Flow

@Dao
interface OrderDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: Order)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLines(lines: List<OrderLine>)

    @Transaction
    suspend fun saveWithLines(order: Order, lines: List<OrderLine>) {
        insertOrder(order)
        insertLines(lines)
    }

    @Transaction
    @Query("SELECT * FROM orders WHERE repId = :repId AND createdAt >= :since ORDER BY createdAt DESC")
    fun observeSince(repId: String, since: Long): Flow<List<OrderWithLines>>
}
