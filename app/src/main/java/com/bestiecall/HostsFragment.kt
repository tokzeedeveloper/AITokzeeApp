package com.bestiecall

import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.airbnb.epoxy.EpoxyRecyclerView
import com.airbnb.epoxy.EpoxyVisibilityTracker
import com.airbnb.lottie.LottieAnimationView
import com.google.gson.Gson
import io.appwrite.Query
import io.appwrite.extensions.toJson
import java.util.Locale
import kotlinx.coroutines.launch
import com.bestiecall.BestieApp.Companion.databases
import com.bestiecall.IntroUtil.sendSupportEmailViaMailto
import com.bestiecall.UserManager.Host
import com.bestiecall.app.BuildConfig
import com.bestiecall.app.BytemaskConfig
import com.bestiecall.app.R
import com.tencent.mmkv.MMKV
import org.greenrobot.eventbus.EventBus
import timber.log.Timber

class HostsFragment : Fragment(), HostsController.HostControllerCallback {

    private lateinit var hostsController: HostsController
    private lateinit var progressBar: ProgressBar
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var recyclerView: EpoxyRecyclerView
    private lateinit var lottieAnimationViewEmpty: LottieAnimationView
    private val throttler = Throttler(1000)
    private val paginationThrottler = Throttler(3000)
    val hostList = mutableListOf<UserManager.Host>()
    private lateinit var ivBannerMale: ImageView
    private lateinit var ivBannerFemale: ImageView
    private lateinit var ivAddFund: ImageView
    private lateinit var llFemale: LinearLayout

