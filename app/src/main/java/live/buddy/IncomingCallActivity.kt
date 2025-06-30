package live.buddy

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import io.getstream.android.video.generated.models.CallRejectedEvent
import io.getstream.video.android.core.Call
import io.getstream.video.android.core.StreamVideo
import io.getstream.video.android.core.model.RejectReason
import io.getstream.video.android.core.notifications.NotificationHandler
import io.getstream.video.android.model.streamCallId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import live.buddy.BuddyApp.Companion.databases
import live.buddycall.chat.BytemaskConfig
import live.buddycall.chat.R
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import timber.log.Timber

class IncomingCallActivity : AppCompatActivity() {

  lateinit var call: Call

  lateinit var tvCallType: TextView
  lateinit var tvCallerName: TextView
  lateinit var progressBar: ProgressBar
  lateinit var mainProgressBar: ProgressBar
  lateinit var declineLayout: LinearLayout
  lateinit var acceptLayout: LinearLayout
  lateinit var incomingCallLayout: CardView

  private var currentCall: Call? = null

  sealed class IncomingCallCallbacks {
    data object MissedCall : IncomingCallCallbacks()
  }

  override fun onStart() {
    super.onStart()
    EventBus.getDefault().register(this)
  }

  override fun onStop() {
    EventBus.getDefault().unregister(this)
    super.onStop()
  }

  override fun onDestroy() {
    super.onDestroy()
    currentCall = null
  }

  override fun onBackPressed() {}

  @Subscribe(threadMode = ThreadMode.MAIN)
  fun subscribeToCallEvents(incomingCallCallbacks: IncomingCallCallbacks) {
    when (incomingCallCallbacks) {
      is IncomingCallCallbacks.MissedCall -> finish()
    }
  }

  companion object {
    private const val ARG_CALL_ID = "callId"

    fun start(context: Context, callId: String) {
      val intent = Intent(context, IncomingCallActivity::class.java)
      intent.putExtra(ARG_CALL_ID, callId)
      intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      context.startActivity(intent)
    }
  }


  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    if (BuddyApp.instance.isCooldownJobRunning()) {
      Timber.i("Cooldown job is running, finishing")
      HostDashboard.start(this)
      finish()
      return
    }

    enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
    setContentView(R.layout.activity_incoming_call)
    WindowCompat.setDecorFitsSystemWindows(window, true)

    tvCallType = findViewById<TextView>(R.id.tvCallType)
    tvCallerName = findViewById<TextView>(R.id.tvCallerName)
    progressBar = findViewById<ProgressBar>(R.id.progressBar)
    mainProgressBar = findViewById<ProgressBar>(R.id.mainProgressBar)
    incomingCallLayout = findViewById<CardView>(R.id.incomingCallLayout)
    acceptLayout = findViewById<LinearLayout>(R.id.ll_answer)
    declineLayout = findViewById<LinearLayout>(R.id.ll_decline)

    HostManager.updateHostAvailability(HostManager.HostAvailabilityStatus.BUSY) {}

      declineLayout.setOnClickListener {
      lifecycleScope.launch {
        Timber.i("Host declined the call")
        endCall()
      }
    }

    acceptLayout.setOnClickListener {
      CallActivity.start(this@IncomingCallActivity, call.id, call.type)
      finishAffinity()
    }

    lifecycleScope.launch {
      delay(Storage.getCallTimeout().toLong())
      Timber.i("Host declined the call due to timeout")
      endCall()
      return@launch
    }

    lifecycleScope.launch {
      val streamCallId = intent.streamCallId(NotificationHandler.INTENT_EXTRA_CALL_CID)
      if (streamCallId != null) {
        call = StreamVideo.instance().call(type = streamCallId.type, id = streamCallId.id)
        fetchCallDetails()
      } else if (intent.hasExtra(ARG_CALL_ID)) {
        Timber.i("Incoming call from notification, app is in foreground")
        val callId = intent.getStringExtra(ARG_CALL_ID) ?: ""
        call = StreamVideo.instance().call(type = "default", id = callId)
        fetchCallDetails()
      }
    }
  }

  private fun endCall() {
    lifecycleScope.launch(Dispatchers.IO) {
      call.reject(RejectReason.Decline)
      if (intent.hasExtra(ARG_CALL_ID)) {
        finish()
      } else {
        finishAffinity()
      }
    }
  }

  private suspend fun fetchCallDetails() {
    call
      .get()
      .onSuccess { incomingCall ->
        progressBar.isIndeterminate = false

        val headerText = StringBuilder()
        currentCall = call
        val isAudioCall = incomingCall.call.custom["audio_call"] as? Boolean ?: false
        if (isAudioCall) {
          headerText.append("Incoming Audio Call \n")
        } else {
          headerText.append("Incoming Video Call \n")
        }

        if (incomingCall.call.custom["user_name"] != null) {
          tvCallerName.text = (incomingCall.call.custom["user_name"] as String)
        }

        tvCallType.text = headerText.toString()
        progressBar.startSlowCountdown(duration = Storage.getCallTimeout().toLong())
        mainProgressBar.gone()
        incomingCallLayout.visible()
      }
      .onError {
        EventBus.getDefault().post(HostDashboard.HostDashboardEvent.OnNewCall(call.id))
        Timber.e("Failed to get incoming call: ${it.message}")
      }

    call.subscribe {
      Timber.d("Event received in Incoming Call: $it")
      when (it) {
        is CallRejectedEvent -> {
          endCall()
        }
      }
    }
  }
}
