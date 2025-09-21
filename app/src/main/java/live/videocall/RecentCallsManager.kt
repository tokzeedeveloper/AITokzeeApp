package live.videocall

import androidx.annotation.Keep
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import live.videocall.BestieApp.Companion.bestieDatabase
import timber.log.Timber

object RecentCallsManager {

  private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

  @Entity(tableName = "recent_calls")
  data class RecentCall(
    @PrimaryKey val callID: String,
    val hostID: String,
    val userID: String,
    val hostAvatar: String,
    val timestamp: Long,
    val callType: String,
  )

  @Keep
  data class RecentCallView(
    val callID: String,
    val hostID: String,
    val userID: String,
    val callType: String,
    val hostAvatar: String,
    val timestamp: Long,
    var audioEnabled: Boolean,
    var videoEnabled: Boolean,
    var busy: Boolean,
    val hostName: String,
  ) {
    fun getTimeStamp(): String {
      val date = Date(timestamp) // Convert the timestamp to Date object
      val format =
        SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) // Set the desired format
      return format.format(date) // Return the formatted date as a string
    }
  }

  fun addToRecentCalls(recentCall: RecentCall) {
    scope.launch {
      try {
        bestieDatabase.recentCallDao().insertRecentCall(recentCall)
        Timber.i("Inserted recent call: $recentCall")
      } catch (e: Exception) {
        Timber.e(e)
      }
    }
  }
}
