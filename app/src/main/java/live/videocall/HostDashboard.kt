package live.videocall

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.res.ResourcesCompat
import androidx.core.text.HtmlCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.permissionx.guolindev.PermissionX
import com.tencent.mmkv.MMKV
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import live.videocall.Storage.HOST_UPI
import live.videocall.chat.R
import live.videocall.foregroundService.Actions
import live.videocall.foregroundService.EndlessService
import live.videocall.foregroundService.log
import com.google.android.material.materialswitch.MaterialSwitch
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import timber.log.Timber
import www.sanju.motiontoast.MotionToast
import www.sanju.motiontoast.MotionToastStyle

class HostDashboard : AppCompatActivity() {

  lateinit var tvName: TextView
  lateinit var availableSwitchAudio: MaterialSwitch
  lateinit var availableSwitchVideo: MaterialSwitch
  lateinit var tvTotalTalkTimeInSec: TextView
  //lateinit var availableSwitchTextAudio: TextView
  //lateinit var availableSwitchTextVideo: TextView
  lateinit var tvAvailabilityHintAudio: TextView
  lateinit var tvAvailabilityHintVideo: TextView
  lateinit var tvWallet: TextView
  lateinit var tvPayout: TextView
  lateinit var hostLayout: LinearLayout
  lateinit var callHistoryLayout: RelativeLayout
  lateinit var payoutsLayout: RelativeLayout
  lateinit var notificationsLayout: RelativeLayout
  lateinit var mediaPermissionLayout: ConstraintLayout
  lateinit var progressBar: ProgressBar
  private var btnEnableNotifications: ButtonLoading? = null
  private var btnEnablePermissions: ButtonLoading? = null

  private var hostBalance = 0
  private var hostUpiID: String = ""

  sealed class HostDashboardEvent {
    data object HostOfflineFromNotification : HostDashboardEvent()

    data object DisableService : HostDashboardEvent()
    data class OnNewCall(val callId: String) : HostDashboardEvent()
    data object PayoutSuccess : HostDashboardEvent()
  }

  override fun onDestroy() {
    super.onDestroy()
    btnEnableNotifications?.cleanUp()
    btnEnableNotifications?.clearAnimation()
    btnEnableNotifications = null

    btnEnablePermissions?.cleanUp()
    btnEnablePermissions?.clearAnimation()
    btnEnablePermissions = null
  }

  companion object {
    var audioPrice: String? = null
    var videoPrice: String? = null

    fun start(context: Context) {
      val intent = Intent(context, HostDashboard::class.java)
      context.startActivity(intent)
    }
  }

  @SuppressLint("SetTextI18n")
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
    setContentView(R.layout.activity_host_dashboard)
    WindowCompat.setDecorFitsSystemWindows(window, true)
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

    tvName = findViewById(R.id.tvName)
    availableSwitchAudio = findViewById(R.id.availableSwitchAudio)
    availableSwitchVideo = findViewById(R.id.availableSwitchVideo)
    tvTotalTalkTimeInSec = findViewById(R.id.tvTotalTalkTimeInSec)
    tvAvailabilityHintAudio = findViewById(R.id.tvAvailabilityHintAudio)
    tvAvailabilityHintVideo = findViewById(R.id.tvAvailabilityHintVideo)
    //availableSwitchTextAudio = findViewById(R.id.availableSwitchTextAudio)
    //availableSwitchTextVideo = findViewById(R.id.availableSwitchTextVideo)
    callHistoryLayout = findViewById(R.id.callHistoryLayout)
    payoutsLayout = findViewById(R.id.payoutsLayout)
    tvWallet = findViewById(R.id.tvWallet)
    tvPayout = findViewById(R.id.tvPayouts)
    progressBar = findViewById(R.id.progressBar)
    hostLayout = findViewById(R.id.hostLayout)
    notificationsLayout = findViewById(R.id.notificationsLayout)
    mediaPermissionLayout = findViewById(R.id.mediaPermissionLayout)

