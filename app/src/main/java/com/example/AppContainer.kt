package com.example

import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesManager
import com.example.data.repository.AppsRepository
import com.example.data.repository.FileManagerRepository
import com.example.data.repository.TodoRepository
import com.example.data.repository.UsageLimitRepository
import com.example.data.repository.WeatherRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: AppDatabase = AppDatabase.getInstance(appContext)
    val prefs: PreferencesManager = PreferencesManager(appContext)
    val weatherRepository: WeatherRepository = WeatherRepository(appContext, prefs)
    val appsRepository: AppsRepository = AppsRepository(
        context = appContext,
        hiddenAppDao = database.hiddenAppDao(),
        appUsageMetaDao = database.appUsageMetaDao(),
        prefs = prefs
    )
    val todoRepository: TodoRepository = TodoRepository(
        todoDao = database.todoDao(),
        dayHistoryDao = database.dayHistoryDao(),
        prefs = prefs
    )
    val usageLimitRepository: UsageLimitRepository = UsageLimitRepository(
        context = appContext,
        appLimitDao = database.appLimitDao(),
        prefs = prefs,
        appsRepository = appsRepository
    )
    val fileManagerRepository: FileManagerRepository = FileManagerRepository(appContext)
}
