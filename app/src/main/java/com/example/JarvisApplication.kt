package com.example

import android.app.Application
import com.example.services.ReminderReceiver

class JarvisApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        ReminderReceiver.ensureChannel(this)
        container = AppContainer(this)
    }

    override fun onTerminate() {
        super.onTerminate()
        container.voiceEngine.release()
    }
}
