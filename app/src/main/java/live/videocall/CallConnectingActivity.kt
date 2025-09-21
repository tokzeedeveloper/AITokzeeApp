package live.videocall

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.ImageView
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.airbnb.lottie.LottieAnimationView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.DecodeFormat
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.request.RequestOptions
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.gson.Gson
import com.permissionx.guolindev.PermissionX
import com.tencent.mmkv.MMKV
import io.appwrite.Query
import io.appwrite.extensions.toJson
import io.getstream.android.video.generated.models.CallEndedEvent
import io.getstream.android.video.generated.models.CallRejectedEvent
import io.getstream.android.video.generated.models.CallSettingsRequest
import io.getstream.android.video.generated.models.CustomVideoEvent
import io.getstream.android.video.generated.models.RingSettingsRequest
import io.getstream.video.android.core.Call
import io.getstream.video.android.core.StreamVideo
import io.getstream.video.android.core.model.RejectReason
import java.util.Locale
import java.util.UUID
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import live.videocall.BestieApp.Companion.databases
import live.videocall.UserManager.Host
import live.videocall.chat.BytemaskConfig
import live.videocall.chat.R
import timber.log.Timber

@SuppressLint("SetTextI18n")
class CallConnectingActivity : AppCompatActivity() {

  private val hints =
      arrayOf(
          "Please remember to be nice and report anything inappropriate.",
          "Be Kind. Treat others the way you'd like to be treated.",
          "Play it cool. Bullying & Harassment  content are strictly prohibited.",
          "Report bad users. Help create a safe environment for everyone.",
      )

  private lateinit var tvSafetyHint: TextView
  private lateinit var tvHostName: TextView
  private lateinit var ivHostImage: ImageView
  private lateinit var rootView: RelativeLayout
  private lateinit var lottieAnimationView: LottieAnimationView
  private var btnCancel: ButtonLoading? = null
  private var randomCount = 0
  private val throttler = Throttler(3000)
  private val eventThrottler = Throttler(1000)
  private var calleeID = ""

  private val ringSettings =
      RingSettingsRequest(
          autoCancelTimeoutMs = Storage.getCallTimeout(),
          incomingCallTimeoutMs = Storage.getCallTimeout(),
          missedCallTimeoutMs = Storage.getCallTimeout(),
      )

  private val callSettings = CallSettingsRequest(ring = ringSettings)
  private lateinit var client: StreamVideo

  var hasRandomCallStarted = false
  var sourceBookingId = ""
  var hosts = arrayListOf<Host>()
  private var call: Call? = null

  companion object {
    const val ARG_CALLEE_ID = "CALLEE_ID"
    const val ARG_CALLEE_NAME = "CALLEE_NAME"
    const val ARG_CALL_TYPE = "CALL_TYPE"
    const val ARG_HOST_AVATAR = "HOST_AVATAR"
    const val ARG_IS_RANDOM_CALL = "IS_RANDOM_CALL"

    fun start(
        context: Context,
        hostId: String,
        callType: String,
        hostAvatar: String,
        calleeName: String
    ) {
      val intent = Intent(context, CallConnectingActivity::class.java)
      intent.putExtra(ARG_CALLEE_ID, hostId)
      intent.putExtra(ARG_CALLEE_NAME, calleeName)
      intent.putExtra(ARG_CALL_TYPE, callType)
      intent.putExtra(ARG_HOST_AVATAR, hostAvatar)
      context.startActivity(intent)
    }

    fun startRandom(context: Context, callType: String) {
      val intent = Intent(context, CallConnectingActivity::class.java)
      intent.putExtra(ARG_CALL_TYPE, callType)
      intent.putExtra(ARG_IS_RANDOM_CALL, true)
      context.startActivity(intent)
    }
  }

  @SuppressLint("MissingSuperCall") override fun onBackPressed() {}

  override fun onDestroy() {
    super.onDestroy()
    btnCancel?.cleanUp()
    btnCancel?.clearAnimation()
    btnCancel = null
    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
  }