    btnEnableNotifications = findViewById<ButtonLoading>(R.id.btnEnableNotifications)
    btnEnableNotifications?.setOnClickListener {
      PermissionX.init(this)
        .permissions(Manifest.permission.POST_NOTIFICATIONS)
        .onForwardToSettings { scope, deniedList ->
          scope.showForwardToSettingsDialog(
            deniedList,
            "Please allow notifications permission from app settings to continue",
            "Enable Notifications",
            "Cancel",
          )
        }
        .request { allGranted, grantedList, deniedList ->
          if (allGranted) {
            HostManager.updateNotificationAvailability(true, Storage.getUserId())
          } else {
            mediaPermissionLayout.gone()
            notificationsLayout.visible()
          }
        }
    }

    btnEnablePermissions = findViewById<ButtonLoading>(R.id.btnEnablePermissions)
    btnEnablePermissions?.setOnClickListener {
      PermissionX.init(this)
        .permissions(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)
        .onForwardToSettings { scope, deniedList ->
          scope.showForwardToSettingsDialog(
            deniedList,
            "Please grant microphone and camera permission from app settings to continue",
            "Enable Microphone and Camera",
            "Cancel",
          )
        }
        .request { allGranted, grantedList, deniedList ->
          if (allGranted) {
            checkAndRecordPermissions()
            shortToast("Microphone and camera permission granted")
          } else {
            notificationsLayout.gone()
            mediaPermissionLayout.visible()
          }
        }
    }

    callHistoryLayout.setOnClickListener { PastBookingsActivity.start(this) }
    payoutsLayout.setOnClickListener {
      PayoutsActivity.start(this, hostBalance, hostUpiID)
    }

    availableSwitchAudio.setOnCheckedChangeListener { _, isChecked ->
      if (isChecked) {
        HostManager.updateAudioAvailability(true, Storage.getUserId()) { isAvailable ->
          updateAudioAvailability(isAvailable)
        }
      } else {
        HostManager.updateAudioAvailability(false, Storage.getUserId()) { isAvailable ->
          updateAudioAvailability(isAvailable)
        }
      }
    }
    availableSwitchVideo.setOnCheckedChangeListener { _, isChecked ->
      if (isChecked) {
        HostManager.updateVideoAvailability(true, Storage.getUserId()) { isAvailable ->
          updateVideoAvailability(isAvailable)
        }
      } else {
        HostManager.updateVideoAvailability(false, Storage.getUserId()) { isAvailable ->
          updateVideoAvailability(isAvailable)
        }
      }
    }

