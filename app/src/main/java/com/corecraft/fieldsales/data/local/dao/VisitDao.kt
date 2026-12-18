package com.corecraft.fieldsales.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.corecraft.fieldsales.data.local.entity.Visit
import kotlinx.coroutines.flow.Flow

@Dao
interface VisitDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(visit: Visit)

    @Query("SELECT * FROM visits WHERE repId = :repId AND capturedAt >= :since ORDER BY capturedAt DESC")
    fun observeSince(repId: String, since: Long): Flow<List<Visit>>

    @Query("SELECT * FROM visits WHERE id = :id")
    suspend fun getById(id: String): Visit?
}
