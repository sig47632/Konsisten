package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "todos")
data class TodoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val dateKey: String,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
)

@Entity(tableName = "day_history")
data class DayHistoryEntity(
    @PrimaryKey val dateKey: String,
    val totalCount: Int,
    val completedCount: Int,
    val allDone: Boolean
)

@Entity(tableName = "app_limits")
data class AppLimitEntity(
    @PrimaryKey val packageName: String,
    val appLabel: String,
    val limitMinutes: Int
)

@Entity(tableName = "hidden_apps")
data class HiddenAppEntity(
    @PrimaryKey val packageName: String
)

@Entity(tableName = "app_usage_meta")
data class AppUsageMetaEntity(
    @PrimaryKey val packageName: String,
    val launchCount: Int = 0,
    val lastLaunchedAt: Long = 0L
)
