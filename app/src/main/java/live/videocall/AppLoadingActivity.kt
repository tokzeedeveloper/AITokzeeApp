package live.videocall

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.google.firebase.crashlytics.ktx.crashlytics
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import live.videocall.BestieApp.Companion.remoteConfig
import live.videocall.chat.R

class AppLoadingActivity : AppCompatActivity() {

  private val timeout = 3000L
  private val throttler = Throttler(timeout)

  companion object {
    fun start(context: Context) {
      val intent = Intent(context, AppLoadingActivity::class.java)
      context.startActivity(intent)
    }
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    installSplashScreen()
    initRemoteConfig()
    enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
    setContentView(R.layout.activity_loading)
  }

  private fun initRemoteConfig() {
    lifecycleScope.launch {
      remoteConfig.init { isSuccess ->
        if (isSuccess && !isFinishing) {
          navigateToIntroActivity()
          return@init
        }
      }
      delay(3000)
      navigateToIntroActivity()
    }
  }

  private fun navigateToIntroActivity() {
    throttler.publish {
      val sessionId = Storage.getSessionId()
      if (sessionId.isEmpty()) {
        IntroActivity.start(this@AppLoadingActivity)
        finish()
        return@publish
      }

      if (Storage.getUserId().isNotEmpty()) {
        Firebase.crashlytics.setUserId(Storage.getUserId())
      }

      val language = Storage.getSelectedLanguage()
      val isHost = Storage.isHost()
      val verifyingHost = Storage.isVerifyingHost()

      if (verifyingHost) {
        HostVerifyActivity.start(this@AppLoadingActivity)
        finish()
        return@publish
      }

      if (isHost) {
        HostDashboard.start(this@AppLoadingActivity)
        finish()
        return@publish
      }

      if (language.isEmpty()) {
        GenderActivity.start(this@AppLoadingActivity)
      } else {
        Dashboard.start(this@AppLoadingActivity)
      }

      finish()
      return@publish
    }
  }
}
