package live.videocall

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.net.toUri
import androidx.core.view.WindowCompat

import live.videocall.chat.R

class ForceUpgradeActivity : AppCompatActivity() {

  companion object {
    fun start(context: Context) {
      val intent = Intent(context, ForceUpgradeActivity::class.java)
      context.startActivity(intent)
    }
  }

  override fun onBackPressed() {}

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
    setContentView(R.layout.activity_force_upgrade)
    WindowCompat.setDecorFitsSystemWindows(window, false)

    findViewById<ButtonLoading>(R.id.btnUpgrade).setOnClickListener {
      openAppInPlayStore(this)
    }
  }

  private fun openAppInPlayStore(context: Context) {
    val appPackageName = context.packageName // Gets the package name of the current app
    try {
      // Try opening the Play Store app
      context.startActivity(
        Intent(Intent.ACTION_VIEW, "market://details?id=$appPackageName".toUri())
      )
    } catch (e: ActivityNotFoundException) {
      // If Play Store app is not available, open Play Store in a web browser
      context.startActivity(
        Intent(
          Intent.ACTION_VIEW,
          "https://play.google.com/store/apps/details?id=$appPackageName".toUri(),
        )
      )
    }
  }
}
