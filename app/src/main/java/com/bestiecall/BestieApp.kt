package com.bestiecall

import android.app.Activity
import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleObserver
import androidx.lifecycle.OnLifecycleEvent
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.room.Room
import com.facebook.appevents.AppEventsLogger
import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.posthog.android.PostHogAndroid
import com.posthog.android.PostHogAndroidConfig
import com.razorpay.Checkout
import com.skydoves.only.Only
import com.tencent.mmkv.MMKV
import io.appwrite.Client
import io.appwrite.services.Account
import io.appwrite.services.Databases
import io.appwrite.services.Storage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import com.bestiecall.LoggingConstants.APP_START
import com.bestiecall.app.BuildConfig
import com.bestiecall.app.BytemaskConfig
import timber.log.Timber
import java.util.concurrent.Executors

class BestieApp : Application(), LifecycleObserver {

    companion object {
        lateinit var instance: BestieApp
            private set

        lateinit var client: Client
        lateinit var account: Account
        lateinit var databases: Databases
        lateinit var remoteConfig: RemoteConfig
        lateinit var storage: Storage
        lateinit var fbLogger: AppEventsLogger
        lateinit var retroSheet: RetroSheet
        lateinit var bestieDatabase: AppDatabase
        var isCallRunning: Boolean = false
        var hasIncomingCall: Boolean = false
        var appInBackground: Boolean = false
        var lastVisibleActivityName: String? = null

        const val POSTHOG_API_KEY = "testphc_h1GKqyNUUfLrMnL3DrnefMgIhVnLRnuPAMOu59AuqMP"
        const val POSTHOG_HOST = "https://us.i.posthog.com"
    }

    private val activityManager: ActivityManager by lazy {
        getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    }

    private var cooldownJob: Job? = null
    private var paymentCooldownJob: Job? = null
    private val coroutineScope = CoroutineScope(Dispatchers.IO)
    private val backgroundExecutor = Executors.newSingleThreadScheduledExecutor()

    fun isCooldownJobRunning() = cooldownJob?.isActive == true

    fun isPaymentCoolDownJobRunning() = paymentCooldownJob?.isActive == true

    fun startCooldownJob() {
        cooldownJob?.cancel()
        cooldownJob = coroutineScope.launch { delay(3000) }
    }

    fun startPaymentCoolDownJob() {
        paymentCooldownJob?.cancel()
        paymentCooldownJob = coroutineScope.launch { delay(10_000) }
    }

    @OnLifecycleEvent(Lifecycle.Event.ON_STOP)
    fun onAppBackgrounded() {
        Timber.i("App in background")
        appInBackground = true
    }

    @OnLifecycleEvent(Lifecycle.Event.ON_START)
    fun onAppForegrounded() {
        Timber.i("App in foreground")
        appInBackground = false
    }

    override fun onCreate() {
        super<Application>.onCreate()
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)

        Timber.tag(APP_START).i("onCreate")

