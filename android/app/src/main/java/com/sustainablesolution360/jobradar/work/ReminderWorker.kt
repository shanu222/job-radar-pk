package com.sustainablesolution360.jobradar.work

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.sustainablesolution360.jobradar.JobRadarApp
import com.sustainablesolution360.jobradar.MainActivity
import com.sustainablesolution360.jobradar.R
import com.sustainablesolution360.jobradar.data.SessionState
import com.sustainablesolution360.jobradar.data.daysLeftSafe
import com.sustainablesolution360.jobradar.data.model.Job
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/**
 * Runs about every 6 hours: reminds the user about saved jobs whose last date is in 3 days, tomorrow or today,
 * and (for Pro users) about new jobs that strongly match their CV. Each reminder is shown only once.
 */
class ReminderWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as JobRadarApp).container
        val session = container.session
        if (session.state.value is SessionState.Loading) session.load()
        if (session.token == null || !session.notificationsEnabled.first()) return Result.success()
        if (!canNotify()) return Result.success()

        return try {
            val notified = session.notified()
            val newKeys = mutableListOf<String>()

            val saved = container.api.saved().filter { (it.status ?: "saved") in setOf("saved", "applied") }
            for (job in saved) {
                val d = job.daysLeftSafe() ?: continue
                if (d !in setOf(0, 1, 3)) continue
                val key = "d${job.id}-$d"
                if (key in notified) continue
                notifyJob(
                    job, JobRadarApp.CHANNEL_DEADLINES,
                    title = when (d) { 0 -> "Last date today"; 1 -> "Closes tomorrow"; else -> "Closes in 3 days" },
                    text = job.title + (job.company?.let { " — $it" } ?: ""),
                )
                newKeys += key
            }
            if (newKeys.isNotEmpty()) session.addNotified(newKeys)

            val user = runCatching { container.api.me() }.getOrNull()
            if (user != null) session.updateUser(user)
            if (user?.access?.active == true && user?.hasCv == true) {
                val strong = container.api.matches(null, null, false, minScore = 70)
                val seen = session.seenMatches()
                val fresh = strong.filter { it.id.toString() !in seen }
                if (seen.isNotEmpty() && fresh.isNotEmpty()) {
                    val top = fresh.first()
                    notifyJob(
                        top, JobRadarApp.CHANNEL_MATCHES,
                        title = if (fresh.size == 1) "New strong match for your CV" else "${fresh.size} new strong matches for your CV",
                        text = "${top.score?.toInt() ?: 0}% · ${top.title}",
                    )
                }
                session.setSeenMatches(seen + strong.map { it.id.toString() })
            }
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    private fun canNotify(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    @android.annotation.SuppressLint("MissingPermission")
    private fun notifyJob(job: Job, channel: String, title: String, text: String) {
        val intent = Intent(applicationContext, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(MainActivity.EXTRA_JOB_ID, job.id)
        val pi = PendingIntent.getActivity(applicationContext, job.id, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(applicationContext, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFF1B4A8A.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(if (channel == JobRadarApp.CHANNEL_DEADLINES) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .build()
        NotificationManagerCompat.from(applicationContext).notify(job.id, n)
    }

    companion object {
        fun schedule(context: Context) {
            val req = PeriodicWorkRequestBuilder<ReminderWorker>(6, TimeUnit.HOURS, 1, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork("reminders", ExistingPeriodicWorkPolicy.KEEP, req)
        }
    }
}