  private fun loadHostImage(avatarUrl: String) {
    Glide.with(this)
        .load(getHostImage(avatarUrl))
        .thumbnail(0.5f)
        .diskCacheStrategy(DiskCacheStrategy.ALL)
        .apply(
            RequestOptions()
                .override(300, 300)
                .format(DecodeFormat.PREFER_RGB_565)
                .encodeQuality(80)
                .dontAnimate()
                .skipMemoryCache(true))
        .into(ivHostImage)
  }

  private fun initRandomFlow(host: Host, callType: String) {
    if (sourceBookingId.isEmpty()) {
      sourceBookingId = "SBI-" + UUID.randomUUID().toString()
    }

    ivHostImage.visible()

    loadHostImage(host.avatar)

    tvHostName.text = "Matching with Super Bestie ${host.name.capitalize(Locale.ROOT)}"
    tvSafetyHint.text = hints[Random.nextInt(hints.size)]

    randomCount++

    lifecycleScope.launch(Dispatchers.IO) { initiateCall(callType, host.id, host.name, host.appVersion) }
  }

  private fun onRandomEndEvent() {
    shortToast("No SuperBesties available for calls, please try again later")
    lifecycleScope.launch {
      btnCancel?.setLoading(true)
      call?.reject(RejectReason.Custom("User cancelled the call"))
      call?.leave()
      delay(2000)
      AnalyticsWrapper.userCallCancelled(
          call?.id.toString(), hostId = calleeID, userId = Storage.getUserId())
      finish()
    }
  }

  private fun checkPermissionsAndInitiateCall(callback: () -> Unit) {
    val hasMicrophonePermission =
        PermissionX.isGranted(this, android.Manifest.permission.RECORD_AUDIO)
    val hasCameraPermission = PermissionX.isGranted(this, android.Manifest.permission.CAMERA)
    when {
      hasCameraPermission && hasMicrophonePermission -> {
        callback()
      }
      !hasMicrophonePermission && !hasCameraPermission -> {
        PermissionX.init(this)
            .permissions(
                android.Manifest.permission.RECORD_AUDIO, android.Manifest.permission.CAMERA)
            .onForwardToSettings { scope, deniedList ->
              scope.showForwardToSettingsDialog(
                  deniedList,
                  "Please grant microphone and camera permission from app settings to continue",
                  "Okay",
                  "Cancel",
              )
            }
            .request { allGranted, grantedList, deniedList ->
              if (allGranted) {
                callback()
              } else {
                shortToast("Microphone and camera permission is needed to initiate a call")
                finish()
              }
            }
      }
      !hasMicrophonePermission && hasCameraPermission -> {
        PermissionX.init(this)
            .permissions(android.Manifest.permission.RECORD_AUDIO)
            .onForwardToSettings { scope, deniedList ->
              scope.showForwardToSettingsDialog(
                  deniedList,
                  "Please grant microphone permission from app settings to continue",
                  "Okay",
                  "Cancel",
              )
            }
            .request { allGranted, grantedList, deniedList ->
              if (allGranted) {
                callback()
              } else {
                shortToast("Microphone permission is needed to initiate a call")
                finish()
              }
            }
      }
      hasMicrophonePermission && !hasCameraPermission -> {
        PermissionX.init(this)
            .permissions(android.Manifest.permission.CAMERA)
            .onForwardToSettings { scope, deniedList ->
              scope.showForwardToSettingsDialog(
                  deniedList,
                  "Please grant camera permission from app settings to continue",
                  "Okay",
                  "Cancel",
              )
            }
            .request { allGranted, grantedList, deniedList ->
              if (allGranted) {
                callback()
              } else {
                shortToast("Camera permission is needed to initiate a call")
                finish()
              }
            }
      }
    }
  }

