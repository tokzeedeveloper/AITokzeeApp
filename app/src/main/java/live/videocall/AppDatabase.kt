package live.videocall

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [RecentCallsManager.RecentCall::class], version = 3)
abstract class AppDatabase : RoomDatabase() {
  abstract fun recentCallDao(): RecentCallDao
}
