package live.videocall

import android.annotation.SuppressLint
import android.app.Application
import android.app.Notification
import io.getstream.video.android.core.RingingState
import io.getstream.video.android.core.notifications.DefaultNotificationHandler
import io.getstream.video.android.model.StreamCallId
import org.greenrobot.eventbus.EventBus
import timber.log.Timber

class CustomNotificationHandler(private val application: Application) :
  DefaultNotificationHandler(
    application = application,
    hideRingingNotificationInForeground = false,
  ) {

  private val throttler = Throttler(3000)

  @SuppressLint("MissingPermission")
  override fun onMissedCall(callId: StreamCallId, callDisplayName: String) {
    Timber.i("onMissedCall")
    HostManager.updateHostAvailability(HostManager.HostAvailabilityStatus.AVAILABLE) {}
    EventBus.getDefault().post(IncomingCallActivity.IncomingCallCallbacks.MissedCall)
    AnalyticsWrapper.hostMissedCall(callId.id.toString(), Storage.getUserId())
  }

  override fun getRingingCallNotification(
    ringingState: RingingState,
    callId: StreamCallId,
    callDisplayName: String?,
    shouldHaveContentIntent: Boolean,
  ): Notification? {
    Timber.i("getRingingCallNotification")

    if (BestieApp.isCallRunning) {
      Timber.i("On-going call, ignoring ringing notification")
      return null
    }

    if (BestieApp.hasIncomingCall) {
      Timber.i("has incoming call, ignoring ringing notification")
      return null
    }

    throttler.publish {
      if (BestieApp.appInBackground) {
        Timber.i("App in background, ignoring ringing UI")
        return@publish
      }

      if (!Storage.isHost()) {
        Timber.i(
          "getRingingCallNotification was invoked but not a host, not starting IncomingCallActivity"
        )
        return@publish
      }
      HostManager.updateHostAvailability(HostManager.HostAvailabilityStatus.BUSY) {}
      Timber.i("getRingingCallNotification was invoked, starting IncomingCallActivity")
      IncomingCallActivity.start(BestieApp.instance, callId.id)
    }
    return super.getRingingCallNotification(
      ringingState,
      callId,
      callDisplayName,
      shouldHaveContentIntent,
    )
  }
}