  private suspend fun fetchRandomHosts(callType: String) {
    try {
      val callTypeHost =
          if (callType == "audio") {
            Query.equal("audio_enabled", true)
          } else {
            Query.equal("video_enabled", true)
          }

      val fetchedHosts =
          databases.listDocuments(
              databaseId = BytemaskConfig.databaseID,
              collectionId = BytemaskConfig.hostsCollectionID,
              queries =
                  listOf(
                      Query.equal("is_verified", true),
                      Query.equal(
                          "language", Storage.getSelectedLanguage().toLowerCase(Locale.ROOT)),
                      Query.or(listOf(callTypeHost, Query.equal("busy", true))),
                      Query.limit(Storage.getFeedSize())),
          )

      fetchedHosts.documents.forEach {
        val appwriteHost = it.data.toJson()
        val host = Gson().fromJson(appwriteHost, Host::class.java)
        hosts.add(host)
      }
      if (calleeID.isNotEmpty()) {
        hosts.removeAll { it.id == calleeID }
      }
      hasRandomCallStarted = true

      Timber.i("Fetched ${hosts.size} random hosts")
    } catch (exception: Exception) {
      Timber.e("Error fetching random hosts: ${exception.message}")
    }
  }

  @SuppressLint("SetTextI18n")
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
    setContentView(R.layout.activity_call_connecting)
    WindowCompat.setDecorFitsSystemWindows(window, false)
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

    tvSafetyHint = findViewById(R.id.tvSafetyHint)
    btnCancel = findViewById(R.id.btnCancel)
    tvSafetyHint.text = hints[Random.nextInt(hints.size)]
    rootView = findViewById(R.id.rootView)
    lottieAnimationView = findViewById(R.id.lottieAnimationView)
    ivHostImage = findViewById(R.id.ivHostImage)
    tvHostName = findViewById(R.id.tvHostName)

    calleeID = intent.getStringExtra(ARG_CALLEE_ID) ?: ""
    val callType = intent.getStringExtra(ARG_CALL_TYPE)
    val hostAvatar = intent.getStringExtra(ARG_HOST_AVATAR) ?: ""
    tvHostName.text =
        "Connecting with " + intent.getStringExtra(ARG_CALLEE_NAME)?.capitalize(Locale.ROOT)

    client = StreamVideo.instance()

    loadHostImage(hostAvatar)

    btnCancel?.setOnClickListener {
      lifecycleScope.launch {
        btnCancel?.setLoading(true)
        call?.reject(RejectReason.Custom("User cancelled the call"))
        call?.leave()
        delay(2000)
        AnalyticsWrapper.userCallCancelled(
            call?.id.toString(), hostId = calleeID, userId = Storage.getUserId())
        finish()
      }
    }

    if (intent.getBooleanExtra(ARG_IS_RANDOM_CALL, false)) {
      lifecycleScope.launch {
        tvHostName.text = "Matching with Super Bestie"
        fetchRandomHosts(callType ?: "audio")
        checkPermissionsAndInitiateCall {
          lifecycleScope.launch {
            checkAndRecordPermissions()
            rootView.visible()
            startRandomFlow(callType ?: "audio")
          }
        }
      }
      return
    }

