package com.example.ui.home

import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.local.CityOption
import com.example.data.local.PreferencesManager
import com.example.data.repository.AppSortOrder
import com.example.data.repository.InstalledApp
import com.example.data.repository.WeatherState
import com.example.util.DateUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(private val container: AppContainer) : ViewModel() {

    private val appsRepo = container.appsRepository
    private val weatherRepo = container.weatherRepository
    private val prefs: PreferencesManager = container.prefs

    private val _clockText = MutableStateFlow(DateUtils.formatClock())
    val clockText: StateFlow<String> = _clockText.asStateFlow()

    private val _dateText = MutableStateFlow(DateUtils.formatFullDate())
    val dateText: StateFlow<String> = _dateText.asStateFlow()

    private val _isAfter18 = MutableStateFlow(DateUtils.isAfter18())
    val isAfter18: StateFlow<Boolean> = _isAfter18.asStateFlow()

    private val _weather = MutableStateFlow(
        weatherRepo.getCachedWeather() ?: WeatherState(isLoading = true)
    )
    val weather: StateFlow<WeatherState> = _weather.asStateFlow()

    val showWeatherWidget: StateFlow<Boolean> = prefs.showWeatherWidget
    val selectedCity: StateFlow<CityOption> = prefs.selectedCity
    val useGpsWeather: StateFlow<Boolean> = prefs.useGpsWeather
    val dockPackages: StateFlow<List<String>> = prefs.dockPackages

    private val _rawApps = MutableStateFlow<List<InstalledApp>>(emptyList())
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortOrder = MutableStateFlow(AppSortOrder.ALPHABETICAL)
    val sortOrder: StateFlow<AppSortOrder> = _sortOrder.asStateFlow()

    val hiddenPackages: StateFlow<Set<String>> = appsRepo.hiddenPackages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val allApps: StateFlow<List<InstalledApp>> = combine(
        _rawApps,
        appsRepo.usageMetaMap
    ) { raw, meta ->
        raw.map { app ->
            val m = meta[app.packageName]
            app.copy(
                launchCount = m?.launchCount ?: 0,
                lastLaunchedAt = m?.lastLaunchedAt ?: 0L
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val visibleApps: StateFlow<List<InstalledApp>> = combine(
        allApps,
        hiddenPackages,
        _searchQuery,
        _sortOrder
    ) { apps, hidden, query, sort ->
        val filtered = apps.filter { app ->
            !hidden.contains(app.packageName) &&
                (query.isBlank() || app.label.contains(query, ignoreCase = true))
        }
        when (sort) {
            AppSortOrder.ALPHABETICAL -> filtered.sortedBy { it.label.lowercase() }
            AppSortOrder.FREQUENT -> filtered.sortedWith(
                compareByDescending<InstalledApp> { it.launchCount }
                    .thenByDescending { it.lastLaunchedAt }
                    .thenBy { it.label.lowercase() }
            )
            AppSortOrder.RECENT -> filtered.sortedWith(
                compareByDescending<InstalledApp> { maxOf(it.lastLaunchedAt, it.installTime) }
                    .thenBy { it.label.lowercase() }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hiddenAppsList: StateFlow<List<InstalledApp>> = combine(allApps, hiddenPackages) { apps, hidden ->
        apps.filter { hidden.contains(it.packageName) }.sortedBy { it.label.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dockApps: StateFlow<List<InstalledApp>> = combine(allApps, dockPackages) { apps, dock ->
        val map = apps.associateBy { it.packageName }
        dock.mapNotNull { map[it] }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        startClockTicker()
        refreshApps()
        refreshWeather(forceRefresh = false)
    }

    private fun startClockTicker() {
        viewModelScope.launch {
            while (true) {
                val now = System.currentTimeMillis()
                _clockText.value = DateUtils.formatClock(now)
                _dateText.value = DateUtils.formatFullDate(now)
                _isAfter18.value = DateUtils.isAfter18(now)
                delay(15_000L)
            }
        }
    }

    fun refreshApps() {
        viewModelScope.launch {
            _rawApps.value = appsRepo.loadLaunchableApps()
        }
    }

    fun refreshWeather(forceRefresh: Boolean = true) {
        viewModelScope.launch {
            val current = _weather.value
            _weather.value = current.copy(isLoading = true)
            _weather.value = weatherRepo.fetchCurrentWeather(forceRefresh = forceRefresh)
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateSortOrder(order: AppSortOrder) {
        _sortOrder.value = order
    }

    fun launchApp(packageName: String) {
        viewModelScope.launch {
            appsRepo.launchApp(packageName)
        }
    }

    fun toggleDock(packageName: String) {
        prefs.toggleDockPackage(packageName)
    }

    fun hideApp(packageName: String) {
        viewModelScope.launch {
            appsRepo.hideApp(packageName)
        }
    }

    fun unhideApp(packageName: String) {
        viewModelScope.launch {
            appsRepo.unhideApp(packageName)
        }
    }

    fun selectCity(city: CityOption) {
        prefs.setSelectedCity(city)
        prefs.setUseGpsWeather(false)
        refreshWeather(forceRefresh = true)
    }

    fun setUseGpsWeather(enabled: Boolean) {
        prefs.setUseGpsWeather(enabled)
        refreshWeather(forceRefresh = true)
    }

    fun setShowWeatherWidget(enabled: Boolean) {
        prefs.setShowWeatherWidget(enabled)
    }

    suspend fun loadIcon(packageName: String): ImageBitmap? = appsRepo.getAppIcon(packageName)

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(container) as T
        }
    }
}
