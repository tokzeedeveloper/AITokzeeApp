package live.videocall

import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.google.gson.Gson
import com.tencent.mmkv.MMKV
import io.appwrite.Query
import io.appwrite.extensions.toJson
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import live.videocall.BestieApp.Companion.databases
import live.videocall.chat.BuildConfig
import live.videocall.chat.BytemaskConfig
import timber.log.Timber

object HostManager {

  private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

  private val debouncerAudio = Debouncer(500)
  private val debouncerVideo = Debouncer(500)

  enum class HostAvailabilityStatus {
    AVAILABLE,
    BUSY,
    OFFLINE
  }

  fun updateHostAvailability(status: HostAvailabilityStatus, callback: ((Boolean) -> Unit)?) {

    val busy = when (status) {
      HostAvailabilityStatus.AVAILABLE -> false
      HostAvailabilityStatus.BUSY -> true
      HostAvailabilityStatus.OFFLINE -> true
    }

    if (status == HostAvailabilityStatus.BUSY) {
      MMKV.defaultMMKV().encode("check_host_availability", true)
    }

    scope.launch {
      try {
        databases.updateDocument(
          databaseId = BytemaskConfig.databaseID,
          collectionId = BytemaskConfig.hostsCollectionID,
          documentId = Storage.getUserId(),
          data = mapOf("busy" to busy))
        Timber.d("Host availability updated successfully: $busy")
        if (callback != null) {
          callback(true)
        }
      } catch (exception: Exception) {
        Timber.e("Error updating host availability: ${exception.message}")
      }
    }
  }

  fun disableAudioVideoAvailability(hostId: String) {
    scope.launch {
      try {
          databases.updateDocument(
            databaseId = BytemaskConfig.databaseID,
            collectionId = BytemaskConfig.hostsCollectionID,
            documentId = hostId,
            data = mapOf("audio_enabled" to false, "video_enabled" to false),
          )
      } catch (e: Exception) {
        shortToast("Failed to update audio availability: ${e.message}")
        Timber.e(e)
      }
    }
  }

  fun updateAudioAvailability(
    isAvailable: Boolean,
    hostId: String,
    callback: ((isAvailable: Boolean) -> Unit)? = null,
  ) {
    debouncerAudio.publish {
      scope.launch {
        try {
          val result =
            databases.updateDocument(
              databaseId = BytemaskConfig.databaseID,
              collectionId = BytemaskConfig.hostsCollectionID,
              documentId = hostId,
              data = mapOf("audio_enabled" to isAvailable),
            )

          callback?.invoke(result.data["audio_enabled"] as Boolean)
          AnalyticsWrapper.toggleAudio((result.data["audio_enabled"] as Boolean))

          if (isAvailable) {
            databases.updateDocument(
              databaseId = BytemaskConfig.databaseID,
              collectionId = BytemaskConfig.hostsCollectionID,
              documentId = hostId,
              data = mapOf("times_did_not_pick" to 0),
            )
          }
        } catch (e: Exception) {
          shortToast("Failed to update audio availability: ${e.message}")
          Timber.e(e)
        }
      }
    }
  }

  fun updateVideoAvailability(
    isAvailable: Boolean,
    hostId: String,
    callback: ((isAvailable: Boolean) -> Unit)? = null,
  ) {
    debouncerVideo.publish {
      scope.launch {
        try {
          val result =
            databases.updateDocument(
              databaseId = BytemaskConfig.databaseID,
              collectionId = BytemaskConfig.hostsCollectionID,
              documentId = hostId,
              data = mapOf("video_enabled" to isAvailable),
            )

          callback?.invoke(result.data["video_enabled"] as Boolean)
          AnalyticsWrapper.toggleVideo((result.data["video_enabled"] as Boolean))

          if (isAvailable) {
            databases.updateDocument(
              databaseId = BytemaskConfig.databaseID,
              collectionId = BytemaskConfig.hostsCollectionID,
              documentId = hostId,
              data = mapOf("times_did_not_pick" to 0),
            )
          }
        } catch (e: Exception) {
          shortToast("Failed to update video availability: ${e.message}")
          Timber.e(e)
        }
      }
    }
  }