    AnalyticsUserPropertiesWrapper.isHost(true)
    checkForPermissions()
  }

  private fun startForegroundService() {
    if (isServiceRunning(this, EndlessService::class.java)) return
    actionOnService(Actions.START)
  }

  private fun actionOnService(action: Actions) {
    if (!isServiceRunning(this, EndlessService::class.java) && action == Actions.STOP) return
    Intent(this, EndlessService::class.java).also {
      it.action = action.name
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        log("Starting the service in >=26 Mode")
        startForegroundService(it)
        return
      }
      log("Starting the service in < 26 Mode")
      startService(it)
    }
  }

  override fun onStart() {
    super.onStart()
    EventBus.getDefault().register(this)
  }

  override fun onStop() {
    EventBus.getDefault().unregister(this)
    super.onStop()
  }

  @Subscribe(threadMode = ThreadMode.MAIN)
  fun onEvent(event: HostDashboardEvent) {
    when (event) {
      is HostDashboardEvent.HostOfflineFromNotification -> {
        availableSwitchAudio.isChecked = false
        availableSwitchVideo.isChecked = false
      }
      else -> {
        log("Unknown event received: $event")
      }
    }
  }

  @Subscribe(threadMode = ThreadMode.MAIN, sticky = true)
  fun onPayoutEvent(event: HostDashboardEvent) {
    when (event) {
      is HostDashboardEvent.PayoutSuccess -> {
        MotionToast.createColorToast(this@HostDashboard,
          "Successful Withdrawal",
          "Processing the request.",
          MotionToastStyle.SUCCESS,
          MotionToast.GRAVITY_BOTTOM,
          50_00000,
          ResourcesCompat.getFont(this@HostDashboard, R.font.exo_2_bold))
        EventBus.getDefault().removeStickyEvent(event)
      }
      else -> {
        log("Unknown event received: $event")
      }
    }
  }

  private fun checkAndRecordPermissions() {
    val hasMicrophonePermission =
      PermissionX.isGranted(this, Manifest.permission.RECORD_AUDIO)
    val hasCameraPermission = PermissionX.isGranted(this, Manifest.permission.CAMERA)
    val hasNotificationPermission =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        PermissionX.isGranted(this, Manifest.permission.POST_NOTIFICATIONS)
      } else {
        true
      }

    HostManager.updateAppVersion(Storage.getUserId())
    HostManager.updateNotificationAvailability(hasNotificationPermission, Storage.getUserId())
    HostManager.updateAudioPermissionAvailability(hasMicrophonePermission, Storage.getUserId())
    HostManager.updateVideoPermissionAvailability(hasCameraPermission, Storage.getUserId())

    AnalyticsUserPropertiesWrapper.isAudioPermissionEnabled(hasMicrophonePermission)
    AnalyticsUserPropertiesWrapper.isVideoPermissionEnabled(hasCameraPermission)
    AnalyticsUserPropertiesWrapper.isNotificationPermissionEnabled(hasNotificationPermission)
  }

  override fun onResume() {
    super.onResume()
    checkForceUpgrade()
    fetchHost()
    checkAndRecordPermissions()
    lifecycleScope.launch {
      delay(1000)
      HostManager.updateHostAvailability(HostManager.HostAvailabilityStatus.AVAILABLE) {}
    }


    val hasMicrophonePermission =
      PermissionX.isGranted(this, Manifest.permission.RECORD_AUDIO)
    val hasCameraPermission = PermissionX.isGranted(this, Manifest.permission.CAMERA)
    val hasNotificationPermission =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        PermissionX.isGranted(this, Manifest.permission.POST_NOTIFICATIONS)
      } else {
        true
      }

    if (!hasCameraPermission || !hasMicrophonePermission) {
      mediaPermissionLayout.visible()
      notificationsLayout.gone()
    } else if (!hasNotificationPermission) {
      mediaPermissionLayout.gone()
      notificationsLayout.visible()
    } else {
      mediaPermissionLayout.gone()
      notificationsLayout.gone()
    }

  }

  private fun checkForceUpgrade() {
    if (Storage.hasToForceUpgradeForHost()) {
      ForceUpgradeActivity.start(this)
    }
  }

  private fun checkForPermissions() {
    val hasMicrophonePermission =
      PermissionX.isGranted(this, Manifest.permission.RECORD_AUDIO)
    val hasCameraPermission = PermissionX.isGranted(this, Manifest.permission.CAMERA)
    val hasNotificationPermission =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        PermissionX.isGranted(this, Manifest.permission.POST_NOTIFICATIONS)
      } else {
        true
      }
    when {
      !hasNotificationPermission -> {
        PermissionX.init(this)
          .permissions(Manifest.permission.POST_NOTIFICATIONS)
          .onForwardToSettings { scope, deniedList ->
            scope.showForwardToSettingsDialog(
              deniedList,
              "Please allow notifications permission from app settings to continue",
              "Enable Notifications",
              "Cancel",
            )
          }
          .request { allGranted, grantedList, deniedList ->
            if (allGranted) {
              HostManager.updateNotificationAvailability(true, Storage.getUserId())
            } else {
              mediaPermissionLayout.gone()
              notificationsLayout.visible()
            }
          }
      }
      !hasMicrophonePermission && !hasCameraPermission -> {
        PermissionX.init(this)
          .permissions(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)
          .onForwardToSettings { scope, deniedList ->
            scope.showForwardToSettingsDialog(
              deniedList,
              "Please grant microphone and camera permission from app settings to continue",
              "Enable Microphone and Camera",
              "Cancel",
            )
          }
          .request { allGranted, grantedList, deniedList ->
            if (allGranted) {
              checkAndRecordPermissions()
              shortToast("Microphone and camera permission granted")
            } else {
              notificationsLayout.gone()
              mediaPermissionLayout.visible()
            }
          }
      }
      !hasMicrophonePermission && hasCameraPermission -> {
        PermissionX.init(this)
          .permissions(Manifest.permission.RECORD_AUDIO)
          .onForwardToSettings { scope, deniedList ->
            scope.showForwardToSettingsDialog(
              deniedList,
              "Please grant microphone permission from app settings to continue",
              "Enable Microphone",
              "Cancel",
            )
          }
          .request { allGranted, grantedList, deniedList ->
            if (allGranted) {
              checkAndRecordPermissions()
              shortToast("Microphone permission granted")
            } else {
              notificationsLayout.gone()
              mediaPermissionLayout.visible()
            }
          }
      }
      hasMicrophonePermission && !hasCameraPermission -> {
        PermissionX.init(this)
          .permissions(Manifest.permission.CAMERA)
          .onForwardToSettings { scope, deniedList ->
            scope.showForwardToSettingsDialog(
              deniedList,
              "Please grant camera permission from app settings to continue",
              "Enable Camera",
              "Cancel",
            )
          }
          .request { allGranted, grantedList, deniedList ->
            if (allGranted) {
              checkAndRecordPermissions()
              shortToast("Camera permission granted")
            } else {
              notificationsLayout.gone()
              mediaPermissionLayout.visible()
            }
          }
      }
    }
  }

  @SuppressLint("SetTextI18n")
  private fun fetchHost() {
    lifecycleScope.launch {
      try {
        delay(1000)

        val host = UserManager.getCurrentHost()
        Timber.i("Host fetched: $host")

        tvName.text = "Welcome, ${host.name.capitalize()}"
        hostBalance = host.balance.toInt()
        hostUpiID = host.upiId
        MMKV.defaultMMKV().encode(HOST_UPI, hostUpiID)

        updateAudioAvailability(host.audioEnabled)
        updateVideoAvailability(host.videoEnabled)

        tvTotalTalkTimeInSec.text = host.getTalkTimeInMin()
        val priceColor = String.format("#%06X", 0xFFFFFF and getColor(R.color.color_theme))
        tvAvailabilityHintAudio.text = HtmlCompat.fromHtml(
          "Audio <font color='$priceColor'>₹${host.audioPrice}/min, </font>",
          HtmlCompat.FROM_HTML_MODE_LEGACY
        )
        tvAvailabilityHintVideo.text = HtmlCompat.fromHtml(
          "Video <font color='$priceColor'>₹${host.videoPrice}/min</font>",
          HtmlCompat.FROM_HTML_MODE_LEGACY
        )

        audioPrice = host.audioPrice.toString()
        videoPrice = host.videoPrice.toString()

        tvWallet.text = host.balance.toString()
        tvPayout.text = "₹ "+host.balance.toString()

        if (host.audioEnabled || host.videoEnabled) {
          startForegroundService()
        }

        availableSwitchAudio.isChecked = host.audioEnabled
        availableSwitchVideo.isChecked = host.videoEnabled

        progressBar.gone()
        hostLayout.visible()
      } catch (e: Exception) {
        Timber.e(e)
      }
    }
  }

  private fun updateAudioAvailability(isAvailable: Boolean) {
    lifecycleScope.launch {
      if (isAvailable) {
        //availableSwitchTextAudio.text = "Online"
        availableSwitchAudio.isChecked = true
        startForegroundService()
      } else {
        //availableSwitchTextAudio.text = "Off"
        availableSwitchAudio.isChecked = false

        if (!availableSwitchAudio.isChecked && !availableSwitchVideo.isChecked) {
          EventBus.getDefault().post(HostDashboardEvent.DisableService)
        }
      }
    }
  }

  private fun updateVideoAvailability(isAvailable: Boolean) {
    lifecycleScope.launch {
      if (isAvailable) {
        //availableSwitchTextVideo.text = "Online"
        availableSwitchVideo.isChecked = true
        startForegroundService()
      } else {
        //availableSwitchTextVideo.text = "Off"
        availableSwitchVideo.isChecked = false

        if (!availableSwitchAudio.isChecked && !availableSwitchVideo.isChecked) {
          EventBus.getDefault().post(HostDashboardEvent.DisableService)
        }
      }
    }
  }
}
