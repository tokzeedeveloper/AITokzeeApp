package live.videocall

import android.app.Activity
import android.os.Bundle
import androidx.annotation.Keep
import com.google.firebase.crashlytics.ktx.crashlytics
import com.google.firebase.ktx.Firebase
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import com.tencent.mmkv.MMKV
import io.appwrite.Query
import io.appwrite.extensions.toJson
import live.videocall.BestieApp.Companion.account
import live.videocall.BestieApp.Companion.databases
import live.videocall.chat.BytemaskConfig
import org.json.JSONObject

object UserManager {

  private var user: User? = null

  @Keep
  data class Host(
    @SerializedName("name") var name: String = "",
    @SerializedName("id") var id: String = "",
    @SerializedName("desc") var desc: String = "",
    @SerializedName("avatar") var avatar: String = "",
    @SerializedName("online") var online: Boolean = false,
    @SerializedName("is_verified") var isVerified: Boolean = false,
    @SerializedName("balance") var balance: Long = 0,
    @SerializedName("times_did_not_pick") var timesDidNotPick: Long = 0,
    @SerializedName("interests") var interests: String = "",
    @SerializedName("busy") var busy: Boolean = false,
    @SerializedName("language") var language: String = "",
    @SerializedName("app_version") var appVersion: String = "",
    @SerializedName("call_token") var streamToken: String = "",
    @SerializedName("upi_id") var upiId: String = "",
    @SerializedName("total_earnings") var totalEarnings: Long = 0,
    @SerializedName("total_talk_time") var totalTalkTime: Long = 0,
    @SerializedName("audio_price") var audioPrice: Long = 0,
    @SerializedName("video_price") var videoPrice: Long = 0,
    @SerializedName("total_calls_attended") var totalCallsAttended: Long = 0,
    @SerializedName("total_missed_calls") var totalMissedCalls: Long = 0,
    @SerializedName("total_calls_rejected") var totalCallsRejected: Long = 0,
    @SerializedName("audio_enabled") var audioEnabled: Boolean = false,
    @SerializedName("video_enabled") var videoEnabled: Boolean = false,
  ) {
    fun getTalkTimeInMin(): String {
      val totalMinutes = totalTalkTime / 60 // Convert milliseconds to minutes
      val hours = totalMinutes / 60 // Calculate hours
      val minutes = totalMinutes % 60 // Calculate remaining minutes

      return when {
        totalTalkTime == 0L -> "0 min"
        totalMinutes < 1 -> "Less than 1min"
        hours > 0 -> "${hours}h ${minutes}m" // Format for durations greater than 60 minutes
        else -> "$totalMinutes min"
      }
    }
  }

  @Keep
  data class User(
    @SerializedName("name") var name: String = "",
    @SerializedName("id") var id: String = "",
    @SerializedName("balance") var balance: Long = 0,
    @SerializedName("language") var language: String = "",
    @SerializedName("gender") var gender: String = "",
    @SerializedName("app_version") var appVersion: String = "",
    @SerializedName("amount_spent") var amountSpent: Long = 0,
    @SerializedName("coins_spent") var coinsSpent: Long = 0,
    @SerializedName("recharge_count") var rechargeCount: Long = 0,
    @SerializedName("call_token") var streamToken: String = "",
    @SerializedName("advert_id") var advertisementId: String = "",
  )

  suspend fun updateUserCoins(
    orderID: String,
    userId: String,
    coins: Long,
    packageAmount: Long,
    packageId: String,
    packageHighlightText: String,
  ) {
    val currentUser =
      databases.listDocuments(
        databaseId = BytemaskConfig.databaseID,
        collectionId = BytemaskConfig.usersCollectionID,
        queries = listOf(Query.equal("id", userId)),
      )

    currentUser.documents.firstOrNull()?.let {
      val currentCoins = it.data["balance"] as Long
      val totalCoins = it.data["total_coins_accumulated"] as Long
      val rechargeCount = it.data["recharge_count"] as Long
      val currentAmountSpent = it.data["amount_spent"] as Long

      val newCoins = currentCoins + coins
      val newRechargeCount = rechargeCount + 1
      val newAmountSpent = currentAmountSpent + packageAmount
      val newTotalCoins = totalCoins + coins

      AnalyticsUserPropertiesWrapper.updateUserCoins(newCoins)
      AnalyticsUserPropertiesWrapper.updateUserRechargeCount(newRechargeCount)
      AnalyticsUserPropertiesWrapper.updateUserAmountSpent(newAmountSpent)

      AnalyticsWrapper.logPurchaseEvent(
        orderID = orderID,
        packageId = packageId,
        packageType = packageHighlightText,
        packageCoins = coins,
        packagePrice = packageAmount,
        amountSpent = newAmountSpent,
      )

      if (Storage.shouldCreditFromFE()) {
        databases.updateDocument(
          databaseId = BytemaskConfig.databaseID,
          collectionId = BytemaskConfig.usersCollectionID,
          documentId = userId,
          data =
            mapOf(
              "balance" to newCoins,
              "recharge_count" to newRechargeCount,
              "amount_spent" to newAmountSpent,
              "total_coins_accumulated" to newTotalCoins,
            ),
        )
      }
    }
  }

