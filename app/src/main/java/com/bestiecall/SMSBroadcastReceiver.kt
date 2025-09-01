package com.bestiecall

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.phone.SmsRetriever
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Status
import org.greenrobot.eventbus.EventBus
import timber.log.Timber

class SMSBroadcastReceiver : BroadcastReceiver() {

    data class OTP(val otp: String)

    override fun onReceive(context: Context, intent: Intent) {
        shortToast("")
        if (SmsRetriever.SMS_RETRIEVED_ACTION == intent.action) {
            val extras = intent.extras
            val status = extras?.get(SmsRetriever.EXTRA_STATUS) as Status
            Timber.i("onReceive invoked: $status || ${extras.toString()}")
            when (status.statusCode) {
                CommonStatusCodes.SUCCESS -> {
                    val message = extras.get(SmsRetriever.EXTRA_SMS_MESSAGE) as String
                    val otp = extractOtp(message)
                    EventBus.getDefault().post(OTP(otp))
                }
                CommonStatusCodes.TIMEOUT -> {

                }
            }
        }
    }

    fun extractOtp(message: String): String {
        val regex = """\b(\d{6})\b""".toRegex()
        val matchResult = regex.find(message)
        return matchResult?.value ?: ""
    }
}

