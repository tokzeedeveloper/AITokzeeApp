package com.bestiecall

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object JobManager {

  private const val NOTIF_TAG = "notification_job"

  fun scheduleNotificationJob(context: Context) {
    val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    val workRequest =
      PeriodicWorkRequest.Builder(
          NotificationPullWorker::class.java,
          2,
          TimeUnit.HOURS,
          15,
          TimeUnit.MINUTES,
        )
        .setConstraints(constraints)
        .build()

    WorkManager.getInstance(context)
      .enqueueUniquePeriodicWork(NOTIF_TAG, ExistingPeriodicWorkPolicy.KEEP, workRequest)
  }
}
