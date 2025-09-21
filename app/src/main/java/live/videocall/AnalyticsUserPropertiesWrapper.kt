package live.videocall

import com.google.firebase.analytics.FirebaseAnalytics

object AnalyticsUserPropertiesWrapper {

  private val firebaseAnalytics by lazy { FirebaseAnalytics.getInstance(BestieApp.instance) }

  fun setUniqueID(phoneNumber: String) {
    firebaseAnalytics.setUserId(phoneNumber)
  }

  fun isNewUser(isNewUser: Boolean) {
    firebaseAnalytics.setUserProperty("is_new_user", if (isNewUser) "true" else "false")
  }

  fun isHost(isHost: Boolean) {
    firebaseAnalytics.setUserProperty("is_host", if (isHost) "true" else "false")
  }

  fun isAudioPermissionEnabled(isEnabled: Boolean) {
    firebaseAnalytics.setUserProperty("audio_permission", if (isEnabled) "true" else "false")
  }

  fun isVideoPermissionEnabled(isEnabled: Boolean) {
    firebaseAnalytics.setUserProperty("video_permission", if (isEnabled) "true" else "false")
  }

  fun isNotificationPermissionEnabled(isEnabled: Boolean) {
    firebaseAnalytics.setUserProperty("notification_permission", if (isEnabled) "true" else "false")
  }

  fun updateUserCoins(coins: Long) {
    firebaseAnalytics.setUserProperty("coins", coins.toString())
  }

  fun updateAdvertId(advertId: String) {
    firebaseAnalytics.setUserProperty("advert_id", advertId)
  }

  fun updateUserRechargeCount(rechargeCount: Long) {
    firebaseAnalytics.setUserProperty("recharge_count", rechargeCount.toString())
  }

  fun updateUserAmountSpent(amountSpent: Long) {
    firebaseAnalytics.setUserProperty("amount_spent", amountSpent.toString())
  }

  fun selectedLanguage(language: String) {
    firebaseAnalytics.setUserProperty("preferred_language", language)
  }

  fun selectedGender(gender: String) {
    firebaseAnalytics.setUserProperty("selected_gender", gender)
  }

  fun setName(name: String) {
    firebaseAnalytics.setUserProperty("name", name)
  }
}
