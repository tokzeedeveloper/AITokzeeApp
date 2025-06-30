package live.buddy

import androidx.annotation.Keep
import io.getstream.android.push.firebase.FirebasePushDeviceGenerator
import io.getstream.video.android.core.GEO
import io.getstream.video.android.core.StreamVideo
import io.getstream.video.android.core.StreamVideoBuilder
import io.getstream.video.android.core.notifications.NotificationConfig
import io.getstream.video.android.model.User
import io.getstream.video.android.model.UserType
import live.buddycall.chat.BytemaskConfig
import timber.log.Timber

object StreamClient {

  @Keep
  data class StreamUser(
    val id: String = "",
    val name: String = "",
    val image: String = "",
    val token: String = "",
  )

  fun createAndInit(): StreamVideo {
    val streamUser = Storage.getStreamUser()
    if (streamUser == null) {
      Timber.e("Stream user is not initialized")
      throw IllegalStateException("Stream user is not initialized")
    }

    Timber.i("Init stream with user: $streamUser")

    return StreamVideoBuilder(
        context = BuddyApp.instance,
        apiKey = BytemaskConfig.streamAPIKey,
        geo = GEO.GlobalEdgeNetwork,
        ensureSingleInstance = true,
        user =
          User(
            id = streamUser.id,
            name = streamUser.name,
            image = streamUser.image,
            type = UserType.Authenticated,
          ),
        token = streamUser.token,
        notificationConfig =
          NotificationConfig(
            pushDeviceGenerators = listOf(FirebasePushDeviceGenerator(providerName = "BuddyPush", context = BuddyApp.instance)),
            notificationHandler = CustomNotificationHandler(BuddyApp.instance),
          ),
      )
      .build()
  }
}
