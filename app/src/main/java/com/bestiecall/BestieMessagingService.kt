package com.bestiecall

import androidx.lifecycle.lifecycleScope
import com.google.firebase.messaging.RemoteMessage
import com.skydoves.firebase.messaging.lifecycle.ktx.LifecycleAwareFirebaseMessagingService
import io.getstream.android.push.firebase.FirebaseMessagingDelegate
import io.getstream.android.video.generated.models.CallRejectedEvent
import io.getstream.video.android.core.StreamVideo
import kotlinx.coroutines.launch
import timber.log.Timber

class BestieMessagingService : LifecycleAwareFirebaseMessagingService() {

  override fun onNewToken(token: String) {
    try {
      FirebaseMessagingDelegate.registerFirebaseToken(token, "firebase")
    } catch (exception: Exception) {
      Timber.e(exception)
    }
  }

  override fun onMessageReceived(message: RemoteMessage) {
    try {
      if (FirebaseMessagingDelegate.handleRemoteMessage(message)) {
        Timber.i("Remote message was sent from Stream: ${message.data}")
        try {
          val callId = message.data["call_cid"]?.replace("default:", "")
          Timber.i("CallId: $callId")

          if (message.data["type"] != "call.missed") {
            HostManager.updateHostAvailability(HostManager.HostAvailabilityStatus.BUSY) {}
          }

          lifecycleScope.launch {
            val call = StreamVideo.instance().call(type = "default", id = callId ?: "")
            call.subscribe { event ->
              Timber.i("Event from Notification: $event")
              if (event is CallRejectedEvent) {
                HostManager.updateHostAvailability(HostManager.HostAvailabilityStatus.AVAILABLE) {}
              }
            }
          }
        } catch (exception: Exception) {
          Timber.e("Exception while handling remote message: ${exception.message}")
        }


      } else {
        Timber.i("Custom remote message received: ${message.data}")
      }
    } catch (exception: Exception) {
      Timber.e(exception)
    }
  }
}
