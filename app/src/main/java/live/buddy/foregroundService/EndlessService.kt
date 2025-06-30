package live.buddy.foregroundService

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import live.buddy.AvailabilityManager
import live.buddy.BuddyApp
import live.buddy.HostDashboard
import live.buddy.HostManager
import live.buddy.IncomingCallActivity
import live.buddy.NetworkUtils
import live.buddy.Storage
import live.buddy.UserManager
import live.buddycall.chat.R
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import timber.log.Timber
import kotlin.time.Duration.Companion.seconds

class EndlessService : Service() {

  private var wakeLock: PowerManager.WakeLock? = null
  private var isServiceStarted = false

  override fun onBind(intent: Intent): IBinder? {
    log("Some component want to bind with the service")
    // We don't provide binding, so return null
    return null
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    log("onStartCommand executed with startId: $startId")
    if (intent != null) {
      val action = intent.action
      log("using an intent with action $action")
      when (action) {
        Actions.START.name -> startService()
        Actions.STOP.name -> stopService()
        else -> log("This should never happen. No action in the received intent")
      }
    } else {
      log("with a null intent. It has been probably restarted by the system.")
    }
    return START_STICKY
  }

  override fun onCreate() {
    super.onCreate()
    log("The service has been created".toUpperCase())
    val notification = createNotification()
    startForeground(1, notification)
    EventBus.getDefault().register(this)
  }

  override fun onDestroy() {
    EventBus.getDefault().unregister(this)
    super.onDestroy()
    log("The service has been destroyed".toUpperCase())
  }

  override fun onTaskRemoved(rootIntent: Intent) {
    val restartServiceIntent =
      Intent(applicationContext, EndlessService::class.java).also { it.setPackage(packageName) }
    val restartServicePendingIntent: PendingIntent =
      PendingIntent.getService(
        this,
        1,
        restartServiceIntent,
        PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE,
      )
    applicationContext.getSystemService(Context.ALARM_SERVICE)
    val alarmService: AlarmManager =
      applicationContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    alarmService.set(
      AlarmManager.ELAPSED_REALTIME,
      SystemClock.elapsedRealtime() + 1000,
      restartServicePendingIntent,
    )
  }

  @OptIn(DelicateCoroutinesApi::class)
  private fun startService() {
    if (isServiceStarted) return
    log("Starting the foreground service task")
    isServiceStarted = true
    setServiceState(this, ServiceState.STARTED)

    // we need this lock so our service gets not affected by Doze Mode
    wakeLock =
      (getSystemService(Context.POWER_SERVICE) as PowerManager).run {
        newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "live.buddy.foregroundService.EndlessService::lock",
          )
          .apply { acquire() }
      }


    GlobalScope.launch(Dispatchers.IO) {
      while (isServiceStarted) {
        delay(45.seconds)
        checkForBusyStatus()
      }
    }
  }

  private fun checkForBusyStatus() {
    AvailabilityManager.checkAvailability()
  }

  @Subscribe
  fun onEvent(event: HostDashboard.HostDashboardEvent) {
    Timber.i("onEvent: $event")
    when (event) {
      is HostDashboard.HostDashboardEvent.DisableService -> {
        log("Stopping the foreground service")
        wakeLock?.let {
          if (it.isHeld) {
            it.release()
          }
        }
        stopForeground(true)
        stopSelf()
        isServiceStarted = false
        setServiceState(this, ServiceState.STOPPED)
      }

      is HostDashboard.HostDashboardEvent.OnNewCall -> {
        IncomingCallActivity.start(this, event.callId)
      }

      else -> {
        log("Unknown event received: $event")
      }
    }
  }

  fun isInternetAvailable(context: Context): Boolean {
    val connectivityManager =
      context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    val network = connectivityManager.activeNetwork ?: return false
    val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false

    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
  }

  fun stopService() {
    log("Stopping the foreground service")
    try {
      if (!isInternetAvailable(this)) {
        Timber.d("No internet available, cannot stop service")
        return
      }

      HostManager.updateAudioAvailability(false, Storage.getUserId()) { isAvailable ->
        log("Audio availability updated: $isAvailable")
        HostManager.updateVideoAvailability(false, Storage.getUserId()) { isAvailable ->
          log("Video availability updated: $isAvailable")
          EventBus.getDefault().post(HostDashboard.HostDashboardEvent.HostOfflineFromNotification)
          wakeLock?.let {
            if (it.isHeld) {
              it.release()
            }
          }
          stopForeground(true)
          stopSelf()
          isServiceStarted = false
          setServiceState(this, ServiceState.STOPPED)
        }
      }
    } catch (e: Exception) {
      Timber.e(e)
      log("Service stopped without being started: ${e.message}")
    }
  }

  private fun createNotification(): Notification {
    val notificationChannelId = "BuddyCall Foreground Channel"

    // depending on the Android API that we're dealing with we will have
    // to use a specific method to create the notification
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val notificationManager =
        getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      val channel =
        NotificationChannel(
            notificationChannelId,
            "BuddyCall Foreground Channel for incoming calls",
            NotificationManager.IMPORTANCE_HIGH,
          )
          .let {
            it.description = "BuddyCall Foreground Channel for incoming calls"
            it
          }
      notificationManager.createNotificationChannel(channel)
    }

    // Create stop intent
    val stopIntent = Intent(this, EndlessService::class.java).apply { action = Actions.STOP.name }
    val stopPendingIntent =
      PendingIntent.getService(this, 0, stopIntent, PendingIntent.FLAG_IMMUTABLE)

    val pendingIntent: PendingIntent =
      Intent(this, HostDashboard::class.java).let { notificationIntent ->
        PendingIntent.getActivity(this, 0, notificationIntent, PendingIntent.FLAG_IMMUTABLE)
      }

    val builder: Notification.Builder =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
        Notification.Builder(this, notificationChannelId)
      else Notification.Builder(this)

    return builder
      .setContentTitle("BuddyCall")
      .setContentText(
        "Audio - ₹${HostDashboard.audioPrice}/min & Video - ₹${HostDashboard.videoPrice}/min"
      )
      .setContentIntent(pendingIntent)
      .setSmallIcon(R.drawable.ic_stat_app_logo)
      .build()
  }
}
