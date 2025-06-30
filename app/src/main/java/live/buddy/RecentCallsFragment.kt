package live.buddy

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.airbnb.epoxy.EpoxyRecyclerView
import com.airbnb.lottie.LottieAnimationView
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.gson.Gson
import io.appwrite.Query
import io.appwrite.extensions.toJson
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import live.buddy.BuddyApp.Companion.buddyDatabase
import live.buddy.BuddyApp.Companion.databases
import live.buddy.UserManager.Host
import live.buddycall.chat.BytemaskConfig
import live.buddycall.chat.R
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import timber.log.Timber

class RecentCallsFragment : Fragment(), RecentsController.RecentsControllerCallback {

  private lateinit var recyclerView: EpoxyRecyclerView
  private lateinit var recentCallsController: RecentsController
  private lateinit var progressBar: ProgressBar
  private lateinit var tvRecentCallsEmpty: TextView
  private lateinit var lottieAnimationView: LottieAnimationView

  private val throttler = Throttler(1000)

  sealed class RecentCallCallbacks {
    data object RefreshRecentCalls : RecentCallCallbacks()
  }

  override fun onCreateView(
    inflater: LayoutInflater,
    container: ViewGroup?,
    savedInstanceState: Bundle?,
  ): View? {
    val view = inflater.inflate(R.layout.fragment_recent_calls, container, false)
    progressBar = view.findViewById(R.id.progressBar)
    tvRecentCallsEmpty = view.findViewById(R.id.tvRecentCallsEmpty)
    lottieAnimationView = view.findViewById(R.id.lottieAnimationView)
    initRecentCallsController(view)
    return view
  }

  override fun onResume() {
    super.onResume()
    initRecentCalls()
  }

  private fun initRecentCalls() {
    lifecycleScope.launch(Dispatchers.IO) {
      runBlocking {
        try {
          val recentCalls = buddyDatabase.recentCallDao().getAllRecentCalls()
          val recentCallsList = arrayListOf<RecentCallsManager.RecentCallView>()

          Timber.i("Recent calls: ${recentCalls.size}")
          if (recentCalls.isEmpty()) {
            withContext(Dispatchers.Main) {
              tvRecentCallsEmpty.visible()
              lottieAnimationView.visible()
              progressBar.gone()
            }
          } else {
            recentCalls.forEach { recentCall ->
              Timber.i("Recent call: ${recentCall.hostID}")
              val result =
                databases.listDocuments(
                  databaseId = BytemaskConfig.databaseID,
                  collectionId = BytemaskConfig.hostsCollectionID,
                  queries = listOf(Query.equal("id", recentCall.hostID)),
                )

              val appwriteHost = result.documents.firstOrNull()?.data?.toJson()
              val host = Gson().fromJson(appwriteHost, Host::class.java)

              val recentCallView =
                RecentCallsManager.RecentCallView(
                  callID = recentCall.callID,
                  hostID = recentCall.hostID,
                  userID = recentCall.userID,
                  hostAvatar = host.avatar,
                  timestamp = recentCall.timestamp,
                  audioEnabled = host.audioEnabled,
                  videoEnabled = host.videoEnabled,
                  hostName = host.name,
                  callType = recentCall.callType,
                  busy = host.busy
                )

              recentCallsList.add(recentCallView)
              Timber.i("Adding to recents: $recentCallView")
            }
            withContext(Dispatchers.Main) {
              progressBar.gone()
              tvRecentCallsEmpty.gone()
              lottieAnimationView.gone()
              recentCallsController.addRecentCalls(recentCallsList.toMutableList())

              delay(1000)
              recyclerView.scrollToPosition(0)
            }
          }
        } catch (exception: Exception) {
          Timber.e("Error fetching recent calls: ${exception.message}")
        }
      }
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
  fun subscribeToRecentCallsEvents(refreshRecentCalls: RecentCallCallbacks) {
    initRecentCalls()
  }

  private fun initRecentCallsController(view: View) {
    recentCallsController = RecentsController(this)
    recyclerView =
      view.findViewById<EpoxyRecyclerView>(R.id.rvRecentCalls).apply {
        setController(recentCallsController)
      }
  }

  companion object {
    @JvmStatic fun newInstance() = RecentCallsFragment()
  }

  override fun onHostSelected(hostNumber: String, type: String, hostAvatar: String, hostName: String) {
    throttler.publish {
      if (type == "audio" && !Storage.hasMinAudioBalance()) {
        EventBus.getDefault().post(Dashboard.CallEvents.AudioLowBalance)
        return@publish
      }

      if (type == "video" && !Storage.hasMinVideoBalance()) {
        EventBus.getDefault().post(Dashboard.CallEvents.VideoLowBalance)
        return@publish
      }

      FirebaseCrashlytics.getInstance().log("Init call from recent: $type, $hostNumber")
      AnalyticsWrapper.tapCallFromRecent(type, hostNumber)
      CallConnectingActivity.start(
        this@RecentCallsFragment.requireContext(),
        hostNumber,
        callType = type,
        hostAvatar = hostAvatar,
        hostName
      )
    }
  }
}
