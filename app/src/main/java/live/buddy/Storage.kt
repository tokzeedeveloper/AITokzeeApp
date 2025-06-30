package live.buddy

import com.google.gson.Gson
import com.tencent.mmkv.BuildConfig
import com.tencent.mmkv.MMKV
import java.util.Locale
import org.json.JSONObject

object Storage {

  const val LOCATION = "location"
  const val SESSION_ID = "session_id"
  const val USER_ID = "user_id"
  const val LANGUAGE = "language"
  const val GENDER = "gender"
  const val AD_ID = "ad_id"
  const val IS_HOST = "is_host"
  const val VERIFYING_HOST = "verifying_host"
  const val RECHARGE_COUNT = "recharge_count"
  const val STREAM_USER = "stream_user"
  const val STREAM_TOKEN = "stream_token"
  const val USER_NAME = "user_name"
  const val COIN_BALANCE = "coin_balance"
  const val AMOUNT_SPENT = "amount_spent"
  const val DEVICE_PERF_CLASS = "device_perf_class"
  const val PHONE_NUMBER = "phone_number"
  const val HOST_AUDIO_PRICE = "host_audio_price"
  const val HOST_VIDEO_PRICE = "host_video_price"
  const val HOST_UPI = "host_upi"

  fun getHostUpiId(): String {
    return MMKV.defaultMMKV().decodeString(HOST_UPI, null) ?: ""
  }

  fun getHostAudioPrice(): String {
    return MMKV.defaultMMKV().decodeString(HOST_AUDIO_PRICE, null) ?: "1"
  }

  fun getHostVideoPrice(): String {
    return MMKV.defaultMMKV().decodeString(HOST_VIDEO_PRICE, null) ?: "6"
  }

  fun getRechargeCount(): Int {
    val rechargeCount = MMKV.defaultMMKV().decodeLong(RECHARGE_COUNT, 0)
    if (rechargeCount == 0L) {
      return 0
    }
    return rechargeCount.toInt()
  }

  fun getModerationConfig(): List<ModerationManager.ModerationClass> {
    val moderationConfig = MMKV.defaultMMKV().decodeString(RemoteConfigConstants.MODERATION_CONFIG)
    if (moderationConfig.isNullOrEmpty()) {
      return listOf()
    }

    val json = JSONObject(moderationConfig)
    val moderationClasses = mutableListOf<ModerationManager.ModerationClass>()

    val providers = json.optJSONArray("providers")
    if (providers != null) {
      for (i in 0 until providers.length()) {
        val provider = providers.optJSONObject(i)
        val name = provider.optString("name")
        val rank = provider.optInt("rank")
        val token = provider.optString("token")
        val apiUser = provider.optString("apiUser")
        moderationClasses.add(ModerationManager.ModerationClass(name, rank, token, apiUser))
      }
    }

    return moderationClasses
  }

  fun getStreamToken(): String? {
    return MMKV.defaultMMKV().decodeString(STREAM_TOKEN, "")
  }

  fun isHost(): Boolean {
    return MMKV.defaultMMKV().decodeBool(IS_HOST, false)
  }

  fun isVerifyingHost(): Boolean {
    return MMKV.defaultMMKV().decodeBool(VERIFYING_HOST, false)
  }

  fun getAmountSpent(): Long {
    return MMKV.defaultMMKV().decodeLong(AMOUNT_SPENT, 0)
  }

  fun getDevicePerfClass(): Int {
    return MMKV.defaultMMKV().decodeInt(DEVICE_PERF_CLASS, 0)
  }

  fun getVoiceSampleHint(selectedLanguage: String): Pair<String, String> {
    val voiceSampleConfig = MMKV.defaultMMKV().decodeString(RemoteConfigConstants.VOICE_SAMPLE)
    if (voiceSampleConfig.isNullOrEmpty()) {
      return Pair("", "")
    }

    val json = JSONObject(voiceSampleConfig.toString())
    val language =
      json.optJSONObject(selectedLanguage.toLowerCase(Locale.ROOT)) ?: return Pair("", "")

    val header = language.optString("header")
    val question = language.optString("question")

    return Pair(header, question)
  }

