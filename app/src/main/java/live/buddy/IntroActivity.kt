package live.buddy

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.widget.FrameLayout
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.permissionx.guolindev.PermissionX
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import live.buddycall.chat.BuildConfig
import live.buddycall.chat.R
import timber.log.Timber

class IntroActivity : AppCompatActivity() {

  private lateinit var frameLayout: FrameLayout
  private var introStandardView: IntroStandardView? = null

  private val throttler = Throttler(1000)

  companion object {
    fun start(context: android.content.Context) {
      val intent = Intent(context, IntroActivity::class.java)
      context.startActivity(intent)
    }
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
    setContentView(R.layout.activity_intro)
    WindowCompat.setDecorFitsSystemWindows(window, false)

    initUI()
    initLayout()
    initNotificationPermission()
  }

  private fun initNotificationPermission() {
    lifecycleScope.launch {
      delay(2500)
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        PermissionX.init(this@IntroActivity)
          .permissions(android.Manifest.permission.POST_NOTIFICATIONS)
          .request { allGranted, _, _ ->
            if (!allGranted) {
              Timber.e("Notification permission denied")
              AnalyticsUserPropertiesWrapper.isNotificationPermissionEnabled(false)
            } else {
              AnalyticsUserPropertiesWrapper.isNotificationPermissionEnabled(true)
            }
          }
      }
    }
  }

  private fun initLayout() {
    frameLayout.addView(introStandardView)
  }

  private fun initUI() {
    frameLayout = findViewById(R.id.frameLayout)
    introStandardView = IntroStandardView(this) { navigateToLogin() }
  }

  private fun navigateToLogin() {
//    if (!BuildConfig.DEBUG && isADBEnabled()) {
//      return
//    }

    throttler.publish {
      LoginActivity.start(this)
      finish()
    }
  }
}
