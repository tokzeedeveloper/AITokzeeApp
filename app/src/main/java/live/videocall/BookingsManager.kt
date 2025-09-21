package live.videocall

import com.google.gson.Gson
import io.appwrite.Query
import io.appwrite.extensions.toJson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import live.videocall.BestieApp.Companion.databases
import live.videocall.chat.BytemaskConfig
import timber.log.Timber

object BookingsManager {

  private val scope = CoroutineScope(SupervisorJob())

  fun startBooking(
    userId: String,
    hostId: String,
    roomId: String,
    callType: String,
    userName: String,
    status: String,
    source: String,
    hostName: String
  ) {
    scope.launch {
      try {
        databases.createDocument(
          BytemaskConfig.databaseID,
          BytemaskConfig.bookingsCollectionID,
          roomId,
          mapOf(
            "id" to roomId,
            "user_id" to userId,
            "host_id" to hostId,
            "call_type" to callType,
            "user_name" to userName,
            "status" to status,
            "source" to source,
            "host_name" to hostName
          ),
        )
      } catch (exception: Exception) {
        Timber.e(exception)
      }
    }
  }

  fun updateBooking(roomId: String, status: String, hasHostJoined: Boolean) {
    scope.launch {
      try {
        databases.updateDocument(
          BytemaskConfig.databaseID,
          BytemaskConfig.bookingsCollectionID,
          roomId,
          mapOf("id" to roomId, "status" to status, "host_joined" to hasHostJoined),
        )
      } catch (exception: Exception) {
        Timber.e(exception)
      }
    }
  }

  fun updateDidNotPickNumber(hostId: String) {
    scope.launch {
      try {
        databases.updateDocument(
          BytemaskConfig.databaseID,
          BytemaskConfig.hostsCollectionID,
          hostId,
          mapOf("times_did_not_pick" to 0),
        )
      } catch (exception: Exception) {
        Timber.e(exception)
      }
    }
  }

  fun patchDidNotPickNumber(hostId: String) {
    scope.launch {
      try {
        val currentUser =
          databases.listDocuments(
            databaseId = BytemaskConfig.databaseID,
            collectionId = BytemaskConfig.hostsCollectionID,
            queries = listOf(Query.equal("id", hostId)),
          )

        val appwriteUser = currentUser.documents.firstOrNull()?.data?.toJson()
        val host = Gson().fromJson(appwriteUser, UserManager.Host::class.java)
        Timber.i("Current host did not pick number is: ${host.timesDidNotPick} out of ${Storage.getDidNotPickFrequency()}")
        if (host.timesDidNotPick >= Storage.getDidNotPickFrequency()) {
          HostManager.disableAudioVideoAvailability(hostId)
        } else {
          val newCount = host.timesDidNotPick + 1
          Timber.i("Host did not pick new count is: $newCount")
          databases.updateDocument(
            BytemaskConfig.databaseID,
            BytemaskConfig.hostsCollectionID,
            hostId,
            mapOf("times_did_not_pick" to newCount),
          )
        }
      } catch (exception: Exception) {
        Timber.e(exception)
      }
    }
  }

  fun updateBooking(roomId: String, status: String, duration: String? = null) {
    scope.launch {
      try {
        databases.updateDocument(
          BytemaskConfig.databaseID,
          BytemaskConfig.bookingsCollectionID,
          roomId,
          mapOf("id" to roomId, "status" to status, "duration" to duration),
        )
      } catch (exception: Exception) {
        Timber.e(exception)
      }
    }
  }
}
