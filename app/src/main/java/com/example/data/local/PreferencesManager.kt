package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

data class StreakState(
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val lastEvaluatedDate: String = "",
    val lastCreditedDate: String = ""
)

data class CityOption(
    val name: String,
    val lat: Double,
    val lon: Double
)

object IndonesianCities {
    val all = listOf(
        CityOption("Jakarta", -6.2088, 106.8456),
        CityOption("Bandung", -6.9175, 107.6191),
        CityOption("Surabaya", -7.2575, 112.7521),
        CityOption("Yogyakarta", -7.7956, 110.3695),
        CityOption("Semarang", -6.9667, 110.4167),
        CityOption("Medan", 3.5952, 98.6722),
        CityOption("Makassar", -5.1477, 119.4327),
        CityOption("Denpasar", -8.6705, 115.2126),
        CityOption("Palembang", -2.9761, 104.7754),
        CityOption("Balikpapan", -1.2379, 116.8529)
    )
}

class PreferencesManager(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("konsisten_prefs", Context.MODE_PRIVATE)

    private val _dockPackages = MutableStateFlow(loadDockPackages())
    val dockPackages: StateFlow<List<String>> = _dockPackages.asStateFlow()

    private val _streakState = MutableStateFlow(loadStreakState())
    val streakState: StateFlow<StreakState> = _streakState.asStateFlow()

    private val _selectedCity = MutableStateFlow(loadSelectedCity())
    val selectedCity: StateFlow<CityOption> = _selectedCity.asStateFlow()

    private val _useGpsWeather = MutableStateFlow(prefs.getBoolean(KEY_USE_GPS_WEATHER, true))
    val useGpsWeather: StateFlow<Boolean> = _useGpsWeather.asStateFlow()

    private val _showWeatherWidget = MutableStateFlow(prefs.getBoolean(KEY_SHOW_WEATHER, true))
    val showWeatherWidget: StateFlow<Boolean> = _showWeatherWidget.asStateFlow()

    private fun loadDockPackages(): List<String> {
        val raw = prefs.getString(KEY_DOCK_PACKAGES, "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split("|").filter { it.isNotBlank() }.take(MAX_DOCK_SLOTS)
    }

    fun setDockPackages(packages: List<String>) {
        val cleaned = packages.distinct().take(MAX_DOCK_SLOTS)
        prefs.edit().putString(KEY_DOCK_PACKAGES, cleaned.joinToString("|")).apply()
        _dockPackages.value = cleaned
    }

    fun toggleDockPackage(packageName: String) {
        val current = _dockPackages.value.toMutableList()
        if (current.contains(packageName)) {
            current.remove(packageName)
        } else {
            if (current.size >= MAX_DOCK_SLOTS) {
                current.removeAt(current.lastIndex)
            }
            current.add(packageName)
        }
        setDockPackages(current)
    }

    fun hasInitializedDock(): Boolean = prefs.getBoolean(KEY_DOCK_INITIALIZED, false)

    fun markDockInitialized() {
        prefs.edit().putBoolean(KEY_DOCK_INITIALIZED, true).apply()
    }

    private fun loadStreakState(): StreakState {
        return StreakState(
            currentStreak = prefs.getInt(KEY_STREAK_CURRENT, 0),
            bestStreak = prefs.getInt(KEY_STREAK_BEST, 0),
            lastEvaluatedDate = prefs.getString(KEY_LAST_EVALUATED_DATE, "") ?: "",
            lastCreditedDate = prefs.getString(KEY_LAST_CREDITED_DATE, "") ?: ""
        )
    }

    fun updateStreakState(state: StreakState) {
        prefs.edit()
            .putInt(KEY_STREAK_CURRENT, state.currentStreak)
            .putInt(KEY_STREAK_BEST, state.bestStreak)
            .putString(KEY_LAST_EVALUATED_DATE, state.lastEvaluatedDate)
            .putString(KEY_LAST_CREDITED_DATE, state.lastCreditedDate)
            .apply()
        _streakState.value = state
    }

    private fun loadSelectedCity(): CityOption {
        val name = prefs.getString(KEY_CITY_NAME, "Jakarta") ?: "Jakarta"
        return IndonesianCities.all.find { it.name == name } ?: IndonesianCities.all.first()
    }

    fun setSelectedCity(city: CityOption) {
        prefs.edit().putString(KEY_CITY_NAME, city.name).apply()
        _selectedCity.value = city
    }

    fun setUseGpsWeather(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_USE_GPS_WEATHER, enabled).apply()
        _useGpsWeather.value = enabled
    }

    fun setShowWeatherWidget(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_WEATHER, enabled).apply()
        _showWeatherWidget.value = enabled
    }

    fun saveWeatherCache(tempC: Double, code: Int, cityName: String, timestamp: Long) {
        prefs.edit()
            .putFloat(KEY_WEATHER_TEMP, tempC.toFloat())
            .putInt(KEY_WEATHER_CODE, code)
            .putString(KEY_WEATHER_CITY, cityName)
            .putLong(KEY_WEATHER_TIME, timestamp)
            .apply()
    }

    fun loadWeatherCache(): CachedWeather? {
        val time = prefs.getLong(KEY_WEATHER_TIME, 0L)
        if (time == 0L) return null
        return CachedWeather(
            tempC = prefs.getFloat(KEY_WEATHER_TEMP, 0f).toDouble(),
            code = prefs.getInt(KEY_WEATHER_CODE, 0),
            cityName = prefs.getString(KEY_WEATHER_CITY, "Jakarta") ?: "Jakarta",
            timestamp = time
        )
    }

    /**
     * Synchronous mirror of daily limits for AppBlockAccessibilityService so checks stay fast
     * without waiting on Room coroutine dispatch.
     */
    fun saveLimitsMirror(limits: Map<String, Int>) {
        val obj = JSONObject()
        limits.forEach { (pkg, min) -> obj.put(pkg, min) }
        prefs.edit().putString(KEY_LIMITS_MIRROR, obj.toString()).apply()
    }

    fun loadLimitsMirror(): Map<String, Int> {
        val raw = prefs.getString(KEY_LIMITS_MIRROR, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val map = mutableMapOf<String, Int>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                map[key] = obj.getInt(key)
            }
            map
        }.getOrDefault(emptyMap())
    }

    fun wasFiveMinuteWarningSent(packageName: String, dateKey: String): Boolean {
        return prefs.getString("warn5_$packageName", "") == dateKey
    }

    fun markFiveMinuteWarningSent(packageName: String, dateKey: String) {
        prefs.edit().putString("warn5_$packageName", dateKey).apply()
    }

    fun wasBlockedNotifSent(packageName: String, dateKey: String): Boolean {
        return prefs.getString("blocknotif_$packageName", "") == dateKey
    }

    fun markBlockedNotifSent(packageName: String, dateKey: String) {
        prefs.edit().putString("blocknotif_$packageName", dateKey).apply()
    }

    data class CachedWeather(
        val tempC: Double,
        val code: Int,
        val cityName: String,
        val timestamp: Long
    )

    companion object {
        const val MAX_DOCK_SLOTS = 5
        private const val KEY_DOCK_PACKAGES = "dock_packages"
        private const val KEY_DOCK_INITIALIZED = "dock_initialized"
        private const val KEY_STREAK_CURRENT = "streak_current"
        private const val KEY_STREAK_BEST = "streak_best"
        private const val KEY_LAST_EVALUATED_DATE = "last_evaluated_date"
        private const val KEY_LAST_CREDITED_DATE = "last_credited_date"
        private const val KEY_CITY_NAME = "city_name"
        private const val KEY_USE_GPS_WEATHER = "use_gps_weather"
        private const val KEY_SHOW_WEATHER = "show_weather"
        private const val KEY_WEATHER_TEMP = "weather_temp"
        private const val KEY_WEATHER_CODE = "weather_code"
        private const val KEY_WEATHER_CITY = "weather_city"
        private const val KEY_WEATHER_TIME = "weather_time"
        private const val KEY_LIMITS_MIRROR = "limits_mirror"
    }
}
