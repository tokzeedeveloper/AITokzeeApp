package com.bestiecall

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import java.util.Calendar
import java.util.Locale
import com.bestiecall.app.R
import timber.log.Timber

class NotificationPullWorker(val context: Context, params: WorkerParameters) :
  Worker(context, params) {

  data class DailyNotification(
    val title: String = "",
    val sub_title: String = "",
    val url: String = "",
  )

  override fun doWork(): Result {

    val db = Firebase.firestore
    val timeOfDay = getTimeOfDay().toLowerCase(Locale.ROOT)
    val docRef = db.collection("notifications").document(timeOfDay)
    docRef
      .get()
      .addOnSuccessListener { document ->
        if (document != null) {
          val dailyNotification = document.toObject(DailyNotification::class.java)
          dailyNotification?.let {
            createNotification(context, dailyNotification.title, dailyNotification.sub_title)
          }
        } else {
          Timber.e("DocumentSnapshot is null")
        }
      }
      .addOnFailureListener { exception -> Timber.e("Notification fetch failed with: ", exception) }

    return Result.success()
  }

  private fun getTimeOfDay(): String {
    val calendar = Calendar.getInstance()
    val hour = calendar.get(Calendar.HOUR_OF_DAY)

    return when (hour) {
      in 5..11 -> "Morning"
      in 12..15 -> "Afternoon"
      in 16..20 -> "Evening"
      else -> "Night"
    }
  }

  private fun createNotification(context: Context, title: String, subTitle: String) {
    val notificationManager =
      context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    val channelId = "default_channel_id"
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel =
        NotificationChannel(channelId, "Default Channel", NotificationManager.IMPORTANCE_DEFAULT)
      notificationManager.createNotificationChannel(channel)
    }

    val notification =
      NotificationCompat.Builder(context, channelId)
        .setSmallIcon(R.drawable.ic_stat_ic_launcher_foreground)
        .setContentTitle(title)
        .setContentText(subTitle)
        .setAutoCancel(true)
        .build()

    // Create an unique ID for the notification
    val notificationId = System.currentTimeMillis().toInt()
    notificationManager.notify(notificationId, notification)
  }
}
