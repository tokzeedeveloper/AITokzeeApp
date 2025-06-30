package live.buddy

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope

import com.google.android.material.bottomsheet.BottomSheetDialog
import io.getstream.video.android.compose.theme.VideoTheme
import io.getstream.video.android.compose.ui.components.call.CallAppBar
import io.getstream.video.android.compose.ui.components.call.activecall.CallContent
import io.getstream.video.android.compose.ui.components.call.controls.actions.LeaveCallAction
import io.getstream.video.android.compose.ui.components.call.controls.actions.ToggleCameraAction
import io.getstream.video.android.compose.ui.components.call.controls.actions.ToggleMicrophoneAction
import io.getstream.video.android.core.Call
import io.getstream.video.android.core.RealtimeConnection
import io.getstream.video.android.core.StreamVideo
import io.getstream.video.android.core.call.state.FlipCamera
import io.getstream.video.android.core.call.state.LeaveCall
import io.getstream.video.android.core.call.state.ToggleCamera
import io.getstream.video.android.core.call.state.ToggleMicrophone
import io.getstream.video.android.core.events.SFUHealthCheckEvent
import io.getstream.video.android.core.notifications.NotificationHandler
import io.getstream.video.android.model.streamCallId
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import live.buddycall.chat.BuildConfig
import live.buddycall.chat.R
import timber.log.Timber
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.VolumeUp
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.get
import com.tapadoo.alerter.Alerter
import io.getstream.android.video.generated.models.CallEndedEvent
import io.getstream.android.video.generated.models.CallSessionEndedEvent
import io.getstream.android.video.generated.models.CallSessionParticipantJoinedEvent
import io.getstream.android.video.generated.models.CustomVideoEvent
import kotlinx.coroutines.CoroutineScope
import live.buddy.Dashboard
import live.buddy.Dashboard.FeedEvents
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import org.json.JSONObject
import kotlin.text.toInt

typealias BackPressCallback = () -> Boolean

class CallActivity : AppCompatActivity() {

  private var listener: BackPressCallback? = null
  private var endCallBottomSheet: BottomSheetDialog? = null
  private var inCallRechargeBottomSheet: BottomSheetDialog? = null
  private var isCallCreateByMe = false
  private var isAudioCall = false
  private var endCallJob: Job? = null
  private var endCallTimer: Job? = null
  private var remainingTime = mutableIntStateOf(500) // Initial time in seconds
  private val timerManager = CountdownTimerManager.getInstance()
  private val timerUtility = TimerUtility()

  private var abruptCallEndBottomSheet: BottomSheetDialog? = null
  private var participantLeftBottomSheet: BottomSheetDialog? = null

  private val throttler = Throttler(5000)
  private val logRecordThrottler = Throttler(15000)
  private var isCallEndingByMe = false
  private var customEndCallReceived = false

  private var userId: String? = null
  private var hostId: String? = null
  private var userName: String? = null
  private var hostName: String? = null
  private var hostAppVersion: String? = null
  private var sourceBookingId: String? = null
  private var isFromRandom: String? = null
  private var callStartTime = 0L
  private var currentCall: Call? = null

  var lastHostAmount = 0
  var userCoinsSpent = 0

  companion object {
    const val ARG_CALL_ID = "callId"
    const val ARG_CALL_TYPE = "callType"

    fun start(context: android.content.Context, calId: String, callType: String) {
      val intent = Intent(context, CallActivity::class.java)
      intent.putExtra("callId", calId)
      intent.putExtra("callType", callType)

      intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      context.startActivity(intent)
    }
  }