    if (callType == "audio") {
      FirebaseCrashlytics.getInstance().log("initiating normal audio call")
      checkPermissionsAndInitiateCall {
        lifecycleScope.launch(Dispatchers.IO) {
          checkAndRecordPermissions()
          withContext(Dispatchers.Main.immediate) { rootView.visible() }

          val currentUser =
              databases.listDocuments(
                  databaseId = BytemaskConfig.databaseID,
                  collectionId = BytemaskConfig.hostsCollectionID,
                  queries = listOf(Query.equal("id", calleeID)),
              )

          val appwriteUser = currentUser.documents.firstOrNull()?.data?.toJson()
          val host = Gson().fromJson(appwriteUser, UserManager.Host::class.java)
          if (host.audioEnabled && !host.busy) {
            initiateCall("audio", calleeID, intent.getStringExtra(ARG_CALLEE_NAME).toString(), host.appVersion)
          } else {
            startRandomFlow("audio")
          }
        }
      }
    } else if (callType == "video") {
      FirebaseCrashlytics.getInstance().log("initiating normal video call")

      checkPermissionsAndInitiateCall {
        lifecycleScope.launch(Dispatchers.IO) {
          checkAndRecordPermissions()

          withContext(Dispatchers.Main.immediate) { rootView.visible() }

          val currentUser =
              databases.listDocuments(
                  databaseId = BytemaskConfig.databaseID,
                  collectionId = BytemaskConfig.hostsCollectionID,
                  queries = listOf(Query.equal("id", calleeID)),
              )

          val appwriteUser = currentUser.documents.firstOrNull()?.data?.toJson()
          val host = Gson().fromJson(appwriteUser, UserManager.Host::class.java)
          if (host.videoEnabled && !host.busy) {
            initiateCall("video", calleeID, intent.getStringExtra(ARG_CALLEE_NAME).toString(), host.appVersion)
          } else {
            startRandomFlow("video")
          }
        }
      }
    }
  }

  private fun checkAndRecordPermissions() {
    val hasMicrophonePermission =
        PermissionX.isGranted(this, android.Manifest.permission.RECORD_AUDIO)
    val hasCameraPermission = PermissionX.isGranted(this, android.Manifest.permission.CAMERA)
    val hasNotificationPermission =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          PermissionX.isGranted(this, android.Manifest.permission.POST_NOTIFICATIONS)
        } else {
          true
        }

    AnalyticsUserPropertiesWrapper.isAudioPermissionEnabled(hasMicrophonePermission)
    AnalyticsUserPropertiesWrapper.isVideoPermissionEnabled(hasCameraPermission)
    AnalyticsUserPropertiesWrapper.isNotificationPermissionEnabled(hasNotificationPermission)
  }

  suspend fun initiateCall(type: String, calleeID: String, hostName: String, appVersionHost: String) {
    val isAudioCall = type == "audio"
    val roomId = UUID.randomUUID().toString()
    call = client.call("default", roomId)

    val userName = MMKV.defaultMMKV().decodeString(Storage.USER_NAME) ?: ""
    val currentUserId = Storage.getUserId()

    hosts.removeAll { it.id == calleeID }

    val callResult =
        call?.create(
            memberIds = listOf(currentUserId, calleeID),
            custom =
                mapOf(
                    "user_name" to userName,
                    "host_name" to hostName,
                    "call_duration" to
                        Storage.getMaxCallDuration(if (isAudioCall) "audio" else "video"),
                    "audio_call" to isAudioCall,
                    "host_id" to calleeID,
                    "user_id" to currentUserId,
                    "host_app_version" to appVersionHost,
                    "source_booking_id" to sourceBookingId,
                    "is_from_random" to if (hasRandomCallStarted) "true" else "false",
                ),
            ring = true,
            settings = callSettings,
        )
    callResult
        ?.onSuccess {
          Timber.i("Call created: $it")
          FirebaseCrashlytics.getInstance().log("Call created successfully: $it")

          AnalyticsWrapper.callInitiated(type, calleeID, roomId, currentUserId, sourceBookingId)

          BookingsManager.startBooking(
              userId = currentUserId,
              hostId = calleeID,
              roomId = roomId,
              callType = type,
              userName = Storage.getUserName(),
              status = "created",
              source = if (hasRandomCallStarted) "random" else "feed",
              hostName = hostName,
          )
        }
        ?.onError {
          CallLogsSender.sendTelegramMessage(
              "Error in creating call",
              "Reason: ${it.message} || Caller: $currentUserId || Callee: $calleeID",
          )
          shortToast("Error creating call: ${it.message}, try again!")
          Timber.e("Error creating call: $it")
          finish()
        }

    val event =
        call?.events?.first { event ->
          event is CallEndedEvent || event is CallRejectedEvent || event is CustomVideoEvent
        }

    when (event) {
      is CustomVideoEvent -> {
        val payload = event.custom["call_started"]
        if (payload != null) {
          throttler.publish {
            CallActivity.start(this, call?.id.toString(), call?.type.toString())
            finish()
          }
        }
      }

      is CallEndedEvent,
      is CallRejectedEvent -> {
        AnalyticsWrapper.callCancelled(call?.id.toString(), sourceBookingId)
        if (event is CallRejectedEvent) {
          BookingsManager.updateBooking(
              roomId = call?.id.toString(),
              status = "call cancelled or timeout by host or user",
          )
        }

        val event = event as? CallRejectedEvent
        if (event?.reason != "User cancelled the call") {
          eventThrottler.publish {
            lifecycleScope.launch {
              BookingsManager.patchDidNotPickNumber(calleeID)
              if (!hasRandomCallStarted) {
                Timber.i("Fetching random hosts")
                fetchRandomHosts(if (isAudioCall) "audio" else "video")
              }
              startRandomFlow(if (isAudioCall) "audio" else "video")
            }
          }
        }
      }
    }
  }

  suspend fun startRandomFlow(callType: String) {
    try {
      // wait for call cleanup (3s is the default)
      delay(Storage.getRandomCallWaitTime())

      Timber.i("Starting random call for: $callType")

      if (hosts.isEmpty()) {
        Timber.i("No available hosts for random call")
        onRandomEndEvent()
        return
      }

      if (callType == "audio") {
        val randomHost = hosts.filter { it.audioEnabled }.randomOrNull()
        Timber.i("Starting random call with host: $randomHost")
        FirebaseCrashlytics.getInstance().log("Starting random audio call with host: $randomHost")

        if (randomHost == null) {
          FirebaseCrashlytics.getInstance().log("End of random call for audio")
          onRandomEndEvent()
          return
        } else {
          val currentUser =
              databases.listDocuments(
                  databaseId = BytemaskConfig.databaseID,
                  collectionId = BytemaskConfig.hostsCollectionID,
                  queries = listOf(Query.equal("id", randomHost.id)),
              )

          val appwriteUser = currentUser.documents.firstOrNull()?.data?.toJson()
          val host = Gson().fromJson(appwriteUser, UserManager.Host::class.java)
          if (host.audioEnabled && !host.busy) {
            randomHost.let {
              FirebaseCrashlytics.getInstance()
                  .log("Initializing random audio call with host: $randomHost")
              initRandomFlow(randomHost, callType)
            }
          } else {
            FirebaseCrashlytics.getInstance().log("Host audio disabled, retry random call")
            hosts.removeAll { it.id == host.id }
            startRandomFlow(callType)
          }
        }
      } else {
        val randomHost = hosts.filter { it.videoEnabled }.randomOrNull()
        Timber.i("Starting random call with host: $randomHost")
        FirebaseCrashlytics.getInstance().log("Starting random video call with host: $randomHost")

        if (randomHost == null) {
          FirebaseCrashlytics.getInstance().log("End of random call for video")
          onRandomEndEvent()
          return
        } else {
          val currentUser =
              databases.listDocuments(
                  databaseId = BytemaskConfig.databaseID,
                  collectionId = BytemaskConfig.hostsCollectionID,
                  queries = listOf(Query.equal("id", randomHost.id)),
              )

          val appwriteUser = currentUser.documents.firstOrNull()?.data?.toJson()
          val host = Gson().fromJson(appwriteUser, UserManager.Host::class.java)
          if (host.videoEnabled && !host.busy) {
            randomHost.let {
              FirebaseCrashlytics.getInstance()
                  .log("Initializing random video call with host: $randomHost")
              initRandomFlow(randomHost, callType)
            }
          } else {
            FirebaseCrashlytics.getInstance().log("Host video disabled, retry random call")
            hosts.removeAll { it.id == host.id }
            startRandomFlow(callType)
          }
        }
      }
    } catch (exception: Exception) {
      Timber.e("Error casting starting random flow: ${exception.message}")
    }
  }
}
