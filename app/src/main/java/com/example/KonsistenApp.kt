package com.example

import android.app.Application
import com.example.service.AlarmScheduler
import com.example.service.NotificationHelper

class KonsistenApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.ensureChannels(this)
        AlarmScheduler.scheduleAll(this)
    }
}
