package live.videocall

import androidx.annotation.Keep
import com.google.gson.annotations.SerializedName

@Keep
data class Bookings(
  @SerializedName("id") val id: String?,
  @SerializedName("status") val status: String?,
  @SerializedName("user_id") val userId: String?,
  @SerializedName("host_id") val hostId: String?,
  @SerializedName("call_type") val callType: String?,
  @SerializedName("user_name") val userName: String?,
  @SerializedName("duration") val duration: String?,
  @SerializedName("user_joined") val hasUserJoined: Boolean?,
  @SerializedName("host_joined") val hasHostJoined: Boolean?,
  @SerializedName("host_amount") val hostEarnings: String?,
  @SerializedName("\$createdAt") val createdAtTimestamp: String?,
  @SerializedName("\$updatedAt") val updatedAtTimestamp: String?,
)