  fun updateNotificationAvailability(
    notificationsEnabled: Boolean,
    hostId: String
  ) {
    debouncerVideo.publish {
      scope.launch {
        try {
            databases.updateDocument(
              databaseId = BytemaskConfig.databaseID,
              collectionId = BytemaskConfig.hostsCollectionID,
              documentId = hostId,
              data = mapOf("notification_enabled" to notificationsEnabled),
            )
        } catch (e: Exception) {
          Timber.e(e)
        }
      }
    }
  }

  fun updateAudioPermissionAvailability(
    isAudioPermissionEnabled: Boolean,
    hostId: String
  ) {
      scope.launch {
        try {
          databases.updateDocument(
            databaseId = BytemaskConfig.databaseID,
            collectionId = BytemaskConfig.hostsCollectionID,
            documentId = hostId,
            data = mapOf("audio_permission_enabled" to isAudioPermissionEnabled),
          )
        } catch (e: Exception) {
          Timber.e(e)
        }
      }
  }


  fun updateUserAppVersion(
    userId: String
  ) {
    scope.launch {
      try {
        databases.updateDocument(
          databaseId = BytemaskConfig.databaseID,
          collectionId = BytemaskConfig.usersCollectionID,
          documentId = userId,
          data = mapOf("app_version" to "${BuildConfig.VERSION_CODE}"),
        )
      } catch (e: Exception) {
        Timber.e(e)
      }
    }
  }

  fun updateAppVersion(
    hostId: String
  ) {
    scope.launch {
      try {
        databases.updateDocument(
          databaseId = BytemaskConfig.databaseID,
          collectionId = BytemaskConfig.hostsCollectionID,
          documentId = hostId,
          data = mapOf("app_version" to "${BuildConfig.VERSION_CODE}"),
        )
      } catch (e: Exception) {
        Timber.e(e)
      }
    }
  }

  fun updateVideoPermissionAvailability(
    isVideoPermissionEnabled: Boolean,
    hostId: String
  ) {
      scope.launch {
        try {
          databases.updateDocument(
            databaseId = BytemaskConfig.databaseID,
            collectionId = BytemaskConfig.hostsCollectionID,
            documentId = hostId,
            data = mapOf("video_permission_enabled" to isVideoPermissionEnabled),
          )
        } catch (e: Exception) {
          Timber.e(e)
        }
      }
  }

  fun updateUserData(callType: String, userId: String, callback: (coinsSpent: Int) -> Unit) {
    scope.launch {
      try {
        val currentUser = retryWithLinearBackoff {
          databases.listDocuments(
            databaseId = BytemaskConfig.databaseID,
            collectionId = BytemaskConfig.usersCollectionID,
            queries = listOf(Query.equal("id", userId)),
          )
        }

        val appwriteUser = currentUser.documents.firstOrNull()?.data?.toJson()
        val user = Gson().fromJson(appwriteUser, UserManager.User::class.java)

        val currentBalance = user.balance
        val diff = if (callType == "audio") Storage.getAudioPrice() else Storage.getVideoPrice()
        val updatedBalance = abs(currentBalance - diff)

        val currentCoinsSpent = user.coinsSpent
        val coinsSpent = if (callType == "audio") Storage.getAudioPrice() else Storage.getVideoPrice()

        retryWithLinearBackoff {
          databases.updateDocument(
            databaseId = BytemaskConfig.databaseID,
            collectionId = BytemaskConfig.usersCollectionID,
            documentId = userId,
            data = mapOf("balance" to updatedBalance, "coins_spent" to (coinsSpent + currentCoinsSpent)),
          )
          Timber.i("Updated user balance: $updatedBalance")
          callback(coinsSpent)
        }
      } catch (exception: Exception) {
        Timber.e("Exception updating user data: ${exception.message}")
        CallLogsSender.sendCriticalError("v${BuildConfig.VERSION_CODE} || Exception during updateUserData", "${exception.message}")
      }
    }
  }

