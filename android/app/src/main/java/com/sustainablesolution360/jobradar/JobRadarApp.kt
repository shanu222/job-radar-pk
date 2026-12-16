package com.sustainablesolution360.jobradar

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.work.Configuration
import androidx.work.WorkManager
import com.sustainablesolution360.jobradar.data.AppContainer

class JobRadarApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        WorkManager.initialize(this, Configuration.Builder().setMinimumLoggingLevel(android.util.Log.WARN).build())
        createChannels()
        // Reminders now arrive as real-time push notifications from the server; stop the old 6-hourly check
        WorkManager.getInstance(this).cancelUniqueWork("reminders")
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_DEADLINES, getString(R.string.channel_deadlines), NotificationManager.IMPORTANCE_HIGH)
                .apply { description = getString(R.string.channel_deadlines_desc) },
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_NEWS, getString(R.string.channel_news), NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = getString(R.string.channel_news_desc) },
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_MATCHES, getString(R.string.channel_matches), NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = getString(R.string.channel_matches_desc) },
        )
    }

    companion object {
        const val CHANNEL_DEADLINES = "deadlines"
        const val CHANNEL_MATCHES = "matches"
        const val CHANNEL_NEWS = "news"
    }
}
