package live.videocall

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface RecentCallDao {

  @Insert suspend fun insertRecentCall(call: RecentCallsManager.RecentCall)

  @Query("SELECT * FROM recent_calls ORDER BY timestamp DESC LIMIT 5")
  suspend fun getAllRecentCalls(): List<RecentCallsManager.RecentCall>

  @Query("DELETE FROM recent_calls WHERE callID = :callID")
  suspend fun deleteRecentCall(callID: String)
}
