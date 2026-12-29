package com.example.data.repository

import android.annotation.SuppressLint
import android.content.Context
import android.location.LocationManager
import com.example.data.local.PreferencesManager
import com.example.data.remote.WeatherApi
import com.example.util.PermissionUtils
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

data class WeatherState(
    val isLoading: Boolean = false,
    val temperatureC: Double? = null,
    val weatherCode: Int = 0,
    val description: String = "Memuat cuaca…",
    val cityName: String = "Jakarta",
    val isOffline: Boolean = false
)

class WeatherRepository(
    private val context: Context,
    private val prefs: PreferencesManager
) {
    private val api: WeatherApi by lazy {
        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
        val client = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(WeatherApi::class.java)
    }

    fun getCachedWeather(): WeatherState? {
        val cached = prefs.loadWeatherCache() ?: return null
        return WeatherState(
            isLoading = false,
            temperatureC = cached.tempC,
            weatherCode = cached.code,
            description = describeWmoCode(cached.code),
            cityName = cached.cityName,
            isOffline = false
        )
    }

    suspend fun fetchCurrentWeather(forceRefresh: Boolean = false): WeatherState =
        withContext(Dispatchers.IO) {
            val cached = prefs.loadWeatherCache()
            val now = System.currentTimeMillis()
            if (!forceRefresh && cached != null && (now - cached.timestamp) < 20 * 60 * 1000L) {
                return@withContext WeatherState(
                    isLoading = false,
                    temperatureC = cached.tempC,
                    weatherCode = cached.code,
                    description = describeWmoCode(cached.code),
                    cityName = cached.cityName,
                    isOffline = false
                )
            }

            val selectedCity = prefs.selectedCity.value
            val gpsCoords = if (prefs.useGpsWeather.value && PermissionUtils.hasLocationPermission(context)) {
                getLastKnownCoords()
            } else {
                null
            }

            val lat = gpsCoords?.first ?: selectedCity.lat
            val lon = gpsCoords?.second ?: selectedCity.lon
            val label = if (gpsCoords != null) "Lokasi Saat Ini" else selectedCity.name

            runCatching {
                val res = api.getCurrentWeather(latitude = lat, longitude = lon)
                val current = res.current ?: error("Data cuaca kosong")
                prefs.saveWeatherCache(current.temperature2m, current.weatherCode, label, now)
                WeatherState(
                    isLoading = false,
                    temperatureC = current.temperature2m,
                    weatherCode = current.weatherCode,
                    description = describeWmoCode(current.weatherCode),
                    cityName = label,
                    isOffline = false
                )
            }.getOrElse {
                if (cached != null) {
                    WeatherState(
                        isLoading = false,
                        temperatureC = cached.tempC,
                        weatherCode = cached.code,
                        description = describeWmoCode(cached.code),
                        cityName = cached.cityName,
                        isOffline = true
                    )
                } else {
                    WeatherState(
                        isLoading = false,
                        temperatureC = null,
                        weatherCode = -1,
                        description = "Cuaca tidak tersedia",
                        cityName = label,
                        isOffline = true
                    )
                }
            }
        }

    @SuppressLint("MissingPermission")
    private fun getLastKnownCoords(): Pair<Double, Double>? {
        return runCatching {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val providers = lm.getProviders(true)
            var bestLocation: android.location.Location? = null
            for (provider in providers) {
                val loc = lm.getLastKnownLocation(provider) ?: continue
                if (bestLocation == null || loc.accuracy < bestLocation.accuracy) {
                    bestLocation = loc
                }
            }
            bestLocation?.let { it.latitude to it.longitude }
        }.getOrNull()
    }

    companion object {
        fun describeWmoCode(code: Int): String = when (code) {
            0 -> "Cerah"
            1 -> "Cerah berawan"
            2 -> "Berawan sebagian"
            3 -> "Mendung"
            45, 48 -> "Berkabut"
            51, 53, 55 -> "Gerimis"
            56, 57 -> "Gerimis dingin"
            61, 63 -> "Hujan ringan"
            65 -> "Hujan lebat"
            66, 67 -> "Hujan beku"
            71, 73, 75, 77 -> "Salju"
            80, 81 -> "Hujan lokal"
            82 -> "Hujan deras"
            95 -> "Badai petir"
            96, 99 -> "Petir & hujan es"
            else -> "Cuaca normal"
        }
    }
}
