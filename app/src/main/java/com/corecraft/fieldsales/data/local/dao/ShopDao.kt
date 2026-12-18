package com.corecraft.fieldsales.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.corecraft.fieldsales.data.local.entity.Shop
import kotlinx.coroutines.flow.Flow

@Dao
interface ShopDao {
    /** REPLACE = a re-downloaded shop simply overwrites the local copy. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(shops: List<Shop>)

    /** A rep sees shops assigned to them plus shared-territory shops (repId = 'ALL'). */
    @Query("SELECT * FROM shops WHERE repId = :repId OR repId = 'ALL' ORDER BY name")
    fun observeForRep(repId: String): Flow<List<Shop>>

    @Query("SELECT * FROM shops WHERE id = :id")
    suspend fun getById(id: String): Shop?

    @Query("SELECT COUNT(*) FROM shops")
    suspend fun count(): Int
}
