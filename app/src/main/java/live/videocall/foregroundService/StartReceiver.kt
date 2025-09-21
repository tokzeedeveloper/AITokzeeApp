package live.videocall.foregroundService

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import live.videocall.isServiceRunning

class StartReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    when (intent.action) {
      Intent.ACTION_BOOT_COMPLETED -> {
        if (isServiceRunning(context, EndlessService::class.java)) {
          Intent(context, EndlessService::class.java).also {
            it.action = Actions.START.name
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
              context.startForegroundService(it)
              return
            }
            context.startService(it)
          }
        }
      }
      "STOP_SERVICE" -> {
        Intent(context, EndlessService::class.java).also {
          it.action = Actions.STOP.name
          context.stopService(it)
        }
      }
    }
  }
}
