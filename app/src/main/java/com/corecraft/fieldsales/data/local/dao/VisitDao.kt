package com.corecraft.fieldsales.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.corecraft.fieldsales.data.local.entity.Visit
import kotlinx.coroutines.flow.Flow

@Dao
interface VisitDao {
    /** No REPLACE: a visit id is created once. A duplicate insert is a bug and should fail loudly. */
    @Insert
    suspend fun insert(visit: Visit)

    @Query("SELECT * FROM visits WHERE id = :id")
    suspend fun getById(id: String): Visit?

    /** Visits from [sinceMillis] onwards (start of today), newest first. */
    @Query("SELECT * FROM visits WHERE repId = :repId AND capturedAt >= :sinceMillis ORDER BY capturedAt DESC")
    fun observeSince(repId: String, sinceMillis: Long): Flow<List<Visit>>

    @Query("UPDATE visits SET syncStatus = :status WHERE id = :id")
    suspend fun setSyncStatus(id: String, status: String)

    @Query("UPDATE visits SET photoSyncStatus = :status, photoUrl = :url WHERE id = :id")
    suspend fun setPhotoResult(id: String, status: String, url: String?)

    @Query("SELECT COUNT(*) FROM visits WHERE syncStatus != 'SYNCED' OR photoSyncStatus != 'SYNCED'")
    fun observePendingCount(): Flow<Int>
}
