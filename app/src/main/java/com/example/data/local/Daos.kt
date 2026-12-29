package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TodoDao {
    @Query("SELECT * FROM todos WHERE dateKey = :dateKey ORDER BY isCompleted ASC, createdAt DESC")
    fun observeTodosForDate(dateKey: String): Flow<List<TodoEntity>>

    @Query("SELECT * FROM todos WHERE dateKey = :dateKey")
    suspend fun getTodosForDate(dateKey: String): List<TodoEntity>

    @Query("SELECT * FROM todos WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): TodoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(todo: TodoEntity): Long

    @Update
    suspend fun update(todo: TodoEntity)

    @Query("DELETE FROM todos WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM todos WHERE dateKey = :dateKey AND isCompleted = 0")
    suspend fun countIncompleteForDate(dateKey: String): Int

    @Query("SELECT COUNT(*) FROM todos WHERE dateKey = :dateKey")
    suspend fun countTotalForDate(dateKey: String): Int
}

@Dao
interface DayHistoryDao {
    @Query("SELECT * FROM day_history ORDER BY dateKey DESC LIMIT 14")
    fun observeRecentHistory(): Flow<List<DayHistoryEntity>>

    @Query("SELECT * FROM day_history WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getByDate(dateKey: String): DayHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: DayHistoryEntity)
}

@Dao
interface AppLimitDao {
    @Query("SELECT * FROM app_limits ORDER BY appLabel ASC")
    fun observeAll(): Flow<List<AppLimitEntity>>

    @Query("SELECT * FROM app_limits")
    suspend fun getAll(): List<AppLimitEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(limit: AppLimitEntity)

    @Query("DELETE FROM app_limits WHERE packageName = :packageName")
    suspend fun delete(packageName: String)
}

@Dao
interface HiddenAppDao {
    @Query("SELECT * FROM hidden_apps")
    fun observeAll(): Flow<List<HiddenAppEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun hide(entity: HiddenAppEntity)

    @Query("DELETE FROM hidden_apps WHERE packageName = :packageName")
    suspend fun unhide(packageName: String)
}

@Dao
interface AppUsageMetaDao {
    @Query("SELECT * FROM app_usage_meta")
    fun observeAll(): Flow<List<AppUsageMetaEntity>>

    @Query("SELECT * FROM app_usage_meta WHERE packageName = :packageName LIMIT 1")
    suspend fun getByPackage(packageName: String): AppUsageMetaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(meta: AppUsageMetaEntity)
}
