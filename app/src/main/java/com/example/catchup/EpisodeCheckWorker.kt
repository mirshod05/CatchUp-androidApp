package com.example.catchup

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.Calendar
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager


class EpisodeCheckWorker(
    context: Context,
    params: WorkerParameters
    ) : CoroutineWorker(context,params) {

    override suspend fun doWork(): Result {
        val database = AppDatabase.getDatabase(applicationContext)
        val repo = TvRepository(RetrofitClient.api,database.showDao())

        val prefs = applicationContext.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        val notificationsEnabled = prefs.getBoolean("notifications_enabled", false)
        if (!notificationsEnabled) return Result.success()

        val results = repo.checkForNewEpisodes()
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val todayShows = database.showDao().getEpisodeToday(today)
        Log.d("Episode Worker", "Today shows count: ${todayShows.size}")

        // track notifications
        val notifiedSet = prefs.getStringSet("notified_episodes", mutableSetOf())?.toMutableSet() ?: mutableSetOf()

        //clean old keys
        val iterator = notifiedSet.iterator()
        while (iterator.hasNext()) {
            val key = iterator.next()
            if (!key.endsWith(today)) {
                iterator.remove()
            }
        }
        for (show in todayShows) {
            val key = "${show.id}-${today}"
            if (!notifiedSet.contains(key)) {
                val notification = NotificationCompat.Builder(applicationContext, "episode_channel")
                    .setSmallIcon(R.drawable.ic_launcher_foreground)
                    .setContentTitle("New Episode for ${show.name}")
                    .setContentText("S${show.nextEpSeason} E${show.nextEpNumber} | ${show.nextEpName} airs at ${show.nextEpTime}")
                    .build()
                if (ActivityCompat.checkSelfPermission(
                        applicationContext,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                ) {
                    NotificationManagerCompat.from(applicationContext).notify(show.id, notification)
                }
                notifiedSet.add(key)
            }
        }
        prefs.edit().putStringSet("notified_episodes", notifiedSet).apply()
        Log.d("Episode Worker", "Worker fired at ${Date()}")
        return Result.success()
    }

}