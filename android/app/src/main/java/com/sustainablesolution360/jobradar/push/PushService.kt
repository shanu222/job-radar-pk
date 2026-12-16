package com.sustainablesolution360.jobradar.push

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.sustainablesolution360.jobradar.JobRadarApp
import com.sustainablesolution360.jobradar.MainActivity
import com.sustainablesolution360.jobradar.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Real-time notifications from the JobRadar server (Firebase Cloud Messaging): deadline reminders,
 * new CV matches and announcements. The server sends data-only messages; we build the notification here.
 */
class PushService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        Push.register(applicationContext, token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val d = message.data
        val title = d["title"] ?: message.notification?.title ?: return
        val body = d["body"] ?: message.notification?.body.orEmpty()
        val channel = when (d["channel"]) {
            "deadlines" -> JobRadarApp.CHANNEL_DEADLINES
            "matches" -> JobRadarApp.CHANNEL_MATCHES
            else -> JobRadarApp.CHANNEL_NEWS
        }
        Push.show(applicationContext, title, body, channel, d["jobId"]?.toIntOrNull(), d["url"])
    }
}

object Push {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Sends this phone's token to the server for the signed-in user (no-op when signed out or notifications are off). */
    fun register(context: Context, token: String? = null) = scope.launch {
        val container = (context.applicationContext as JobRadarApp).container
        if (container.session.token == null) return@launch
        val t = token ?: runCatching { FirebaseMessaging.getInstance().token.await() }.getOrNull() ?: return@launch
        runCatching { container.api.registerPushToken(t) }
    }

    /** Stops notifications on this phone (sign-out or the user turned reminders off). */
    fun unregister(context: Context) = scope.launch {
        val container = (context.applicationContext as JobRadarApp).container
        val current = runCatching { FirebaseMessaging.getInstance().token.await() }.getOrNull()
        if (container.session.token != null && current != null) runCatching { container.api.deletePushToken(current) }
        // A fresh token next time, so the old account never gets this phone's notifications again
        runCatching { FirebaseMessaging.getInstance().deleteToken().await() }
    }

    @android.annotation.SuppressLint("MissingPermission")
    fun show(context: Context, title: String, body: String, channel: String, jobId: Int?, url: String?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .apply {
                if (jobId != null) putExtra(MainActivity.EXTRA_JOB_ID, jobId)
                else if (!url.isNullOrBlank() && url.startsWith("jobradar://")) data = Uri.parse(url)
            }
        val id = jobId ?: (title.hashCode() and 0x7fffffff)
        val pi = PendingIntent.getActivity(context, id, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFF1B4A8A.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setCategory(if (channel == JobRadarApp.CHANNEL_DEADLINES) NotificationCompat.CATEGORY_REMINDER else NotificationCompat.CATEGORY_RECOMMENDATION)
            .setPriority(if (channel == JobRadarApp.CHANNEL_DEADLINES) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .build()
        NotificationManagerCompat.from(context).notify(id, n)
    }
}
