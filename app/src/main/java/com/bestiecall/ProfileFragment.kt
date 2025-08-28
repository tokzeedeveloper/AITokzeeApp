package com.bestiecall

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.annotation.Keep
import androidx.fragment.app.Fragment
import com.bestiecall.IntroUtil.sendSupportEmailViaMailto
import com.bestiecall.app.BuildConfig
import com.bestiecall.app.R
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.tencent.mmkv.MMKV
import io.appwrite.services.Account
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import timber.log.Timber
import androidx.core.content.edit

class ProfileFragment : Fragment() {

    private lateinit var tvAppVersion: TextView
    private lateinit var tvName: TextView
    private lateinit var ivImage: ImageView
    private lateinit var walletLayout: LinearLayout
    private lateinit var languageLayout: LinearLayout
    private lateinit var helpLayout: LinearLayout
    private lateinit var policyLayout: LinearLayout
    private lateinit var termsLayout: LinearLayout
    private lateinit var logoutLayout: LinearLayout
    private var logoutBottomSheet: BottomSheetDialog? = null
    private lateinit var rootView: ScrollView

    companion object {
        @JvmStatic
        fun newInstance() = ProfileFragment()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val view = inflater.inflate(R.layout.fragment_profile, container, false)
        tvAppVersion = view.findViewById(R.id.tvAppVersion)
        tvName = view.findViewById(R.id.tvName)
        ivImage = view.findViewById(R.id.ivImage)
        walletLayout = view.findViewById(R.id.walletLayout)
        languageLayout = view.findViewById(R.id.languageLayout)
        helpLayout = view.findViewById(R.id.helpLayout)
        policyLayout = view.findViewById(R.id.policyLayout)
        logoutLayout = view.findViewById(R.id.logoutLayout)
        rootView = view.findViewById(R.id.profile)

        logoutLayout.setOnClickListener {
            showImageWelcomeOffer()
            /*IntroUtil.openUrlInBrowser(
                requireContext(),
                "https://www.bestiecall.com/accountdeletion"
            )*/
        }

        languageLayout.setOnClickListener { LanguageActivity.start(requireContext()) }

        walletLayout.setOnClickListener { TransactionsActivity.start(requireContext()) }

        policyLayout.setOnClickListener {
            IntroUtil.openUrlInBrowser(requireContext(), "https://www.bestiecall.com/privacypolicy")
        }

        /*termsLayout.setOnClickListener {
          IntroUtil.openUrlInBrowser(requireContext(), "https://www.bestiecall.com/tnc")
        }*/

        helpLayout.setOnClickListener {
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

        tvName.text = Storage.getUserName()

        if (Storage.isFemaleUser()) {
            ivImage.setImageResource(R.drawable.host_avt_1)
        } else {
            ivImage.setImageResource(R.drawable.ic_male_profile)
        }

        val appVersion = getAppVersion(requireContext())
        tvAppVersion.text = "v${appVersion.versionCode} - ${appVersion.buildType.capitalize()}"
        return view
    }

    @Keep
    data class AppVersion(val versionName: String, val versionCode: Long, val buildType: String)

    private fun getAppVersion(context: Context): AppVersion {
        try {
            val packageManager = context.packageManager
            val packageName = context.packageName

            val packageInfo =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    packageManager.getPackageInfo(
                        packageName,
                        PackageManager.PackageInfoFlags.of(0)
                    )
                } else {
                    @Suppress("DEPRECATION") packageManager.getPackageInfo(packageName, 0)
                }

            val versionCode =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    packageInfo.longVersionCode
                } else {
                    @Suppress("DEPRECATION") packageInfo.versionCode.toLong()
                }

            val buildType = getBuildType()

            return AppVersion(
                versionName = packageInfo.versionName ?: "unknown",
                versionCode = versionCode,
                buildType = buildType,
            )
        } catch (e: PackageManager.NameNotFoundException) {
            throw e
        }
    }

    private fun showImageWelcomeOffer() {
        logoutBottomSheet?.let {
            if (it.isShowing) {
                return
            }
        }

        logoutBottomSheet = BottomSheetDialog(requireActivity())
        logoutBottomSheet?.setContentView(R.layout.bottom_sheet_logout)

        val btnLogout = logoutBottomSheet?.findViewById<ButtonLoading>(R.id.btnLogout)

        if (!requireActivity().isFinishing) {
            logoutBottomSheet?.show()
        }

        btnLogout?.setOnClickListener {
            logoutBottomSheet?.dismiss()
            logoutUser(requireActivity())
            AppLoadingActivity.start(requireActivity())
            requireActivity().finishAffinity()
        }

        logoutBottomSheet?.setOnDismissListener {
            rootView.animate().alpha(1f).setDuration(1000).start()
        }
        rootView.animate().alpha(0.5f).setDuration(1000).start()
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

            } catch (e: Exception) {
                Timber.e(e, "❌ Logout failed")
            }
        }
    }

    private fun getBuildType(): String {
        return try {
            val field = BuildConfig::class.java.getField("BUILD_TYPE")
            field.get(null) as String
        } catch (e: Exception) {
            "unknown"
        }
    }
}