  fun hasToForceUpgradeForHost(): Boolean {
    val forceUpgradeConfig =
      MMKV.defaultMMKV().decodeString(RemoteConfigConstants.FORCE_UPGRADE_CONFIG)
    if (forceUpgradeConfig.isNullOrEmpty()) {
      return false
    }

    val json = JSONObject(forceUpgradeConfig.toString())
    val minVersionForHost = json.optLong("min_version_for_host")
    val isForcedForHost = json.optBoolean("is_forced_for_host")

    return isForcedForHost && (live.buddycall.chat.BuildConfig.VERSION_CODE < minVersionForHost)
  }

  fun hasToForceUpgradeForUser(): Boolean {
    val forceUpgradeConfig =
      MMKV.defaultMMKV().decodeString(RemoteConfigConstants.FORCE_UPGRADE_CONFIG)
    if (forceUpgradeConfig.isNullOrEmpty()) {
      return false
    }

    val json = JSONObject(forceUpgradeConfig.toString())
    val minVersionForUser = json.optLong("min_version_for_user")
    val isForcedForUser = json.optBoolean("is_forced_for_user")

    return isForcedForUser && (live.buddycall.chat.BuildConfig.VERSION_CODE < minVersionForUser)
  }

  fun isCallRecordingEnabled(): Boolean {
    val appStartupConfig = MMKV.defaultMMKV().decodeString(RemoteConfigConstants.APP_START_CONFIG)
    if (appStartupConfig.isNullOrEmpty()) {
      return false
    }
    val json = JSONObject(appStartupConfig.toString())
    return json.optBoolean("call_recording")
  }

  fun isRazorPayEnabled(): Boolean {
    return MMKV.defaultMMKV().decodeBool(RemoteConfigConstants.IS_RAZORPAY_ENABLED, false)
  }

  fun getFeedSize(): Int {
    val appStartupConfig = MMKV.defaultMMKV().decodeString(RemoteConfigConstants.APP_START_CONFIG)
    if (appStartupConfig.isNullOrEmpty()) {
      return 100
    }
    val json = JSONObject(appStartupConfig.toString())
    return json.optInt("active_hosts_size", 100)
  }

  fun getRandomCallWaitTime(): Long {
    val appStartupConfig = MMKV.defaultMMKV().decodeString(RemoteConfigConstants.APP_START_CONFIG)
    if (appStartupConfig.isNullOrEmpty()) {
      return 1000
    }
    val json = JSONObject(appStartupConfig.toString())
    return json.optLong("random_call_wait_time", 1000)
  }

  fun getUnavailableHostsSize(): Int {
    val appStartupConfig = MMKV.defaultMMKV().decodeString(RemoteConfigConstants.APP_START_CONFIG)
    if (appStartupConfig.isNullOrEmpty()) {
      return 15
    }
    val json = JSONObject(appStartupConfig.toString())
    return json.optInt("unavailable_hosts_size", 15)
  }

  fun getRandomLimit(): Int {
    val appStartupConfig = MMKV.defaultMMKV().decodeString(RemoteConfigConstants.APP_START_CONFIG)
    if (appStartupConfig.isNullOrEmpty()) {
      return 15
    }
    val json = JSONObject(appStartupConfig.toString())
    return json.optInt("random_try_limit", 15)
  }

  fun getMinAudioBalance(): Int {
    val appStartupConfig = MMKV.defaultMMKV().decodeString(RemoteConfigConstants.APP_START_CONFIG)
    if (appStartupConfig.isNullOrEmpty()) {
      return 2
    }
    val json = JSONObject(appStartupConfig.toString())
    return json.optInt("min_audio_balance", 2)
  }