        instance = this
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)

        initDB()
        initAppwrite()
        initLogger()
        initAppCheck()
        initRemoteConfig()
        initMMKV()

        runBlocking {
            if (com.bestiecall.Storage.getStreamUser() != null) {
                Timber.tag(APP_START).i("Init stream user on app start")
                StreamClient.createAndInit()
            }
        }

        registerActivityCallbacks()
        UserMetaFetcher.fetchUserMeta()
        Only.init(this)
        fbLogger = AppEventsLogger.newLogger(this)
        retroSheet = RetroSheet()

        MithraWorker.schedule(this)

        backgroundExecutor.execute {
            Checkout.preload(instance)
        }

        val config = PostHogAndroidConfig(
            apiKey = POSTHOG_API_KEY,
            host = POSTHOG_HOST
        )

        // Setup PostHog with the given Context and Config
        PostHogAndroid.setup(this, config)
    }

    private fun initDB() {
        bestieDatabase =
            Room.databaseBuilder(this, AppDatabase::class.java, "bestie_database")
                .fallbackToDestructiveMigration()
                .build()
        Timber.tag(APP_START).i("initDB")
    }

    private fun registerActivityCallbacks() {
        registerActivityLifecycleCallbacks(
            object : ActivityLifecycleCallbacks {
                override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
                    Timber.i("BestieApp - onActivityCreated - ${activity.javaClass.simpleName}")
                }

                override fun onActivityStarted(activity: Activity) {
                    Timber.i("BestieApp - onActivityStarted - ${activity.javaClass.simpleName}")
                }

                override fun onActivityResumed(activity: Activity) {
                    Timber.i("BestieApp - onActivityResumed - ${activity.javaClass.simpleName}}")

                    lastVisibleActivityName = activity.javaClass.simpleName
                    if (activity is CallActivity) {
                        isCallRunning = true
                    }
                    if (activity is IncomingCallActivity) {
                        hasIncomingCall = true
                    }
                }

                override fun onActivityPaused(activity: Activity) {
                    Timber.i("BestieApp - onActivityPaused - ${activity.javaClass.simpleName}")
                    if (activity is CallActivity) {
                        startCooldownJob()
                    }
                }

                override fun onActivityStopped(activity: Activity) {
                    Timber.i("BestieApp - onActivityStopped - ${activity.javaClass.simpleName}")
                    if (activity is CallActivity) {
                        startCooldownJob()
                    }
                    if (activity is CallActivity) {
                        isCallRunning = false
                    }
                    if (activity is IncomingCallActivity) {
                        hasIncomingCall = false
                    }
                }

                override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}

                override fun onActivityDestroyed(activity: Activity) {}
            }
        )
    }

    private fun initMMKV() {
        MMKV.initialize(this)
        Timber.tag(APP_START).i("initMMKV")
    }

    private fun initRemoteConfig() {
        remoteConfig = RemoteConfig()
        Timber.tag(APP_START).i("initRemoteConfig")
    }

    private fun initAppCheck() {
        if (BuildConfig.DEBUG) {
            Firebase.appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
            Timber.tag(APP_START).i("initAppCheck")
        } else {
            Firebase.appCheck.installAppCheckProviderFactory(
                PlayIntegrityAppCheckProviderFactory.getInstance()
            )
        }
    }

    private fun initLogger() {
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
            Timber.tag(APP_START).i("initLogger for debug")
        } else {
            Timber.plant(CrashlyticsTree())
        }
    }

    private fun initAppwrite() {
        client = Client(this).setProject(BytemaskConfig.appwriteID)
        account = Account(client)
        databases = Databases(client)
        storage = Storage(client)
        Timber.tag(APP_START).i("initAppwrite")
    }

    fun logoutUser(context: Context) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                MMKV.defaultMMKV().clearAll()

                // 1. Appwrite Account (delete all sessions)
                try {
                    BestieApp.account.deleteSessions()
                } catch (e: Exception) {
                    Timber.e(e, "❌ Account clear failed")
                }

                // 2. Clear App Database (Room)
                try {
                    BestieApp.bestieDatabase.clearAllTables()
                    Timber.i("✅ Local DB cleared")
                } catch (e: Exception) {
                    Timber.e(e, "❌ DB clear failed")
                }

                // 3. Clear SharedPreferences
                try {
                    val prefs = context.getSharedPreferences(
                        context.packageName + "_preferences",
                        Context.MODE_PRIVATE
                    )
                    prefs.edit { clear() }
                    Timber.i("✅ SharedPreferences cleared")
                } catch (e: Exception) {
                    Timber.e(e, "❌ SharedPreferences clear failed")
                }

                // 4. Clear Cache
                try {
                    context.cacheDir.deleteRecursively()
                    context.externalCacheDir?.deleteRecursively()
                    Timber.i("✅ Cache cleared")
                } catch (e: Exception) {
                    Timber.e(e, "❌ Cache clear failed")
                }
                initAppwrite()
            } catch (e: Exception) {
                Timber.e(e, "❌ Logout failed")
            }
        }
    }

}
