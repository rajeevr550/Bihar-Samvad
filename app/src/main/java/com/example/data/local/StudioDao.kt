package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StudioDao {
    @Query("SELECT * FROM post_records ORDER BY createdAtEpochMs DESC")
    fun observeAllPosts(): Flow<List<PostRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPost(post: PostRecordEntity): Long

    @Query("UPDATE post_records SET publishStatus = :status, externalPostId = :externalPostId, estimatedReach = :reach WHERE id = :id")
    suspend fun updatePostPublishState(id: Long, status: String, externalPostId: String?, reach: Long)

    @Query("DELETE FROM post_records WHERE id = :id")
    suspend fun deletePost(id: Long)

    @Query("SELECT * FROM earning_logs ORDER BY loggedAtEpochMs DESC")
    fun observeAllEarnings(): Flow<List<EarningLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEarningLog(log: EarningLogEntity): Long

    @Query("DELETE FROM earning_logs WHERE id = :id")
    suspend fun deleteEarningLog(id: Long)
}
