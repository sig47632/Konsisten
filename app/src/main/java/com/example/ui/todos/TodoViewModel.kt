package com.example.ui.todos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.local.DayHistoryEntity
import com.example.data.local.StreakState
import com.example.data.local.TodoEntity
import com.example.data.repository.DeleteTodoResult
import com.example.util.DateUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TodoViewModel(private val container: AppContainer) : ViewModel() {
    private val repo = container.todoRepository

    val streakState: StateFlow<StreakState> = repo.streakState

    val todayTodos: StateFlow<List<TodoEntity>> = repo.observeTodosForDate(DateUtils.todayKey())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentHistory: StateFlow<List<DayHistoryEntity>> = repo.observeRecentHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isAfter18 = MutableStateFlow(DateUtils.isAfter18())
    val isAfter18: StateFlow<Boolean> = _isAfter18.asStateFlow()

    private val _countdownText = MutableStateFlow(computeCountdown())
    val countdownText: StateFlow<String> = _countdownText.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    init {
        evaluateNow()
        viewModelScope.launch {
            while (true) {
                val now = System.currentTimeMillis()
                _isAfter18.value = DateUtils.isAfter18(now)
                _countdownText.value = computeCountdown(now)
                delay(30_000L)
            }
        }
    }

    private fun computeCountdown(now: Long = System.currentTimeMillis()): String {
        return if (DateUtils.isAfter18(now)) {
            "Evaluasi streak dalam ${DateUtils.countdownTo(0, 0, now)}"
        } else {
            "Terkunci hapus dalam ${DateUtils.countdownTo(18, 0, now)}"
        }
    }

    fun evaluateNow() {
        viewModelScope.launch {
            repo.evaluatePastDays()
            _isAfter18.value = DateUtils.isAfter18()
            _countdownText.value = computeCountdown()
        }
    }

    fun addTodo(title: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repo.addTodo(title)
        }
    }

    fun editTodo(todo: TodoEntity, newTitle: String) {
        if (newTitle.isBlank()) return
        viewModelScope.launch {
            repo.updateTodoTitle(todo, newTitle)
        }
    }

    fun toggleTodo(todo: TodoEntity) {
        viewModelScope.launch {
            repo.toggleTodo(todo)
        }
    }

    fun deleteTodo(todo: TodoEntity) {
        viewModelScope.launch {
            when (repo.deleteTodo(todo)) {
                DeleteTodoResult.Deleted -> _feedbackMessage.value = "Todo dihapus."
                DeleteTodoResult.LockedAfter18 ->
                    _feedbackMessage.value = "Todo tidak dapat dihapus setelah pukul 18.00."
            }
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TodoViewModel(container) as T
        }
    }
}