  fun getMinVideoBalance(): Int {
    val appStartupConfig = MMKV.defaultMMKV().decodeString(RemoteConfigConstants.APP_START_CONFIG)
    if (appStartupConfig.isNullOrEmpty()) {
      return 2
    }
    val json = JSONObject(appStartupConfig.toString())
    return json.optInt("min_video_balance", 2)
  }

  fun getMinCallDurationForUser(): Int {
    val appStartupConfig = MMKV.defaultMMKV().decodeString(RemoteConfigConstants.APP_START_CONFIG)
    if (appStartupConfig.isNullOrEmpty()) {
      return 10
    }
    val json = JSONObject(appStartupConfig.toString())
    return json.optInt("min_call_duration_user", 10)
  }

  fun getMinCallDurationForHost(): Int {
    val appStartupConfig = MMKV.defaultMMKV().decodeString(RemoteConfigConstants.APP_START_CONFIG)
    if (appStartupConfig.isNullOrEmpty()) {
      return 60
    }
    val json = JSONObject(appStartupConfig.toString())
    return json.optInt("min_call_duration_host", 60)
  }

  fun getDidNotPickFrequency(): Int {
    val appStartupConfig = MMKV.defaultMMKV().decodeString(RemoteConfigConstants.APP_START_CONFIG)
    if (appStartupConfig.isNullOrEmpty()) {
      return 5
    }
    val json = JSONObject(appStartupConfig.toString())
    return json.optInt("did_not_pick_frequency", 5)
  }

  fun isTruecallerEnabled(): Boolean {
    val appStartupConfig = MMKV.defaultMMKV().decodeString(RemoteConfigConstants.APP_START_CONFIG)
    if (appStartupConfig.isNullOrEmpty()) {
      return false
    }
    val json = JSONObject(appStartupConfig.toString())
    return json.optBoolean("truecaller_enabled", false)
  }

  fun shouldCreditFromFE(): Boolean {
    val appStartupConfig = MMKV.defaultMMKV().decodeString(RemoteConfigConstants.APP_START_CONFIG)
    if (appStartupConfig.isNullOrEmpty()) {
      return true
    }
    val json = JSONObject(appStartupConfig.toString())
    return json.optBoolean("writer_enabled", true)
  }

  fun getMaxCallDuration(callType: String): Long {
    val coinBalance = getCoinBalance()
    val audioPrice = getAudioPrice()
    val videoPrice = getVideoPrice()

    val durationMinutes =
      if (callType == "audio") {
        coinBalance / audioPrice
      } else {
        coinBalance / videoPrice
      }

    return durationMinutes * 60
  }

  fun hasMinAudioBalance(): Boolean {
    val coinBalance = getCoinBalance()
    val audioPrice = getAudioPrice()

    return coinBalance >= (audioPrice * getMinAudioBalance())
  }

  fun hasMinVideoBalance(): Boolean {
    val coinBalance = getCoinBalance()
    val videoPrice = getVideoPrice()

    return coinBalance >= (videoPrice * getMinVideoBalance())
  }

  private fun getCoinBalance(): Long {
    val coinBalance = MMKV.defaultMMKV().decodeLong(COIN_BALANCE, 0)
    if (coinBalance == 0L) {
      return 0
    }
    return coinBalance
  }

  fun isFemaleUser(): Boolean {
    val gender = MMKV.defaultMMKV().decodeString(GENDER, "")
    return gender == "female"
  }

  fun getUserId(): String {
    val userId = MMKV.defaultMMKV().decodeString(USER_ID, "")
    if (userId.isNullOrEmpty()) {
      return ""
    }
    return userId
  }

  fun getAdvertisingId(): String {
    val advertId = MMKV.defaultMMKV().decodeString(AD_ID, "")
    if (advertId.isNullOrEmpty()) {
      return ""
    }
    return advertId
  }

