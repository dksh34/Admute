package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AdEventDao {
    @Query("SELECT * FROM ad_events ORDER BY timestampMs DESC")
    fun observeAll(): Flow<List<AdEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(event: AdEventEntity): Long

    @Query("DELETE FROM ad_events WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM ad_events")
    suspend fun clearAll()
}

@Dao
interface DetectionRuleDao {
    @Query("SELECT * FROM detection_rules ORDER BY isBuiltIn ASC, createdAtMs DESC")
    fun observeAll(): Flow<List<DetectionRuleEntity>>

    @Query("SELECT COUNT(*) FROM detection_rules")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(rule: DetectionRuleEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(rules: List<DetectionRuleEntity>)

    @Update
    suspend fun update(rule: DetectionRuleEntity)

    @Query("DELETE FROM detection_rules WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustomById(id: Long)
}