  fun updateHostData(callType: String, hostId: String, callTime: Long, roomId: String, lastHostAmount: Int, callback: (Int) -> Unit) {
    scope.launch {
      try {
        val currentUser = retryWithLinearBackoff {
          databases.listDocuments(
            databaseId = BytemaskConfig.databaseID,
            collectionId = BytemaskConfig.hostsCollectionID,
            queries = listOf(Query.equal("id", hostId)),
          )
        }

        val appwriteUser = currentUser.documents.firstOrNull()?.data?.toJson()
        val host = Gson().fromJson(appwriteUser, UserManager.Host::class.java)

        val price = if (callType == "audio") host.audioPrice else host.videoPrice
        val updatedBalance = host.balance + price
        val totalEarnings = host.totalEarnings + price
        val totalTalkTime = host.totalTalkTime + callTime

        val lastHostAmountToCredit =
          if (callType == "audio") {
            val result = lastHostAmount + host.audioPrice.toInt()
            callback(result)
            result
          } else {
            val result = lastHostAmount + host.videoPrice.toInt()
            callback(result)
            result
          }

        retryWithLinearBackoff {
          databases.updateDocument(
            databaseId = BytemaskConfig.databaseID,
            collectionId = BytemaskConfig.bookingsCollectionID,
            documentId = roomId,
            data = mapOf("host_amount" to lastHostAmountToCredit),
          )
          Timber.i("Updated booking host amount: $lastHostAmountToCredit")
        }

        retryWithLinearBackoff {
          databases.updateDocument(
            databaseId = BytemaskConfig.databaseID,
            collectionId = BytemaskConfig.hostsCollectionID,
            documentId = hostId,
            data = mapOf(
              "balance" to updatedBalance,
              "total_earnings" to totalEarnings,
              "total_talk_time" to totalTalkTime
            ),
          )
          Timber.i("""
            Updated host balance: $updatedBalance
            Updated host total earnings: $totalEarnings
            Updated host total talk time: $totalTalkTime
          """.trimIndent())
        }
      } catch (e: Exception) {
        FirebaseCrashlytics.getInstance().log("""
          
          Host ID: $hostId
          Room ID: $roomId
          
        """.trimIndent())
        FirebaseCrashlytics.getInstance().recordException(IllegalStateException("Exception during crediting host: ${e.message}"))
        CallLogsSender.sendCriticalError("v${BuildConfig.VERSION_CODE} || Exception during updateHostData", "${e.message}")
      }
    }
  }

  private suspend fun <T> retryWithLinearBackoff(
    maxRetries: Int = 5,
    baseDelay: Long = 3_000L, // 3 seconds
    block: suspend () -> T
  ): T {
    repeat(maxRetries - 1) { attempt ->
      try {
        return block()
      } catch (e: Exception) {
        // Log the exception and delay before retrying
        val delayMs = baseDelay * (attempt + 1)
        Timber.w("Attempt ${attempt + 1} failed: ${e.message}. Retrying in ${delayMs}ms")
        delay(delayMs)
      }
    }
    // Last attempt (no delay before)
    return block()
  }

  fun getPayoutConfig(callback: ((isEnabled: Boolean, amount: Long, maxAmount: Long) -> Unit)? = null) {
    val firestore = Firebase.firestore
    val payout = firestore.collection("payout").document("config")
    payout
      .get()
      .addOnSuccessListener { document ->
        document?.data?.let { callback?.invoke(it["enabled"] as Boolean, it["minAmount"] as Long, it["maxAmount"] as Long) }
      }
      .addOnFailureListener { Timber.e("Error fetching min payout amount: $it") }
  }
}
