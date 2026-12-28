package com.example.shopvisittracker.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "visits")
data class Visit(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val shopName: String,
    val outcome: String,
    val note: String,
    val visitedAt: Long,
    val isSynced: Boolean = false
)
