package com.example.data.repository

import com.example.data.local.DayHistoryDao
import com.example.data.local.DayHistoryEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.StreakState
import com.example.data.local.TodoDao
import com.example.data.local.TodoEntity
import com.example.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

sealed interface DeleteTodoResult {
    data object Deleted : DeleteTodoResult
    data object LockedAfter18 : DeleteTodoResult
}

class TodoRepository(
    private val todoDao: TodoDao,
    private val dayHistoryDao: DayHistoryDao,
    private val prefs: PreferencesManager
) {
    val streakState: StateFlow<StreakState> = prefs.streakState

    fun observeTodosForDate(dateKey: String): Flow<List<TodoEntity>> =
        todoDao.observeTodosForDate(dateKey)

    fun observeRecentHistory(): Flow<List<DayHistoryEntity>> =
        dayHistoryDao.observeRecentHistory()

    suspend fun getIncompleteCount(dateKey: String): Int = withContext(Dispatchers.IO) {
        todoDao.countIncompleteForDate(dateKey)
    }

    suspend fun addTodo(title: String, dateKey: String = DateUtils.todayKey()) =
        withContext(Dispatchers.IO) {
            val cleaned = title.trim()
            if (cleaned.isEmpty()) return@withContext
            todoDao.insert(TodoEntity(title = cleaned, dateKey = dateKey))
            recalculateDayStatus(dateKey)
        }

    suspend fun updateTodoTitle(todo: TodoEntity, newTitle: String) =
        withContext(Dispatchers.IO) {
            val cleaned = newTitle.trim()
            if (cleaned.isEmpty()) return@withContext
            todoDao.update(todo.copy(title = cleaned))
        }

    suspend fun toggleTodo(todo: TodoEntity) = withContext(Dispatchers.IO) {
        val nextDone = !todo.isCompleted
        todoDao.update(
            todo.copy(
                isCompleted = nextDone,
                completedAt = if (nextDone) System.currentTimeMillis() else null
            )
        )
        recalculateDayStatus(todo.dateKey)
    }

    suspend fun deleteTodo(todo: TodoEntity): DeleteTodoResult = withContext(Dispatchers.IO) {
        if (todo.dateKey == DateUtils.todayKey() && DateUtils.isAfter18()) {
            return@withContext DeleteTodoResult.LockedAfter18
        }
        todoDao.deleteById(todo.id)
        recalculateDayStatus(todo.dateKey)
        DeleteTodoResult.Deleted
    }

    private suspend fun recalculateDayStatus(dateKey: String) {
        val list = todoDao.getTodosForDate(dateKey)
        val total = list.size
        val completed = list.count { it.isCompleted }
        val allDone = total > 0 && completed == total

        dayHistoryDao.upsert(
            DayHistoryEntity(
                dateKey = dateKey,
                totalCount = total,
                completedCount = completed,
                allDone = allDone
            )
        )

        if (dateKey == DateUtils.todayKey()) {
            val state = prefs.streakState.value
            if (allDone && state.lastCreditedDate != dateKey) {
                val updated = state.currentStreak + 1
                prefs.updateStreakState(
                    state.copy(
                        currentStreak = updated,
                        bestStreak = maxOf(state.bestStreak, updated),
                        lastCreditedDate = dateKey
                    )
                )
            } else if (!allDone && state.lastCreditedDate == dateKey) {
                val rolledBack = (state.currentStreak - 1).coerceAtLeast(0)
                prefs.updateStreakState(
                    state.copy(
                        currentStreak = rolledBack,
                        lastCreditedDate = DateUtils.yesterdayKey().takeIf {
                            dayHistoryDao.getByDate(it)?.allDone == true
                        } ?: ""
                    )
                )
            }
        }
    }

    /**
     * Evaluates previous day(s) when app starts, resumes, or midnight alarm triggers.
     * If yesterday had incomplete todos at 00:00 (or wasn't completed when a streak was active),
     * streak resets to 0.
     */
    suspend fun evaluatePastDays(nowMillis: Long = System.currentTimeMillis()) =
        withContext(Dispatchers.IO) {
            val today = DateUtils.todayKey(nowMillis)
            val yesterday = DateUtils.yesterdayKey(nowMillis)
            val state = prefs.streakState.value

            if (state.lastEvaluatedDate == today) return@withContext

            val yesterdayTodos = todoDao.getTodosForDate(yesterday)
            val yTotal = yesterdayTodos.size
            val yCompleted = yesterdayTodos.count { it.isCompleted }
            val yAllDone = yTotal > 0 && yCompleted == yTotal

            if (yTotal > 0) {
                dayHistoryDao.upsert(
                    DayHistoryEntity(
                        dateKey = yesterday,
                        totalCount = yTotal,
                        completedCount = yCompleted,
                        allDone = yAllDone
                    )
                )
            }

            var newStreak = state.currentStreak
            var newBest = state.bestStreak
            var newCredited = state.lastCreditedDate

            when {
                // Yesterday had unfinished todos by 00:00 -> streak resets to 0
                yTotal > 0 && !yAllDone -> {
                    newStreak = 0
                }
                // Yesterday was completed and not credited yet
                yAllDone && newCredited != yesterday -> {
                    newStreak += 1
                    newBest = maxOf(newBest, newStreak)
                    newCredited = yesterday
                }
                // No todos yesterday and streak came from an older day -> missed day resets streak
                yTotal == 0 && newCredited.isNotBlank() && newCredited != yesterday && newCredited != today -> {
                    newStreak = 0
                }
            }

            prefs.updateStreakState(
                StreakState(
                    currentStreak = newStreak,
                    bestStreak = newBest,
                    lastEvaluatedDate = today,
                    lastCreditedDate = newCredited
                )
            )
        }
}
