package com.bestiecall

import androidx.annotation.Keep
import com.google.gson.annotations.SerializedName

@Keep
data class Earnings(
  @SerializedName("id") val id: String,
  @SerializedName("beneficiary_vpa") val beneficiaryVpa: String,
  @SerializedName("withdrawal_amount") val amount: Int,
  @SerializedName("status") var status: String,
  @SerializedName("transfer_id") val transferId: String,
  @SerializedName("\$createdAt") val createdAtTimestamp: String,
)