  fun getStreamUser(): StreamClient.StreamUser? {
    val streamUser = MMKV.defaultMMKV().decodeString(STREAM_USER, "")
    if (streamUser.isNullOrEmpty()) {
      return null
    }
    return Gson().fromJson(streamUser, StreamClient.StreamUser::class.java)
  }

  fun getVideoPrice(): Int {
    val callRates = MMKV.defaultMMKV().decodeString(RemoteConfigConstants.CALL_RATES)
    if (callRates.isNullOrEmpty()) {
      return 80
    }

    val json = JSONObject(callRates)
    return json.optInt("video")
  }

  fun getAudioPrice(): Int {
    val callRates = MMKV.defaultMMKV().decodeString(RemoteConfigConstants.CALL_RATES)
    if (callRates.isNullOrEmpty()) {
      return 15
    }

    val json = JSONObject(callRates)
    return json.optInt("audio")
  }

  fun isOffsetEnabled(): Boolean {
    val offsetConfig = MMKV.defaultMMKV().decodeString(RemoteConfigConstants.OFFSET_CONFIG)
    if (offsetConfig.isNullOrEmpty()) {
      return false
    }

    val json = JSONObject(offsetConfig)
    return json.optBoolean("enabled")
  }

  fun getStartOffset(): Long {
    val offsetConfig = MMKV.defaultMMKV().decodeString(RemoteConfigConstants.OFFSET_CONFIG)
    if (offsetConfig.isNullOrEmpty()) {
      return 0
    }

    val json = JSONObject(offsetConfig)
    return json.optLong("start_value", 0)
  }

  fun getEndOffset(): Long {
    val offsetConfig = MMKV.defaultMMKV().decodeString(RemoteConfigConstants.OFFSET_CONFIG)
    if (offsetConfig.isNullOrEmpty()) {
      return 0
    }

    val json = JSONObject(offsetConfig)
    return json.optLong("end_value", 0)
  }

  fun getSupportedLanguages(): List<Language> {
    val languages = MMKV.defaultMMKV().decodeString(RemoteConfigConstants.SUPPORTED_LANGUAGES)
    if (languages.isNullOrEmpty()) {
      return listOf()
    }

    val json = JSONObject(languages)
    val supportedLanguages = mutableListOf<Language>()

    for (key in json.keys()) {
      if (json.optInt(key) == 1) {
        supportedLanguages.add(Language(name = key))
      }
    }

    return supportedLanguages
  }

  fun hasToCheckAvailability(): Boolean {
   return MMKV.defaultMMKV().decodeBool("check_host_availability", false)
  }

  fun getUserName(): String {
    val userName = MMKV.defaultMMKV().decodeString(USER_NAME)
    if (userName.isNullOrEmpty()) {
      return ""
    }
    return userName.capitalize(Locale.ROOT)
  }

  fun getUserPhoneNumber(): String {
    val userPhoneNumber = MMKV.defaultMMKV().decodeString(PHONE_NUMBER)
    if (userPhoneNumber.isNullOrEmpty()) {
      return ""
    }
    return userPhoneNumber
  }

  fun getUserBalance(): Long {
    val userBalance = MMKV.defaultMMKV().decodeLong(COIN_BALANCE, 0)
    if (userBalance == 0L) {
      return 0
    }
    return userBalance
  }

  fun getGender(): String {
    return MMKV.defaultMMKV().decodeString(Storage.GENDER, "") ?: ""
  }

  fun getSessionId(): String {
    return MMKV.defaultMMKV().decodeString(Storage.SESSION_ID, "") ?: ""
  }

  fun getSelectedLanguage(): String {
    return MMKV.defaultMMKV().decodeString(Storage.LANGUAGE, "") ?: ""
  }

  fun getCallTimeout(): Int {
    val callTimeout = MMKV.defaultMMKV().decodeLong(RemoteConfigConstants.CALL_TIMEOUT)
    if (callTimeout == 0L) {
      return 15000
    }
    return callTimeout.toInt()
  }
}
