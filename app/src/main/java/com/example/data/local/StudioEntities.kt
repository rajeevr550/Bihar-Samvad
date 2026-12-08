package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "post_records")
data class PostRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val headlineHindi: String,
    val subHeadlineHindi: String,
    val postBodyHindi: String,
    val districtTag: String,
    val category: String,
    val publishStatus: String,
    val externalPostId: String? = null,
    val estimatedReach: Long = 0L,
    val cardImagePath: String? = null,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "earning_logs")
data class EarningLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val source: String,
    val amountInr: Double,
    val note: String,
    val loggedAtEpochMs: Long = System.currentTimeMillis()
)
