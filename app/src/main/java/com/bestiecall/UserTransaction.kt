package com.bestiecall

import androidx.annotation.Keep
import com.google.gson.annotations.SerializedName

@Keep
data class UserTransaction(
  @SerializedName("id") val id: String,
  @SerializedName("amount") val amount: Int,
  @SerializedName("status") val status: String,
  @SerializedName("coins") val coins: String,
  @SerializedName("\$createdAt") val createdAtTimestamp: String,
)
