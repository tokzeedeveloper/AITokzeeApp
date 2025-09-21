package live.videocall

import com.google.android.gms.ads.identifier.AdvertisingIdClient
import com.google.android.gms.tasks.OnCompleteListener
import com.google.firebase.messaging.FirebaseMessaging
import com.tencent.mmkv.MMKV
import java.util.concurrent.Executors
import live.videocall.LoggingConstants.APP_START
import timber.log.Timber

object UserMetaFetcher {

  fun fetchUserMeta() {
    Executors.newCachedThreadPool().execute {
      try {
        initFCMToken()
        fetchDeviceClass()
        saveAdvertId()
      } catch (e: Exception) {
        Timber.e(e)
      }
    }
  }

  private fun saveAdvertId() {
    if (!MMKV.defaultMMKV().containsKey(Storage.AD_ID)) {
      val adInfo = AdvertisingIdClient.getAdvertisingIdInfo(BestieApp.instance)
      val advertisingId = adInfo.id
      MMKV.defaultMMKV().encode(Storage.AD_ID, advertisingId)
      AnalyticsUserPropertiesWrapper.updateAdvertId(advertisingId.toString())
      Timber.tag(APP_START).i("Advertising ID saved: $advertisingId")
      return
    }
  }

  private fun fetchDeviceClass() {
    if (!MMKV.defaultMMKV().containsKey(Storage.DEVICE_PERF_CLASS)) {
      val devicePerfClass = DevicePerfClass.measureDevicePerformanceClass(BestieApp.instance)
      MMKV.defaultMMKV().encode(Storage.DEVICE_PERF_CLASS, devicePerfClass.ordinal)
      Timber.tag(APP_START).i("Device performance class: $devicePerfClass")
    }
  }

  private fun initFCMToken() {
    FirebaseMessaging.getInstance()
      .token
      .addOnCompleteListener(
        OnCompleteListener { task ->
          if (!task.isSuccessful) {
            Timber.e(task.exception)
            return@OnCompleteListener
          }

          val token = task.result
          Timber.tag(APP_START).i("FCM token: $token")
        }
      )
  }
}
