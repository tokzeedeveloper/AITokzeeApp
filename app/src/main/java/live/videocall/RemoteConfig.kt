package live.videocall

import com.google.firebase.ktx.Firebase
import com.google.firebase.remoteconfig.ConfigUpdate
import com.google.firebase.remoteconfig.ConfigUpdateListener
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigException
import com.google.firebase.remoteconfig.get
import com.google.firebase.remoteconfig.ktx.remoteConfig
import com.google.firebase.remoteconfig.ktx.remoteConfigSettings
import com.tencent.mmkv.MMKV
import live.videocall.chat.R
import timber.log.Timber

class RemoteConfig {

  private lateinit var remoteConfig: FirebaseRemoteConfig

  fun init(callback: (hasFetchedSuccessfully: Boolean) -> Unit) {
    remoteConfig = Firebase.remoteConfig
    val configSettings = remoteConfigSettings {}

    remoteConfig.setConfigSettingsAsync(configSettings)
    remoteConfig.setDefaultsAsync(R.xml.remote_config_defaults)

    fetchConfig(callback)
    listenConfigChanges()
  }

  private fun listenConfigChanges() {
    remoteConfig.addOnConfigUpdateListener(
      object : ConfigUpdateListener {
        override fun onUpdate(configUpdate: ConfigUpdate) {
          Timber.tag(LoggingConstants.REMOTE_CONFIG)
            .i("Remote config real-time update: ${configUpdate.updatedKeys}")
        }

        override fun onError(error: FirebaseRemoteConfigException) {
          Timber.e(error)
        }
      }
    )
  }

  private fun fetchConfig(callback: (hasFetchedSuccessfully: Boolean) -> Unit) {
    remoteConfig.fetchAndActivate().addOnCompleteListener { task ->
      if (task.isSuccessful) {
        callback(true)
        Timber.tag(LoggingConstants.REMOTE_CONFIG)
          .i("Remote config fetched on: ${Thread.currentThread().name}")
      } else {
        callback(false)
        Timber.e(task.exception)
      }
      saveAppStartConfig()
      saveLanguages()
      saveCallRates()
      saveVoiceSampleConfig()
      saveModerationConfig()
      saveForceUpgradeConfig()
      saveOffsetConfig()
      saveRazorpayConfig()
    }
  }

  private fun saveOffsetConfig() {
    try {
      val forceUpgradeConfig = FirebaseRemoteConfig.getInstance()["offset_config"]
      Timber.tag(LoggingConstants.REMOTE_CONFIG)
          .i(
              """
            Offset Config: ${forceUpgradeConfig.asString()}
        """
                  .trimIndent())
      MMKV.defaultMMKV()
          .encode(RemoteConfigConstants.OFFSET_CONFIG, forceUpgradeConfig.asString())
    } catch (e: Exception) {
      Timber.e(e)
    }
  }

  private fun saveForceUpgradeConfig() {
    try {
      val forceUpgradeConfig = FirebaseRemoteConfig.getInstance()["force_upgrade"]
      Timber.tag(LoggingConstants.REMOTE_CONFIG)
        .i(
          """
            Force upgrade config: ${forceUpgradeConfig.asString()}
        """
            .trimIndent()
        )
      MMKV.defaultMMKV()
        .encode(RemoteConfigConstants.FORCE_UPGRADE_CONFIG, forceUpgradeConfig.asString())
    } catch (e: Exception) {
      Timber.e(e)
    }
  }

  private fun saveModerationConfig() {
    try {
      val moderationConfig = FirebaseRemoteConfig.getInstance()["moderation_config"]
      Timber.tag(LoggingConstants.REMOTE_CONFIG)
        .i(
          """
            Moderation config: ${moderationConfig.asString()}
        """
            .trimIndent()
        )
      MMKV.defaultMMKV()
        .encode(RemoteConfigConstants.MODERATION_CONFIG, moderationConfig.asString())
    } catch (e: Exception) {
      Timber.e(e)
    }
  }

  private fun saveVoiceSampleConfig() {
    try {
      val voiceSampleConfig = FirebaseRemoteConfig.getInstance()["voice_sample_config"]
      Timber.tag(LoggingConstants.REMOTE_CONFIG)
        .i(
          """
            Voice sample config: ${voiceSampleConfig.asString()}
        """
            .trimIndent()
        )
      MMKV.defaultMMKV().encode(RemoteConfigConstants.VOICE_SAMPLE, voiceSampleConfig.asString())
    } catch (e: Exception) {
      Timber.e(e)
    }
  }

  private fun saveCallRates() {
    try {
      val callRates = FirebaseRemoteConfig.getInstance()["call_rates"]
      Timber.tag(LoggingConstants.REMOTE_CONFIG)
        .i(
          """
            Call rates: ${callRates.asString()}
        """
            .trimIndent()
        )
      MMKV.defaultMMKV().encode(RemoteConfigConstants.CALL_RATES, callRates.asString())
    } catch (e: Exception) {
      Timber.e(e)
    }
  }

  private fun saveLanguages() {
    try {
      val languageConfig = FirebaseRemoteConfig.getInstance()["languages"]
      Timber.tag(LoggingConstants.REMOTE_CONFIG)
        .i(
          """
            Languages: ${languageConfig.asString()}
        """
            .trimIndent()
        )
      MMKV.defaultMMKV()
        .encode(RemoteConfigConstants.SUPPORTED_LANGUAGES, languageConfig.asString())
    } catch (e: Exception) {
      Timber.e(e)
    }
  }

  private fun saveAppStartConfig() {
    try {
      val appConfig = FirebaseRemoteConfig.getInstance()["app_start_config"]
      Timber.tag(LoggingConstants.REMOTE_CONFIG)
        .i(
          """
            App start config: ${appConfig.asString()}
        """
            .trimIndent()
        )
      MMKV.defaultMMKV().encode(RemoteConfigConstants.APP_START_CONFIG, appConfig.asString())
    } catch (e: Exception) {
      Timber.e(e)
    }
  }

    private fun saveRazorpayConfig() {
        try {
            val appConfig = FirebaseRemoteConfig.getInstance()["is_razorpay_enabled"]
            MMKV.defaultMMKV().encode(RemoteConfigConstants.IS_RAZORPAY_ENABLED, appConfig.asBoolean())
        } catch (e: Exception) {
            Timber.e(e)
        }
    }
}
