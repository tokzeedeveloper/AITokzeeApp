package live.videocall

import android.Manifest
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.permissionx.guolindev.PermissionX
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import live.videocall.chat.R
import com.google.android.material.bottomnavigation.BottomNavigationView
import me.ibrahimsn.lib.SmoothBottomBar
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import timber.log.Timber

class Dashboard : AppCompatActivity() {

    private var welcomeBottomSheet: BottomSheetDialog? = null
    private var becomeHostBottomSheet: BottomSheetDialog? = null
    private var user: UserManager.User? = null
    private lateinit var viewPager: ViewPager2
    private lateinit var viewPagerAdapter: ViewPagerAdapter
    private lateinit var rootView: RelativeLayout
    private lateinit var walletLayout: LinearLayout
    private lateinit var bottomNav: BottomNavigationView
    private lateinit var tvWallet: TextView
    private lateinit var btnAudioRandom: ImageView
    private lateinit var btnVideoRandom: ImageView
    private lateinit var btnFindBestie: LinearLayout
    private lateinit var callOptions: LinearLayout
    private val navMap = mapOf(R.id.item0 to 0, R.id.item1 to 1, R.id.item2 to 2)
    private lateinit var llHeader: LinearLayout

    companion object {
        fun start(context: Context) {
            val intent = Intent(context, Dashboard::class.java)
            context.startActivity(intent)
        }
    }

    sealed class FeedEvents {
        data class RefreshFeedEvent(val coins: Int, val price: Int) : FeedEvents()
    }

    override fun onBackPressed() {
        super.onBackPressed()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        setContentView(R.layout.activity_dashboard)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        initUI()
    }

    private fun showLowBalanceUI() {
        if (BestieApp.instance.isPaymentCoolDownJobRunning()) {
            Timber.i("Payment was just completed, not showing the bottom sheet")
            return
        }

        LowBalanceManager().fetchLowBalanceData { showImageWelcomeOffer(it) }
    }

    sealed class CallEvents {
        data object AudioLowBalance : CallEvents()

        data object VideoLowBalance : CallEvents()
    }

    override fun onStart() {
        super.onStart()
        EventBus.getDefault().register(this)
    }

    override fun onStop() {
        EventBus.getDefault().unregister(this)
        super.onStop()
    }

