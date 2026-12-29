package com.example.ui.limits

import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.repository.AppUsageEntry
import com.example.data.repository.InstalledApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LimitsViewModel(private val container: AppContainer) : ViewModel() {
    private val usageRepo = container.usageLimitRepository
    private val appsRepo = container.appsRepository

    val limitsMap: StateFlow<Map<String, Int>> = usageRepo.limitsMapFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val _entries = MutableStateFlow<List<AppUsageEntry>>(emptyList())
    val entries: StateFlow<List<AppUsageEntry>> = _entries.asStateFlow()

    private val _totalMinutesToday = MutableStateFlow(0)
    val totalMinutesToday: StateFlow<Int> = _totalMinutesToday.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    fun refresh(installedApps: List<InstalledApp>) {
        viewModelScope.launch {
            _isLoading.value = true
            val list = if (installedApps.isEmpty()) appsRepo.loadLaunchableApps() else installedApps
            val report = usageRepo.loadUsageReport(list)
            _entries.value = report
            _totalMinutesToday.value = (report.sumOf { it.usedMillis } / 60_000L).toInt()
            _isLoading.value = false
        }
    }

    fun setLimit(packageName: String, label: String, minutes: Int, installedApps: List<InstalledApp>) {
        viewModelScope.launch {
            usageRepo.setLimit(packageName, label, minutes)
            refresh(installedApps)
        }
    }

    fun removeLimit(packageName: String, installedApps: List<InstalledApp>) {
        viewModelScope.launch {
            usageRepo.removeLimit(packageName)
            refresh(installedApps)
        }
    }

    suspend fun loadIcon(packageName: String): ImageBitmap? = appsRepo.getAppIcon(packageName)

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LimitsViewModel(container) as T
        }
    }
}