  suspend fun getCurrentUser(): User? {
    val userId = Storage.getUserId()
    val currentUser =
      databases.listDocuments(
        databaseId = BytemaskConfig.databaseID,
        collectionId = BytemaskConfig.usersCollectionID,
        queries = listOf(Query.equal("id", userId)),
      )

    val appwriteUser = currentUser.documents.firstOrNull()?.data?.toJson()
    user = Gson().fromJson(appwriteUser, User::class.java)

    val parameters =
      Bundle().apply {
        putLong("recharge_count", user?.rechargeCount ?: 0)
        putLong("amount_spent", user?.amountSpent ?: 0)
        putLong("coins", user?.balance ?: 0)
      }

    user?.let {
      if (!MMKV.defaultMMKV().containsKey(Storage.STREAM_USER)) {
        val streamUser = StreamClient.StreamUser(it.id, it.name, "", it.streamToken)
        MMKV.defaultMMKV().encode(Storage.STREAM_USER, streamUser.toJson())
        MMKV.defaultMMKV().encode(Storage.STREAM_TOKEN, it.streamToken)
        StreamClient.createAndInit()
      }
    }

    MMKV.defaultMMKV().encode(Storage.RECHARGE_COUNT, user?.rechargeCount ?: 0)
    MMKV.defaultMMKV().encode(Storage.USER_NAME, user?.name)
    MMKV.defaultMMKV().encode(Storage.COIN_BALANCE, user?.balance ?: 0)
    MMKV.defaultMMKV().encode(Storage.AMOUNT_SPENT, user?.amountSpent ?: 0)
    AnalyticsUserPropertiesWrapper.setName(user?.name ?: "")
    AnalyticsWrapper.setDefaultEvents(parameters)
    return user
  }

  suspend fun getCurrentHost(): Host {
    val userId = Storage.getUserId()

    val currentHost =
      databases.listDocuments(
        databaseId = BytemaskConfig.databaseID,
        collectionId = BytemaskConfig.hostsCollectionID,
        queries = listOf(Query.equal("id", userId)),
      )

    val appwriteHost = currentHost.documents.firstOrNull()?.data?.toJson()
    val host = Gson().fromJson(appwriteHost, Host::class.java)
    MMKV.defaultMMKV().encode(Storage.USER_NAME, host?.name)
    MMKV.defaultMMKV().encode(Storage.HOST_AUDIO_PRICE, host?.audioPrice.toString())
    MMKV.defaultMMKV().encode(Storage.HOST_VIDEO_PRICE, host?.videoPrice.toString())

    MMKV.defaultMMKV().encode(Storage.LANGUAGE, host.language)
    if (!MMKV.defaultMMKV().containsKey(Storage.STREAM_USER)) {
      val streamUser = StreamClient.StreamUser(host.id, host.name, "", host.streamToken)
      MMKV.defaultMMKV().encode(Storage.STREAM_USER, streamUser.toJson())
      MMKV.defaultMMKV().encode(Storage.STREAM_TOKEN, host.streamToken)
      StreamClient.createAndInit()
    }
    AnalyticsUserPropertiesWrapper.setName(host?.name ?: "")

    return host
  }

  suspend fun validateAndNavigate(phoneNumber: String, response: String, context: Activity, isTruecaller: Boolean = false) {
    val jsonObject = JSONObject(response)
    val secret = jsonObject.getString("token")
    val userId = jsonObject.getString("id")

    val session = account.createSession(userId = userId, secret = secret)
    MMKV.defaultMMKV().encode(Storage.SESSION_ID, session.id)
    MMKV.defaultMMKV().encode(Storage.USER_ID, userId)
    MMKV.defaultMMKV().encode(Storage.PHONE_NUMBER, phoneNumber)

    Firebase.crashlytics.setUserId(userId)

    AnalyticsWrapper.loginSuccessfulEvent(phoneNumber)
    AnalyticsUserPropertiesWrapper.setUniqueID(userId)

    if (jsonObject.has("user")) {
      val isNewUser = jsonObject.optBoolean("newUser")
      val userObject = jsonObject.optJSONObject("user")

      val gender = userObject?.optString("gender") ?: ""
      val language = userObject?.optString("language") ?: ""

      MMKV.defaultMMKV().encode(Storage.GENDER, gender)
      MMKV.defaultMMKV().encode(Storage.LANGUAGE, language)

      if (gender.isEmpty() || gender == "null") {
        GenderActivity.start(context)
      } else if (language.isEmpty() || language == "null") {
        LanguageActivity.start(context)
      } else {
        Dashboard.start(context)
      }

      CallLogsSender.loginMessage("Login Successful as User - $phoneNumber", "New user: $isNewUser || Truecaller: $isTruecaller")
      AnalyticsUserPropertiesWrapper.isNewUser(isNewUser)
      context.finish()
    } else {
      MMKV.defaultMMKV().encode(Storage.IS_HOST, true)
      AnalyticsUserPropertiesWrapper.isHost(true)

      val hostObject = jsonObject.optJSONObject("host")
      val isVerified = hostObject?.optBoolean("is_verified") ?: false


      CallLogsSender.loginMessage(
        "Login Successful as Host - $phoneNumber",
        "Truecaller: $isTruecaller || Is verified: $isVerified",
      )

      if (!isVerified) {
        MMKV.defaultMMKV().encode(Storage.VERIFYING_HOST, true)
        HostVerifyActivity.start(context)
      } else {
        HostDashboard.start(context)
      }

      context.finish()
    }
  }
}