    @Subscribe(threadMode = ThreadMode.MAIN, sticky = true)
    fun subscribeToRefreshEvents(feedEvents: FeedEvents) {
        when (feedEvents) {
            is FeedEvents.RefreshFeedEvent -> {
                recreate()
            }
        }
        EventBus.getDefault().removeStickyEvent(feedEvents)
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun subscribeToCallEvents(callEvents: CallEvents) {
        when (callEvents) {
            is CallEvents.AudioLowBalance -> {
                showLowBalanceUI()
            }

            is CallEvents.VideoLowBalance -> {
                showLowBalanceUI()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        checkForceUpgrade()
        initGetCurrentUser()
        checkAndRecordPermissions()

        lifecycleScope.launch {
            delay(500)
            if (bottomNav.selectedItemId == R.id.item0) {
                if (Storage.isFemaleUser()) {
                    showFemaleHostUI()
                } else {
                    showLowBalanceUI()
                }
            }
        }
    }

    private fun checkForceUpgrade() {
        if (Storage.hasToForceUpgradeForUser()) {
            ForceUpgradeActivity.start(this)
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

        HostManager.updateUserAppVersion(Storage.getUserId())
        AnalyticsUserPropertiesWrapper.isAudioPermissionEnabled(hasMicrophonePermission)
        AnalyticsUserPropertiesWrapper.isVideoPermissionEnabled(hasCameraPermission)
        AnalyticsUserPropertiesWrapper.isNotificationPermissionEnabled(hasNotificationPermission)
    }

    private fun showFemaleHostUI() {
        if (isFinishing || isDestroyed)
            return

        becomeHostBottomSheet?.let {
            if (it.isShowing) {
                return
            }
        }

        BecomeHostManager().fetchBecomeHostDetails {
            becomeHostBottomSheet = BottomSheetDialog(this)
            becomeHostBottomSheet?.setContentView(R.layout.bottom_sheet_become_host)

            val offerHeader = becomeHostBottomSheet?.findViewById<TextView>(R.id.offerHeader)
            val offerSubHeader = becomeHostBottomSheet?.findViewById<TextView>(R.id.offerSubHeader)
            val btnBecomeHost =
                becomeHostBottomSheet?.findViewById<ButtonLoading>(R.id.btnBecomeHost)

            offerHeader?.text = it.header
            offerSubHeader?.text = it.subHeader
            btnBecomeHost?.setText(it.ctaText)

            if (!isFinishing) {
                becomeHostBottomSheet?.show()
            }

            becomeHostBottomSheet?.setOnDismissListener {
                rootView.animate().alpha(1f).setDuration(1000).start()
            }

            rootView.animate().alpha(0.5f).setDuration(1000).start()

            btnBecomeHost?.setOnClickListener {
                becomeHostBottomSheet?.dismiss()
                CreateHostActivity.start(this@Dashboard)
            }
        }
    }

    @SuppressLint("SetTextI18n")
    private fun initGetCurrentUser() {
        lifecycleScope.launch {
            try {
                user = UserManager.getCurrentUser()
                Timber.i("Current User: $user")
                tvWallet.animateTextChangeWithColor(user?.balance?.toInt() ?: 0)
            } catch (e: Exception) {
                Timber.e(e)
            }
        }
    }

    @SuppressLint("SetTextI18n")
    private fun showImageWelcomeOffer(lowBalanceData: LowBalanceManager.LowBalanceData) {
        if (isFinishing || isDestroyed)
            return

        welcomeBottomSheet?.let {
            if (it.isShowing) {
                return
            }
        }

        welcomeBottomSheet = BottomSheetDialog(this)
        welcomeBottomSheet?.setContentView(R.layout.bottom_sheet_welcome_offer_image)

        val offerSubHeader = welcomeBottomSheet?.findViewById<TextView>(R.id.offerSubHeader)
        val tvCoinAmount = welcomeBottomSheet?.findViewById<TextView>(R.id.tvCoinAmount)
        val tvInitialPrice = welcomeBottomSheet?.findViewById<TextView>(R.id.tvInitialPrice)
        val tvFinalPrice = welcomeBottomSheet?.findViewById<TextView>(R.id.tvFinalPrice)
        val btnPurchase = welcomeBottomSheet?.findViewById<ButtonLoading>(R.id.btnPurchase)
        val offerHeader = welcomeBottomSheet?.findViewById<TextView>(R.id.offerHeader)

        offerHeader?.text = lowBalanceData.header
        offerSubHeader?.text = lowBalanceData.subHeader
        tvCoinAmount?.text = lowBalanceData.coins.toString() + " Coins"
        tvInitialPrice?.text = "\u20B9" + lowBalanceData.initialPrice.toString()
        tvFinalPrice?.text = "\u20B9" + lowBalanceData.finalPrice.toString()
        btnPurchase?.setText(lowBalanceData.ctaText)

        tvInitialPrice?.showStrikeThrough(true)

        if (!isFinishing) {
            welcomeBottomSheet?.show()
        }

        AnalyticsWrapper.viewedDiscountBottomSheet()

        btnPurchase?.setOnClickListener {
            welcomeBottomSheet?.dismiss()
            AnalyticsWrapper.tapOfferFromBottomSheet(lowBalanceData)
            PackagesActivity.startWithPackage(
                context = this@Dashboard,
                coins = lowBalanceData.coins.toInt(),
                price = lowBalanceData.finalPrice.toInt(),
                packageId = lowBalanceData.id.toString(),
            )
        }

        welcomeBottomSheet?.setOnDismissListener {
            rootView.animate().alpha(1f).setDuration(1000).start()
        }

        rootView.animate().alpha(0.5f).setDuration(1000).start()
    }

    private fun initUI() {
        llHeader = findViewById(R.id.llHeader)
        viewPager = findViewById(R.id.viewPager)
        bottomNav = findViewById(R.id.bottomNav)
        viewPagerAdapter = ViewPagerAdapter(supportFragmentManager, lifecycle)
        viewPagerAdapter.addFragment(HostsFragment.newInstance())
        viewPagerAdapter.addFragment(RecentCallsFragment.newInstance())
        viewPagerAdapter.addFragment(ProfileFragment.newInstance())
        viewPager.setOrientation(ViewPager2.ORIENTATION_HORIZONTAL)
        viewPager.adapter = viewPagerAdapter
        viewPager.isUserInputEnabled = false

        tvWallet = findViewById(R.id.tvWallet)

        walletLayout = findViewById(R.id.walletLayout)
        rootView = findViewById(R.id.main)

        btnAudioRandom = findViewById<ImageView>(R.id.btnAudioRandom)
        btnVideoRandom = findViewById<ImageView>(R.id.btnVideoRandom)
        btnFindBestie = findViewById<LinearLayout>(R.id.layout_find_bestie)
        callOptions = findViewById<LinearLayout>(R.id.layout_call_options)

        btnVideoRandom.setOnClickListener {
            if (!Storage.hasMinVideoBalance()) {
                EventBus.getDefault().post(CallEvents.VideoLowBalance)
                return@setOnClickListener
            }
            CallConnectingActivity.startRandom(this, "video")
        }

        btnAudioRandom.setOnClickListener {
            if (!Storage.hasMinAudioBalance()) {
                EventBus.getDefault().post(CallEvents.AudioLowBalance)
                return@setOnClickListener
            }
            CallConnectingActivity.startRandom(this, "audio")
        }

        walletLayout.setOnClickListener { PackagesActivity.start(this@Dashboard) }

        btnFindBestie.setOnClickListener {
            // Hide the button
            btnFindBestie.gone()

            // Make sure callOptions is fully visible
            callOptions.alpha = 1f
            callOptions.visibility = View.VISIBLE

            // Create the flip animation
            val flipAnimator = ValueAnimator.ofFloat(0f, 1f)
            flipAnimator.duration = 300 // Total duration for the flip

            flipAnimator.addUpdateListener { animator ->
                val value = animator.animatedValue as Float

                if (value <= 0.5f) {
                    // First half of the animation (0 to 0.5)
                    // Scale from 1 to 0 on X axis
                    val scale = 1 - (value * 2) // Convert 0->0.5 to 1->0
                    callOptions.scaleX = scale
                } else {
                    // Second half of the animation (0.5 to 1.0)
                    // Scale from 0 to 1 on X axis
                    val scale = (value - 0.5f) * 2 // Convert 0.5->1 to 0->1
                    callOptions.scaleX = scale
                }
            }

            flipAnimator.start()

            lifecycleScope.launch {
                delay(4000)
                revertRandomAnimation()
            }
        }

        bottomNav.setOnItemSelectedListener { item ->
            navMap[item.itemId]?.let { pos ->
                llHeader.visible()
                btnFindBestie.visible()
                callOptions.gone()
                if (pos == 0) {
                    EventBus.getDefault()
                        .post(RecentCallsFragment.RecentCallCallbacks.RefreshRecentCalls)
                }
                if (pos == 1 || pos == 2) {
                    llHeader.gone()
                    btnFindBestie.gone()
                    callOptions.gone()
                }
                viewPager.setCurrentItem(pos, true)
                true
            } ?: false
        }
    }

    private fun revertRandomAnimation() {
        // Create the flip animation
        val flipAnimator = ValueAnimator.ofFloat(0f, 1f)
        flipAnimator.duration = 300 // Total duration for the flip

        flipAnimator.addUpdateListener { animator ->
            val value = animator.animatedValue as Float

            if (value <= 0.5f) {
                // First half of the animation (0 to 0.5)
                // Scale from 1 to 0 on X axis
                val scale = 1 - (value * 2) // Convert 0->0.5 to 1->0
                callOptions.scaleX = scale
            } else {
                // Second half of the animation (0.5 to 1.0)
                // Show button again and hide callOptions
                if (callOptions.visibility == View.VISIBLE && btnFindBestie.visibility != View.VISIBLE) {
                    callOptions.visibility = View.INVISIBLE
                    btnFindBestie.visibility = View.VISIBLE
                    btnFindBestie.scaleX = 0f // Start scaled to 0
                }

                // Scale button from 0 to 1 on X axis
                val scale = (value - 0.5f) * 2 // Convert 0.5->1 to 0->1
                btnFindBestie.scaleX = scale
            }
        }

        flipAnimator.start()
    }
}