  private fun setOnBackPressListener(block: BackPressCallback) {
    listener = block

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      onBackInvokedDispatcher.registerOnBackInvokedCallback(1000) {
        if (block()) {
          onBackPressedDispatcher.onBackPressed()
        }
      }
    }
  }

  @Deprecated("Deprecated in Java")
  override fun onBackPressed() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
      if (listener?.invoke() == false) {
        return
      }
    }
    super.onBackPressed()
  }

  @Subscribe(threadMode = ThreadMode.MAIN, sticky = true)
  fun subscribeToRefreshEvents(feedEvents: FeedEvents) {
    when (feedEvents) {
      is FeedEvents.RefreshFeedEvent -> {
        adjustTimer(feedEvents.coins, feedEvents.price)
      }
    }
    EventBus.getDefault().removeStickyEvent(feedEvents)
  }

  @SuppressLint("SetTextI18n")
  private fun adjustTimer(coins: Int, price: Int) {
    val audioPrice = Storage.getAudioPrice()
    val videoPrice = Storage.getVideoPrice()

    var additionalTimeInMin = 0L
    additionalTimeInMin = if (isAudioCall) {
      coins.toLong() / audioPrice
    } else {
      coins.toLong() / videoPrice
    }

    val newTimeToSet = timerManager.getRemainingTime() + (additionalTimeInMin * 60)
    lifecycleScope.launch {
      currentCall?.let {
        currentCall?.sendCustomEvent(mapOf("new_time" to newTimeToSet))
        setNewTime(newTimeToSet.toInt())
        CallLogsSender.sendInCallRechargeTimeLeftMessage(
          header = "In Call Recharge Successful for $coins coins at Rs.$price",
          subHeader = "Call Type: ${if (isAudioCall) "Audio" else "Video"}",
        )
        Alerter.create(this@CallActivity, R.layout.bottom_in_call_success)
          .enableSwipeToDismiss()
          .setDuration(5000)
          .setBackgroundColorRes(R.color.host_card_background)
          .also { alerter ->
            val tvCustomView = alerter.getLayoutContainer()?.findViewById<TextView>(R.id.offerSubHeader)
              tvCustomView?.text = "Call is extended by $additionalTimeInMin minutes"
          }
          .show()
      }
    }
  }

  private fun setNewTime(timeInSec: Int) {
    if (currentCall == null) {
      shortToast("Call not found, cannot set new time")
      return
    }
    lifecycleScope.launch {
      endCallTimer?.cancel()
      startTimer(timeInSec, currentCall!!)
      timerManager.stopTimer()
      timerManager.startTimer(timeInSec)
    }
  }

  override fun onResume() {
    super.onResume()
    if (!EventBus.getDefault().isRegistered(this)) {
      EventBus.getDefault().register(this)
    }
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
  }

  override fun onStop() {
    if (EventBus.getDefault().isRegistered(this)) {
      EventBus.getDefault().unregister(this)
    }
    super.onStop()
    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
    WindowCompat.setDecorFitsSystemWindows(window, true)

    val callId = intent.getStringExtra(ARG_CALL_ID) ?: ""
    val callType = intent.getStringExtra(ARG_CALL_TYPE) ?: ""
    val streamCallId = intent.streamCallId(NotificationHandler.INTENT_EXTRA_CALL_CID)

    lifecycleScope.launch(Dispatchers.IO) {
      val call: Call =
        if (streamCallId != null) {
          StreamVideo.instance().call(type = streamCallId.type, id = streamCallId.id)
        } else {
          StreamVideo.instance().call(type = callType, id = callId)
        }

      currentCall = call

      setOnBackPressListener {
        endCall(call)
        false
      }

      call
        .get()
        .onSuccess { currentCall ->
          val callDuration = currentCall.call.custom["call_duration"] as? Double
          isAudioCall = currentCall.call.custom["audio_call"] as? Boolean ?: false

          userId = currentCall.call.custom["user_id"] as? String ?: ""
          hostId = currentCall.call.custom["host_id"] as? String ?: ""
          userName = currentCall.call.custom["user_name"] as? String ?: ""
          hostName = currentCall.call.custom["host_name"] as? String ?: ""
          hostAppVersion = currentCall.call.custom["host_app_version"] as? String ?: ""
          sourceBookingId = currentCall.call.custom["source_booking_id"] as? String ?: ""
          isFromRandom = currentCall.call.custom["is_from_random"] as? String ?: ""
          callStartTime = System.currentTimeMillis()

          startTimer(callDuration?.toInt() ?: 0, call)
          Timber.i("Call duration: ${callDuration?.toInt()}")
          runOnUiThread { timerManager.startTimer(callDuration?.toInt() ?: 0) }

          CallLogsSender.sendTelegramMessage(
            "Call Started",
            "From Random: $isFromRandom || Room ID: ${call.id} || UserID: $userId || HostID: $hostId",
          )
        }
        .onError {
          Timber.e("Exception getting call: ${it.message}")
        }

      isCallCreateByMe = call.state.createdBy.value?.id == Storage.getUserId()

      val activeCall = StreamVideo.instance().state.activeCall.value
      if (activeCall != null) {
        if (activeCall.id != call.id) {
          Timber.d("Leave active call, ${call.cid}")
          activeCall.leave()
        }
      }

      if (!isCallCreateByMe && call.state.participantCounts.value?.total != 2) {
        call.accept()
        call.join()
        BookingsManager.updateBooking(roomId = call.id, status = "on-going", hasHostJoined = true)
        BookingsManager.updateDidNotPickNumber(hostId.toString())
        HostManager.updateHostAvailability(HostManager.HostAvailabilityStatus.BUSY) {}

        Timber.i("Joined the call")
        if (Storage.isCallRecordingEnabled()) {
          call.startRecording()
        }
      }

      if (!isAudioCall) {
        lifecycleScope.launch(Dispatchers.IO) {
          call.microphone.resume(true)
          delay(300)
          call.microphone.setEnabled(true)
          call.speaker.setEnabled(true, true)
          call.speaker.setVolume(70)
        }
      } else {
        lifecycleScope.launch(Dispatchers.IO) {
          if (isAudioCall) {
            call.camera.disable()
            delay(300)
            call.microphone.resume(true)
            delay(300)
            call.microphone.setEnabled(true)
            call.speaker.setEnabled(true, true)
            call.speaker.setVolume(70)
          }
        }
      }

      call.sendCustomEvent(mapOf("call_started" to true))
      AnalyticsWrapper.callConnected(call.id, sourceBookingId.toString())

      call.subscribe { event ->
        Timber.i("BuddyEvent: $event")

        when (event) {
          is SFUHealthCheckEvent -> {
            val totalParticipants = event.participantCount.total
            if (totalParticipants < 2) {
              if (endCallJob == null) {
                endCallJob =
                  lifecycleScope.launch {
                    Timber.i(
                      "BuddyEvent: ending call in 20s, since total participants is $totalParticipants"
                    )
                    showCallParticipantLeftBottomSheet()
                    delay(15.seconds)
                    endCall(call, false)
                  }
              }
            } else {
              endCallJob?.cancel()
            }
          }
          is CustomVideoEvent -> {
            val payload = event.custom["call_ended"]
            val newTime = event.custom["new_time"] as Double?
            if (newTime != null) {
              Timber.i("BuddyEvent: new time received: $newTime")
              setNewTime(newTime.toInt())
            }

            if (payload != null) {
              customEndCallReceived = true
              if (isCallEndingByMe) {
                Timber.i("BuddyEvent: isCallEndingByMe, not ending the call")
                return@subscribe
              }
              throttler.publish {
                lifecycleScope.launch(Dispatchers.IO) {
                  recordCallLog(call)
                  Timber.i("BuddyEvent: ending the call because the custom end call was received")
                  if (Storage.isCallRecordingEnabled()) {
                    call.stopRecording()
                  }
                  call.leave()
                  if (Storage.isHost()) {
                    Timber.i("Finishing host dashboard")
                    HostDashboard.start(this@CallActivity)
                    finishAffinity()
                  } else {
                    finish()
                  }
                }
              }
            }
          }

          is CallEndedEvent -> {
            throttler.publish {
              lifecycleScope.launch(Dispatchers.IO) {
                recordCallLog(call)
                Timber.i(
                  "BuddyEvent: ending the call because CallEndedEvent or ParticipantLeftEvent"
                )
                if (Storage.isCallRecordingEnabled()) {
                  call.stopRecording()
                }
                call.leave()
                if (Storage.isHost()) {
                  Timber.i("Finishing host dashboard")
                  HostDashboard.start(this@CallActivity)
                  finishAffinity()
                } else {
                  finish()
                }
              }
            }
          }

          is CallSessionEndedEvent -> {
            endCallJob =
              lifecycleScope.launch {
                showCallAbruptEndBottomSheet()
                delay(15.seconds)
                endCall(call, false)
              }
          }
          is CallSessionParticipantJoinedEvent -> {
            participantLeftBottomSheet?.dismiss()
            abruptCallEndBottomSheet?.dismiss()
            endCallJob?.cancel()
          }
        }
      }



      if (isCallCreateByMe) {
        initWriter(call)
      }

      runOnUiThread { timerUtility.startTimer() }
      initCallChecker(call)

      withContext(Dispatchers.Main.immediate) {
        setContent {
          Timber.i("Preparing UI")
          VideoTheme {
            val connect by call.state.connection.collectAsState()

            Box(modifier = Modifier.fillMaxSize().systemBarsPadding()) {
              if (connect == RealtimeConnection.Connected) {
                CallContent(
                  appBarContent = { call ->
                    CallAppBar(
                      call = call,
                      leadingContent = {},
                      centerContent = { CountdownTimer(hostAppVersion, isCallCreateByMe) { showBottomSheet, timeLeft ->
                          if (showBottomSheet) {
                            showInCallRechargeBottomSheet(timeLeft)
                          }
                      } },
                      trailingContent = {},
                    )
                  },
                  call = call,
                  controlsContent = { MyControlActions(call = call) },
                  enableInPictureInPicture = true,
                  onBackPressed = { endCall(call) },
                  onCallAction = { callAction ->
                    when (callAction) {
                      is FlipCamera -> call.camera.flip()
                      is ToggleCamera -> call.camera.setEnabled(callAction.isEnabled)
                      is ToggleMicrophone -> call.microphone.setEnabled(callAction.isEnabled)
                      is LeaveCall -> {
                        endCall(call)
                      }
                      else -> Unit
                    }
                  },
                )
              } else {
                Box(modifier = Modifier.fillMaxSize()) {
                  CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = VideoTheme.colors.brandPrimary,
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  fun formatEpoch(epochMillis: Long): String {
    val date = Date(epochMillis)
    val formatter = SimpleDateFormat("dd-MMM-yyyy hh:mm a", Locale.ENGLISH)
    return formatter.format(date)
  }

  private fun startTimer(totalCallTime: Int, call: Call) {
    remainingTime.intValue = totalCallTime
    endCallTimer = lifecycleScope.launch(Dispatchers.IO) {
      Timber.i("Waiting for ${totalCallTime * 1000} milli secs before ending the call")
      delay(totalCallTime.toLong() * 1000)
      if (isCallCreateByMe) {
        Timber.i("Ending the call due to time limit")
        shortToast("Call ended due to time limit, please recharge your balance")
        endCall(call, false)
      }
    }
  }

  private fun initCallChecker(call: Call) {
    lifecycleScope.launch(Dispatchers.IO) {
      try {
        while (isActive) {
          delay(15.seconds)
          val participantCount = call.state.participants.value.size
          Timber.i("Participant count: $participantCount")
          if (participantCount < 2) {
            showCallAbruptEndBottomSheet()
            delay(2.seconds)
            endCall(call, false)
          }
        }
      } catch (exception: Exception) {
        Timber.e(exception, "Error in call checker: $exception")
      }
    }
  }

  private fun initWriter(call: Call) {
    val userTimeMillis = Storage.getMinCallDurationForUser().toLong() * 1000
    val hostTimeMillis = Storage.getMinCallDurationForHost().toLong() * 1000

    lifecycleScope.launch(Dispatchers.IO) {
      delay(userTimeMillis)
      Timber.i("Updating balance after 10s")
      if (BuildConfig.DEBUG) {
        shortToast("Updating user balance")
      }
      updateUserBalance()
    }

    lifecycleScope.launch(Dispatchers.IO) {
      while (isActive) {
        delay(hostTimeMillis)
        Timber.i("Updating balance after 1min")
        if (BuildConfig.DEBUG) {
          shortToast("Updating host balance")
        }
        addBalance(call, hostTimeMillis / 1000)
      }
    }
  }

  private fun updateUserBalance() {
    val userId = Storage.getUserId()
    HostManager.updateUserData(if (isAudioCall) "audio" else "video", userId) {
      userCoinsSpent += it
    }
  }

  private fun addBalance(call: Call, callTime: Long) {
    val userId = Storage.getUserId()
    HostManager.updateHostData(if (isAudioCall) "audio" else "video",
        hostId.toString(), callTime, call.id, lastHostAmount) {
      lastHostAmount = it
    }
    HostManager.updateUserData(if (isAudioCall) "audio" else "video", userId) {
      userCoinsSpent += it
    }
  }

  fun getCurrentFormattedDate(): String {
    val dateFormat = SimpleDateFormat("d-M-yyyy", Locale.getDefault())
    return dateFormat.format(Date())
  }

  private fun endCall(call: Call, showDialog: Boolean = true) {
    Timber.i("BuddyEvent: endCall method called: $showDialog")

    if (showDialog) {
      showEndCallBottomSheet {
        throttler.publish {
          lifecycleScope.launch(Dispatchers.IO) {
            recordCallLog(call)
            CallLogsSender.sendTelegramMessage(
              "Call ended successfully through end call button",
              "Room ID: ${call.id} || Initiated by: ${Storage.getUserId()}",
            )
            if (Storage.isCallRecordingEnabled()) {
              call.stopRecording()
            }
            call.sendCustomEvent(mapOf("call_ended" to true))
            call.leave()
            if (Storage.isHost()) {
              Timber.i("Finishing host dashboard")
              HostDashboard.start(this@CallActivity)
              finishAffinity()
            } else {
              finish()
            }
          }
        }
      }
      return
    }

    throttler.publish {
      lifecycleScope.launch(Dispatchers.IO) {
        recordCallLog(call)

        CallLogsSender.sendTelegramMessage(
          "Call ended successfully through peer event",
          "Room ID: ${call.id}",
        )


        if (Storage.isCallRecordingEnabled()) {
          call.stopRecording()
        }
        call.sendCustomEvent(mapOf("call_ended" to true))
        call.leave()
        if (Storage.isHost()) {
          Timber.i("Finishing host dashboard")
          HostDashboard.start(this@CallActivity)
          finishAffinity()
        } else {
          finish()
        }
      }
    }
  }

  private fun sendLogsToSheet(call: Call, duration: String) {
    logRecordThrottler.publish {
      CoroutineScope(Dispatchers.IO).launch {
        BuddyApp.retroSheet.addCallLog(
          CallLogs(
            date = getCurrentFormattedDate(),
            roomId = call.id,
            callType = if (isAudioCall) "Audio" else "Video",
            hostName = hostName?.capitalize(Locale.ROOT).toString(),
            duration = timerUtility.stopTimer(),
            audioRate = Storage.getHostAudioPrice(),
            videoRate = Storage.getHostVideoPrice(),
            appVersion = BuildConfig.VERSION_CODE.toString(),
            language = Storage.getSelectedLanguage().capitalize(Locale.ROOT),
            durationInSec = duration,
            callStartTime = formatEpoch(callStartTime),
            callEndTime =  formatEpoch(System.currentTimeMillis()),
            isFromRandom = isFromRandom.toString(),
            userName = userName.toString(),
            hostAmountEarned = lastHostAmount.toString(),
            userID = userId.toString(),
            userCoinsSpent = userCoinsSpent.toString()
          )
        )
      }
    }
  }

  fun isInRange(value: Int): Boolean {
    val secondsPart = value % 60
    return secondsPart in Storage.getStartOffset()..Storage.getEndOffset()
  }

  private fun recordCallLog(call: Call) {
    try {
      val callDuration = timerUtility.stopTimerAndFetchElapsedTime()
      if (isCallCreateByMe) {

        if (Storage.isOffsetEnabled() && isInRange(callDuration.toInt())) {
          Timber.i("Call duration is in range: $callDuration")
          addBalance(call, callDuration.toLong())
        }

        sendLogsToSheet(call, callDuration)
        BookingsManager.updateBooking(roomId = call.id, status = "ended", duration = callDuration)
        RecentCallsManager.addToRecentCalls(
          RecentCallsManager.RecentCall(
            callID = call.cid,
            hostID = hostId.toString(),
            userID = userId.toString(),
            hostAvatar = "",
            timestamp = System.currentTimeMillis(),
            callType = if (isAudioCall) "audio" else "video",
          )
        )
      }
      AnalyticsWrapper.callEnded(callId = call.id, hostId = hostId.toString(), userId = userId.toString(), duration = callDuration, sourceBookingId.toString())

      val participantCount = call.state.participants.value.size
      if (participantCount < 2) {
        Timber.i("Participant count: $participantCount")
        sendLogsToSheet(call, callDuration)
        BookingsManager.updateBooking(roomId = call.id, status = "ended", duration = callDuration)
      }

    } catch (exception: Exception) {
      Timber.e(exception)
    }
  }

  @SuppressLint("StateFlowValueCalledInComposition")
  @Composable
  fun MyControlActions(call: Call) {
    val isCameraEnabled by call.camera.isEnabled.collectAsState()
    val isMicrophoneEnabled by call.microphone.isEnabled.collectAsState()
    val isSpeakerEnabled by call.speaker.isEnabled.collectAsState()

    Row(
      modifier = Modifier.fillMaxWidth().height(100.dp).padding(top = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
      if (isAudioCall) {
        ToggleMicrophoneAction(
          modifier = Modifier.size(44.dp),
          isMicrophoneEnabled = isMicrophoneEnabled,
          onCallAction = { call.microphone.setEnabled(it.isEnabled) },
        )
      } else {
        if (isCallCreateByMe) {
          ToggleCameraAction(
            modifier = Modifier.size(44.dp),
            isCameraEnabled = isCameraEnabled,
            onCallAction = { call.camera.setEnabled(it.isEnabled) },
          )
        }
        ToggleMicrophoneAction(
          modifier = Modifier.size(44.dp),
          isMicrophoneEnabled = isMicrophoneEnabled,
          onCallAction = { call.microphone.setEnabled(it.isEnabled) },
        )
      }

      ToggleSpeakerAction(
        modifier = Modifier.size(44.dp),
        isSpeakerEnabled = isSpeakerEnabled,
        onCallAction = { call.speaker.setEnabled(!call.speaker.speakerPhoneEnabled.value) }
      )

      LeaveCallAction(modifier = Modifier.size(44.dp), onCallAction = { endCall(call) })
    }
  }

  sealed class CallAction {
    // Your existing actions...
    data class ToggleSpeaker(val isEnabled: Boolean) : CallAction()
  }

  @Composable
  fun CallActionButton(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    backgroundColor: Color,
    contentDescription: String,
    content: @Composable () -> Unit
  ) {
    IconButton(
      onClick = onClick,
      modifier = modifier
        .background(
          color = backgroundColor,
          shape = CircleShape
        )
        .semantics { this.contentDescription = contentDescription }
    ) {
      content()
    }
  }

  @Composable
  fun ToggleSpeakerAction(
    modifier: Modifier = Modifier,
    isSpeakerEnabled: Boolean,
    onCallAction: (CallAction) -> Unit
  ) {
    CallActionButton(
      modifier = modifier,
      onClick = { onCallAction(CallAction.ToggleSpeaker(!isSpeakerEnabled)) },
      backgroundColor = Color.Red, // Changed to red
      contentDescription = if (isSpeakerEnabled) "Switch to earpiece" else "Switch to speaker"
    ) {
      Icon(
        imageVector = if (isSpeakerEnabled)
          Icons.Rounded.VolumeUp
        else
          Icons.Rounded.PhoneInTalk,
        contentDescription = null,
        tint = Color.White
      )
    }
  }

  private fun showCallAbruptEndBottomSheet() {
    lifecycleScope.launch {
      if (abruptCallEndBottomSheet?.isShowing == true || endCallBottomSheet?.isShowing == true) {
        return@launch
      }
      abruptCallEndBottomSheet = BottomSheetDialog(this@CallActivity)
      abruptCallEndBottomSheet?.setContentView(R.layout.bottom_abrupt_call_end)
      abruptCallEndBottomSheet?.setCanceledOnTouchOutside(false)
      abruptCallEndBottomSheet?.setCancelable(false)
      abruptCallEndBottomSheet?.show()
    }
  }

  private fun showCallParticipantLeftBottomSheet() {
    lifecycleScope.launch {
      if (abruptCallEndBottomSheet?.isShowing == true || endCallBottomSheet?.isShowing == true) {
        return@launch
      }
      participantLeftBottomSheet = BottomSheetDialog(this@CallActivity)
      participantLeftBottomSheet?.setContentView(R.layout.bottom_participant_left)
      participantLeftBottomSheet?.setCanceledOnTouchOutside(false)
      participantLeftBottomSheet?.setCancelable(false)
      participantLeftBottomSheet?.show()
    }
  }

  private fun showEndCallBottomSheet(callback: () -> Unit) {
    lifecycleScope.launch {
      if (endCallBottomSheet?.isShowing == true) {
        return@launch
      }
      endCallBottomSheet = BottomSheetDialog(this@CallActivity)
      endCallBottomSheet?.setContentView(R.layout.bottom_end_call)
      endCallBottomSheet?.setCanceledOnTouchOutside(true)
      endCallBottomSheet?.setCancelable(true)

      var btnEndCall = endCallBottomSheet?.findViewById<ButtonLoading>(R.id.btnEndCall)
      btnEndCall?.setOnClickListener {
        isCallEndingByMe = true
        btnEndCall?.setLoading(true)
        callback.invoke()
      }
      endCallBottomSheet?.show()
      endCallBottomSheet?.setOnDismissListener {
        btnEndCall?.cleanUp()
        btnEndCall?.clearAnimation()
        btnEndCall = null
      }
    }
  }

  @SuppressLint("SetTextI18n")
  private fun showInCallRechargeBottomSheet(timeLeft: Int) {
    lifecycleScope.launch {
      if (inCallRechargeBottomSheet?.isShowing == true) {
        return@launch
      }

      var totalCallTime = timeLeft

      val inCallConfig = FirebaseRemoteConfig.getInstance()["in_call_recharge_config"].asString()
      val packages: List<Package> = parsePackagesFromJson(inCallConfig)

      inCallRechargeBottomSheet = BottomSheetDialog(this@CallActivity)
      inCallRechargeBottomSheet?.setContentView(R.layout.bottom_in_call)
      inCallRechargeBottomSheet?.setCanceledOnTouchOutside(true)
      inCallRechargeBottomSheet?.setCancelable(true)

      var others = inCallRechargeBottomSheet?.findViewById<TextView>(R.id.others)
      others?.underline()
      others?.setOnClickListener {
        PackagesActivity.start(this@CallActivity)
        inCallRechargeBottomSheet?.dismiss()
      }

      var tvTimeLeft = inCallRechargeBottomSheet?.findViewById<TextView>(R.id.offerSubHeader)
      val timerJob = lifecycleScope.launch {
        while (true) {
          tvTimeLeft?.text = "Call ends in ${formatTime(totalCallTime)}"
          delay(1000)
          totalCallTime--
        }
      }

      var tvOneCoins = inCallRechargeBottomSheet?.findViewById<TextView>(R.id.tvCoinAmount)
      var tvTwoCoins = inCallRechargeBottomSheet?.findViewById<TextView>(R.id.tvCoinAmountTwo)
      var tvThreeCoins = inCallRechargeBottomSheet?.findViewById<TextView>(R.id.tvCoinAmountThree)

      var tvSaveTextOne = inCallRechargeBottomSheet?.findViewById<TextView>(R.id.tvDiscount)
      if (packages[0].save_text.isNotEmpty()) {
        tvSaveTextOne?.text = packages[0].save_text
        tvSaveTextOne?.visible()
      }

      var tvSaveTextTwo = inCallRechargeBottomSheet?.findViewById<TextView>(R.id.tvDiscountTwo)
      if (packages[1].save_text.isNotEmpty()) {
        tvSaveTextTwo?.text = packages[1].save_text
        tvSaveTextTwo?.visible()
      }

      var tvSaveTextThree = inCallRechargeBottomSheet?.findViewById<TextView>(R.id.tvDiscountThree)
      if (packages[2].save_text.isNotEmpty()) {
        tvSaveTextThree?.text = packages[2].save_text
        tvSaveTextThree?.visible()
      }

      var ivOneCoins = inCallRechargeBottomSheet?.findViewById<ImageView>(R.id.coins)
      var ivTwoCoins = inCallRechargeBottomSheet?.findViewById<ImageView>(R.id.coinsTwo)
      var ivThreeCoins = inCallRechargeBottomSheet?.findViewById<ImageView>(R.id.coinsThree)

      var tvOneInitialPrice = inCallRechargeBottomSheet?.findViewById<TextView>(R.id.tvInitialPrice)
      var tvTwoInitialPrice = inCallRechargeBottomSheet?.findViewById<TextView>(R.id.tvInitialPriceTwo)
      var tvThreeInitialPrice = inCallRechargeBottomSheet?.findViewById<TextView>(R.id.tvInitialPriceThree)

      var tvOneFinalPrice = inCallRechargeBottomSheet?.findViewById<TextView>(R.id.tvFinalPrice)
      var tvTwoFinalPrice = inCallRechargeBottomSheet?.findViewById<TextView>(R.id.tvFinalPriceTwo)
      var tvThreeFinalPrice = inCallRechargeBottomSheet?.findViewById<TextView>(R.id.tvFinalPriceThree)

      tvOneCoins?.text = packages[0].coins.toString()
      tvTwoCoins?.text = packages[1].coins.toString()
      tvThreeCoins?.text = packages[2].coins.toString()

      ivOneCoins?.setImageResource(packages[0].getImageDrawable())
      ivTwoCoins?.setImageResource(packages[1].getImageDrawable())
      ivThreeCoins?.setImageResource(packages[2].getImageDrawable())

      tvOneInitialPrice?.text = "\u20B9" + packages[0].initial_price.toString()
      tvOneInitialPrice?.showStrikeThrough(true)

      tvTwoInitialPrice?.text = "\u20B9" + packages[1].initial_price.toString()
      tvTwoInitialPrice?.showStrikeThrough(true)

      tvThreeInitialPrice?.text = "\u20B9" + packages[2].initial_price.toString()
      tvThreeInitialPrice?.showStrikeThrough(true)

      tvOneFinalPrice?.text = "\u20B9" + packages[0].final_price.toString()
      tvTwoFinalPrice?.text = "\u20B9" + packages[1].final_price.toString()
      tvThreeFinalPrice?.text = "\u20B9" + packages[2].final_price.toString()

      inCallRechargeBottomSheet?.show()

      inCallRechargeBottomSheet?.findViewById<LinearLayout>(R.id.offerOneLayout)?.setOnClickListener {
        PackagesActivity.startWithPackage(
          context = this@CallActivity,
          coins = packages[0].coins.toInt(),
          price = packages[0].final_price.toInt(),
          packageId = packages[0].id.toString(),
        )
        inCallRechargeBottomSheet?.dismiss()
      }

      inCallRechargeBottomSheet?.findViewById<LinearLayout>(R.id.offerTwoLayout)?.setOnClickListener {
        PackagesActivity.startWithPackage(
          context = this@CallActivity,
          coins = packages[1].coins.toInt(),
          price = packages[1].final_price.toInt(),
          packageId = packages[1].id.toString(),
        )
      }

      inCallRechargeBottomSheet?.findViewById<LinearLayout>(R.id.offerThreeLayout)?.setOnClickListener {
        PackagesActivity.startWithPackage(
          context = this@CallActivity,
          coins = packages[2].coins.toInt(),
          price = packages[2].final_price.toInt(),
          packageId = packages[2].id.toString(),
        )
      }

      inCallRechargeBottomSheet?.setOnDismissListener {
        timerJob.cancel()
      }

      Timber.i("Packages: $packages")
    }
  }

  override fun onDestroy() {
    Timber.i("onDestroy")
    super.onDestroy()
    currentCall = null
    endCallBottomSheet?.dismiss()
    participantLeftBottomSheet?.dismiss()
    abruptCallEndBottomSheet?.dismiss()
  }

  fun parsePackagesFromJson(jsonString: String): List<Package> {
    val root = JSONObject(jsonString)
    val packagesJson = root.getJSONArray("packages")
    val result = mutableListOf<Package>()

    for (i in 0 until packagesJson.length()) {
      val pkg = packagesJson.getJSONObject(i)
      result += Package(
        id            = pkg.getString("id").toInt(),
        coins         = pkg.getInt("coins"),
        initial_price = pkg.getInt("initial_price"),
        final_price   = pkg.getInt("final_price"),
        image         = pkg.getInt("image"),
        save_text     = pkg.optString("save_text", ""),
        // these two fields aren’t in your JSON, so we let the defaults stand:
        highlight_text= pkg.optString("highlight_text", ""),
        orderId       = pkg.optString("orderId", "")
      )
    }

    return result
  }
}
