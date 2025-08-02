package com.bestiecall

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.Keep
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.fragment.app.Fragment
import com.bestiecall.IntroUtil.sendSupportEmailViaMailto
import com.bestiecall.app.BuildConfig
import com.bestiecall.app.R

class ProfileFragment : Fragment() {

  private lateinit var tvAppVersion: TextView
  private lateinit var tvName: TextView
  private lateinit var ivImage: ImageView
  private lateinit var walletLayout: ConstraintLayout
  private lateinit var languageLayout: ConstraintLayout
  private lateinit var helpLayout: ConstraintLayout
  private lateinit var policyLayout: ConstraintLayout
  private lateinit var termsLayout: ConstraintLayout
  private lateinit var deleteLayout: ConstraintLayout

  companion object {
    @JvmStatic fun newInstance() = ProfileFragment()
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
    termsLayout = view.findViewById(R.id.termsLayout)
    deleteLayout = view.findViewById(R.id.deleteLayout)

    deleteLayout.setOnClickListener {
      IntroUtil.openUrlInBrowser(requireContext(), "https://www.bestiecall.com/accountdeletion")
    }

    languageLayout.setOnClickListener { LanguageActivity.start(requireContext()) }

    walletLayout.setOnClickListener { TransactionsActivity.start(requireContext()) }

    policyLayout.setOnClickListener {
      IntroUtil.openUrlInBrowser(requireContext(), "https://www.bestiecall.com/privacypolicy")
    }

    termsLayout.setOnClickListener {
      IntroUtil.openUrlInBrowser(requireContext(), "https://www.bestiecall.com/tnc")
    }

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
          packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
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

  private fun getBuildType(): String {
    return try {
      val field = BuildConfig::class.java.getField("BUILD_TYPE")
      field.get(null) as String
    } catch (e: Exception) {
      "unknown"
    }
  }
}