    companion object {
        @JvmStatic
        fun newInstance() = HostsFragment()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View? {
        val view = inflater.inflate(R.layout.fragment_hosts, container, false)
        progressBar = view.findViewById(R.id.progressBar)
        lottieAnimationViewEmpty = view.findViewById(R.id.lottieAnimationViewEmpty)
        swipeRefresh = view.findViewById(R.id.swipeRefresh)
        ivBannerMale = view.findViewById(R.id.ivBannerMale)
        ivBannerFemale = view.findViewById(R.id.ivBannerFemale)
        llFemale = view.findViewById(R.id.ll_female)
        ivAddFund = view.findViewById(R.id.iv_add_balance)

        swipeRefresh.setOnRefreshListener {
            AnalyticsWrapper.userSwipedToRefresh(true)
            initHosts()
        }

        BestieApp
        if (!Storage.isFemaleUser()) {
            ivBannerMale.visible()
            llFemale.gone()
        } else {
            ivBannerMale.gone()
            llFemale.visible()
        }

        /*view.findViewById<ImageView>(R.id.ivHelpCall).setOnClickListener {
          sendSupportEmailViaMailto(
            requireContext(),
            "Help Request - ${Storage.getUserPhoneNumber()}",
            """
                    Name: ${Storage.getUserName()}
                    Phone Number: ${Storage.getUserPhoneNumber()}

                    Android Version: ${Build.VERSION.RELEASE}
                    App Version: ${BuildConfig.VERSION_NAME}
                    App Build: ${BuildConfig.VERSION_CODE}

                    Please describe the issue you are facing.

                """
              .trimIndent(),
          )
        }
        view.findViewById<TextView>(R.id.tvAudioCallRate).text =
          Storage.getAudioPrice().toString() + "/min"
        view.findViewById<TextView>(R.id.tvVideoCallRate).text =
          Storage.getVideoPrice().toString() + "/min"*/

        ivBannerFemale.setOnClickListener {
            CreateHostActivity.start(requireActivity())
        }
        initHostsController(view)
        return view
    }

    override fun onResume() {
        super.onResume()
        initHosts()
    }

    private fun initHostsController(view: View) {
        val epoxyVisibilityTracker = EpoxyVisibilityTracker()
        hostsController = HostsController(this)

        recyclerView = view.findViewById<EpoxyRecyclerView>(R.id.rvHosts)
        epoxyVisibilityTracker.attach(recyclerView)
        recyclerView.setController(hostsController)
        recyclerView.itemAnimator = null
        recyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {

            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                super.onScrolled(recyclerView, dx, dy)
                if (dy <= 0) return // Only paginate on downward scroll

                val layoutManager = recyclerView.layoutManager as LinearLayoutManager

                val totalItemCount = layoutManager.getItemCount()
                val lastVisible = layoutManager.findLastVisibleItemPosition()

                // Load more if we have reach the end to the recyclerView
                val endHasBeenReached = lastVisible + 3 >= totalItemCount;
                if (totalItemCount > 0 && endHasBeenReached) {
                    paginationThrottler.publish {
                        getMoreHosts()
                    }
                }
            }
        })
    }

    private fun getMoreHosts() {
        lifecycleScope.launch {
            try {
                val hosts =
                    databases.listDocuments(
                        databaseId = BytemaskConfig.databaseID,
                        collectionId = BytemaskConfig.hostsCollectionID,
                        queries =
                            listOf(
                                Query.equal("is_verified", true),
                                Query.equal(
                                    "language",
                                    Storage.getSelectedLanguage().toLowerCase(Locale.ROOT)
                                ),
                                Query.limit(Storage.getUnavailableHostsSize()),
                            )
                    )

                Timber.i("More hosts fetched: ${hosts.documents.size}")
                if (hosts.documents.isNotEmpty()) {
                    hosts.documents.forEach {
                        val appwriteHost = it.data.toJson()
                        val host = Gson().fromJson(appwriteHost, Host::class.java)
                        hostList.add(host)
                    }
                    hostsController.addPaginatedList(hostList)
                } else {
                    lottieAnimationViewEmpty.visible()
                }
            } catch (exception: Exception) {
                Timber.i("Exception getting more hosts: ${exception.message}")
            }
        }
    }

    private fun initHosts() {
        lifecycleScope.launch {
            try {
                val hosts =
                    databases.listDocuments(
                        databaseId = BytemaskConfig.databaseID,
                        collectionId = BytemaskConfig.hostsCollectionID,
                        queries =
                            listOf(
                                Query.equal("is_verified", true),
                                Query.equal(
                                    "language",
                                    Storage.getSelectedLanguage().toLowerCase(Locale.ROOT)
                                ),
                                Query.or(
                                    listOf(
                                        Query.equal("audio_enabled", true),
                                        Query.equal("video_enabled", true),
                                        Query.equal("busy", true)
                                    )
                                ),
                                Query.limit(Storage.getFeedSize())
                            ),
                    )

                Timber.i("Hosts fetched: $hosts")
                Timber.i("Hosts size: ${hosts.documents.size}")

                hostList.clear()

                hosts.documents.forEach {
                    val appwriteHost = it.data.toJson()
                    val host = Gson().fromJson(appwriteHost, Host::class.java)
                    hostList.add(host)
                }

                if (Storage.isFemaleUser()) {
                    BecomeHostManager().fetchBecomeHostDetails {
                        hostsController.becomeHostData = it
                        hostsController.addList(hostList)
                        progressBar.gone()
                    }
                } else {
                    hostsController.addList(hostList)
                    progressBar.gone()
                }

                if (hostList.isEmpty() || hostList.size < 10) {
                    getMoreHosts()
                } else {
                    lottieAnimationViewEmpty.gone()
                }

                swipeRefresh.isRefreshing = false

                recyclerView.post {
                    recyclerView.scrollToPosition(0)
                }

            } catch (e: Exception) {
                Timber.e("Error fetching feed: ${e.message}")
            }
        }
    }

    override fun onHostSelected(host: Host, type: String) {
        Timber.i("Selected Host: $host")
        throttler.publish {
            if (type == "audio" && !Storage.hasMinAudioBalance()) {
                EventBus.getDefault().post(Dashboard.CallEvents.AudioLowBalance)
                return@publish
            }

            if (type == "video" && !Storage.hasMinVideoBalance()) {
                EventBus.getDefault().post(Dashboard.CallEvents.VideoLowBalance)
                return@publish
            }

            AnalyticsWrapper.tapCall(type, host)
            CallConnectingActivity.start(
                this@HostsFragment.requireContext(),
                host.id,
                type,
                host.avatar,
                host.name
            )
        }
    }

    override fun onHostVisibility(host: UserManager.Host, isVisible: Boolean) {
        Timber.i("Visibility of Host: $host is $isVisible")
    }

    override fun onBecomeHostSelected() {
        CreateHostActivity.start(this@HostsFragment.requireContext())
    }
}
