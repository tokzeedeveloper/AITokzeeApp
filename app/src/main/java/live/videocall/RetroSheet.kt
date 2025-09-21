package live.videocall

import com.github.theapache64.retrosheet.RetrosheetInterceptor
import com.github.theapache64.retrosheet.annotations.Write
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import live.videocall.chat.BuildConfig
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import timber.log.Timber

class RetroSheet {

  private val retrosheetInterceptor =
    RetrosheetInterceptor.Builder()
      .setLogging(false)
      .addSheet("Call Logs", "CallDate", "RoomID", "CallType","HostName", "Duration", "AudioRate", "VideoRate", "DurationInSec", "Language", "AppVersion",
        "CallStartTime","CallEndTime","IsFromRandom","UserName","UserID", "UserCoinsSpent","HostAmountEarned")
      .addForm(
        "CallLogs",
        "https://docs.google.com/forms/d/e/1FAIpQLSfW8rbcL8p0UMr_E9ZueaCletA8M9r2lgA3WeivBhYLMGqSGA/viewform", // form link
      )
      .build()

  private val okHttpClient =
    OkHttpClient.Builder()
      .addInterceptor(retrosheetInterceptor) // and attach the interceptor
      .build()

  private val moshi: Moshi = Moshi.Builder().build()

  private val retrofit: Retrofit =
    Retrofit.Builder()
      // with baseUrl as sheet's public URL
      .baseUrl(
        "https://docs.google.com/spreadsheets/d/1T-GsZHpjAxamj7O7Nwdryi6OKNTKJeRKeh7OIqFZkAA/"
      ) // Sheet's public URL
      // and attach previously created OkHttpClient
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()

  // Now create the API interface
  private val apiInterface: ApiInterface = retrofit.create(ApiInterface::class.java)

  suspend fun addCallLog(callLogs: CallLogs) {
    try {
      Timber.d("CallLogs: $callLogs")
      if (!BuildConfig.DEBUG) {
        apiInterface.addCallLog(callLogs)
      }
    } catch (exception: Exception) {
      Timber.e(exception)
    }
  }
}

interface ApiInterface {
  @Write @POST("https://docs.google.com/spreadsheets/d/1T-GsZHpjAxamj7O7Nwdryi6OKNTKJeRKeh7OIqFZkAA/CallLogs") suspend fun addCallLog(@Body callRecord: CallLogs): CallLogs
}

@JsonClass(generateAdapter = true)
data class CallLogs(
  @Json(name = "CallDate") val date: String,
  @Json(name = "RoomID") val roomId: String,
  @Json(name = "CallType") val callType: String,
  @Json(name = "HostName") val hostName: String,
  @Json(name = "Duration") val duration: String,
  @Json(name = "AudioRate") val audioRate: String,
  @Json(name = "VideoRate") val videoRate: String,
  @Json(name = "DurationInSec") val durationInSec: String,
  @Json(name = "Language") val language: String,
  @Json(name = "AppVersion") val appVersion: String,
  @Json(name = "CallStartTime") val callStartTime: String,
  @Json(name = "CallEndTime") val callEndTime: String,
  @Json(name = "IsFromRandom") val isFromRandom: String,
  @Json(name = "UserName") val userName: String,
  @Json(name = "UserID") val userID: String,
  @Json(name = "UserCoinsSpent") val userCoinsSpent: String,
  @Json(name = "HostAmountEarned") val hostAmountEarned: String,
)
