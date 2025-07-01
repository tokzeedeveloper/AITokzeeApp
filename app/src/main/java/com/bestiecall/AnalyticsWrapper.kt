package com.bestiecall

import android.os.Bundle
import androidx.core.os.bundleOf
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.logEvent
import com.posthog.PostHog
import java.util.Currency

object AnalyticsWrapper {

  private const val LOGIN_INITIATED = "login_initiated_cta"
  private const val LOGIN_TRUECALLER_VIEWED = "login_truecaller_viewed"
  private const val LOGIN_SUCCESSFUL = "login_successful"
  private const val LOGIN_TRUECALLER_SUCCESSFUL = "login_truecaller_successful"
  private const val LOGIN_FAILED = "login_failed"
  private const val PHONE_NUMBER_PREFILL = "phone_number_prefill"
  private const val INVALID_PHONE_NUMBER = "invalid_phone_number"
  private const val CLICKED_TNC = "clicked_tnc"
  private const val CLICKED_RESEND_OTP = "clicked_resend_otp"
  private const val PURCHASED_PACKAGE = "purchased_package"
  private const val PHONE_NUMBER = "phone_number"

  private val firebaseAnalytics by lazy { FirebaseAnalytics.getInstance(BestieApp.instance) }

  fun logPurchaseEvent(
    orderID: String,
    packageId: String,
    packagePrice: Long,
    packageCoins: Long,
    packageType: String,
    amountSpent: Long
  ) {
    val item =
      Bundle().apply {
        putString(FirebaseAnalytics.Param.ITEM_ID, packageId)
        putDouble(FirebaseAnalytics.Param.PRICE, packagePrice.toDouble())
        putString(FirebaseAnalytics.Param.ITEM_VARIANT, packageType)
        putLong(FirebaseAnalytics.Param.QUANTITY, packageCoins)
        putLong("amount_spent", amountSpent)
        putString("language", Storage.getSelectedLanguage())
      }

    firebaseAnalytics.logEvent(FirebaseAnalytics.Event.PURCHASE) {
      param(FirebaseAnalytics.Param.TRANSACTION_ID, orderID)
      param(FirebaseAnalytics.Param.ITEMS, arrayOf(item))
    }

    BestieApp.fbLogger.logPurchase(packagePrice.toBigDecimal(), Currency.getInstance("INR"), item)

    val map = mutableMapOf<String, String>()
    map.put(FirebaseAnalytics.Param.ITEM_ID, packageId)
    map.put(FirebaseAnalytics.Param.PRICE, packagePrice.toString())
    map.put(FirebaseAnalytics.Param.ITEM_VARIANT, packageType)
    map.put(FirebaseAnalytics.Param.QUANTITY, packageCoins.toString())
    map.put("amount_spent", amountSpent.toString())
    map.put("language", Storage.getSelectedLanguage())
    map.put(FirebaseAnalytics.Param.TRANSACTION_ID, orderID)
    map.put(FirebaseAnalytics.Param.ITEMS, item.toString())

    PostHog.capture(event = "purchase", properties = map)
  }

  fun logPhoneNumberPrefillEvent(phoneNumber: String) {
    firebaseAnalytics.logEvent(PHONE_NUMBER_PREFILL, bundleOf(PHONE_NUMBER to phoneNumber))
    BestieApp.fbLogger.logEvent(PHONE_NUMBER_PREFILL, bundleOf(PHONE_NUMBER to phoneNumber))
  }

  fun loginInitiatedEvent(phoneNumber: String) {
    firebaseAnalytics.logEvent(LOGIN_INITIATED, bundleOf(PHONE_NUMBER to phoneNumber))
    BestieApp.fbLogger.logEvent(LOGIN_INITIATED, bundleOf(PHONE_NUMBER to phoneNumber))
   }

  fun viewedTruecallerBottomSheet() {
    firebaseAnalytics.logEvent(LOGIN_TRUECALLER_VIEWED, bundleOf("viewed" to true))
    BestieApp.fbLogger.logEvent(LOGIN_TRUECALLER_VIEWED, bundleOf("viewed" to true))
   }

  fun loginSuccessfulWithTruecaller(phoneNumber: String) {
    firebaseAnalytics.logEvent(LOGIN_TRUECALLER_SUCCESSFUL, bundleOf("phone_number" to phoneNumber))
    BestieApp.fbLogger.logEvent(LOGIN_TRUECALLER_SUCCESSFUL, bundleOf("phone_number" to phoneNumber))
   }

  fun loginFailedEvent(phoneNumber: String, error: String) {
    firebaseAnalytics.logEvent(
      LOGIN_FAILED,
      bundleOf(PHONE_NUMBER to phoneNumber, "login_error" to error),
    )
    BestieApp.fbLogger.logEvent(
      LOGIN_FAILED,
      bundleOf(PHONE_NUMBER to phoneNumber, "login_error" to error),
    )
   }

  fun loginSuccessfulEvent(phoneNumber: String) {
    firebaseAnalytics.logEvent(LOGIN_SUCCESSFUL, bundleOf(PHONE_NUMBER to phoneNumber))
    BestieApp.fbLogger.logEvent(LOGIN_SUCCESSFUL, bundleOf(PHONE_NUMBER to phoneNumber))
   }

  fun invalidPhoneNumberEvent(phoneNumber: String) {
    firebaseAnalytics.logEvent(INVALID_PHONE_NUMBER, bundleOf(PHONE_NUMBER to phoneNumber))
    BestieApp.fbLogger.logEvent(INVALID_PHONE_NUMBER, bundleOf(PHONE_NUMBER to phoneNumber))
  }

  fun clickedResendOTPEvent(phoneNumber: String) {
    firebaseAnalytics.logEvent(CLICKED_RESEND_OTP, bundleOf(PHONE_NUMBER to phoneNumber))
    BestieApp.fbLogger.logEvent(CLICKED_RESEND_OTP, bundleOf(PHONE_NUMBER to phoneNumber))
   }

  fun clickedTNCEvent(url: String) {
    firebaseAnalytics.logEvent(CLICKED_TNC, bundleOf("footer_url" to url))
    BestieApp.fbLogger.logEvent(CLICKED_TNC, bundleOf("footer_url" to url))
  }

  fun viewedDiscountBottomSheet() {
    firebaseAnalytics.logEvent(
      "viewed_discount_bottom_sheet",
      bundleOf(
        "recharge_count" to Storage.getRechargeCount(),
        "user_language" to Storage.getSelectedLanguage(),
      ),
    )
    BestieApp.fbLogger.logEvent(
      "viewed_discount_bottom_sheet",
      bundleOf(
        "recharge_count" to Storage.getRechargeCount(),
        "user_language" to Storage.getSelectedLanguage(),
      ),
    )

  }

  fun tapOfferFromBottomSheet(lowBalanceData: LowBalanceManager.LowBalanceData) {
    firebaseAnalytics.logEvent(
      "tap_offer_continue_cta",
      bundleOf(
        "recharge_count" to Storage.getRechargeCount(),
        "wallet_balance" to Storage.getUserBalance(),
        "offer_id" to lowBalanceData.id,
        "offer_type" to lowBalanceData.type,
        "initial_price" to lowBalanceData.initialPrice,
        "final_price" to lowBalanceData.finalPrice,
        "sub_header" to lowBalanceData.subHeader,
        "header" to lowBalanceData.header,
        "offer_coins" to lowBalanceData.coins,
        "cta_text" to lowBalanceData.ctaText,
      ),
    )
    BestieApp.fbLogger.logEvent(
      "tap_offer_continue_cta",
      bundleOf(
        "recharge_count" to Storage.getRechargeCount(),
        "wallet_balance" to Storage.getUserBalance(),
        "offer_id" to lowBalanceData.id,
        "offer_type" to lowBalanceData.type,
        "initial_price" to lowBalanceData.initialPrice,
        "final_price" to lowBalanceData.finalPrice,
        "sub_header" to lowBalanceData.subHeader,
        "header" to lowBalanceData.header,
        "offer_coins" to lowBalanceData.coins,
        "cta_text" to lowBalanceData.ctaText,
      ),
    )

  }

  fun tapCall(callType: String, host: UserManager.Host) {
    val callTypeParam = if (callType == "audio") "tap_audio_call" else "tap_video_call"

    firebaseAnalytics.logEvent(
      callTypeParam,
      bundleOf(
        "host_id" to host.id,
        "host_name" to host.name,
        "host_language" to host.language,
        "audio_price" to host.audioPrice,
        "video_price" to host.videoPrice,
        "talk_time" to host.totalTalkTime,
      ),
    )
    BestieApp.fbLogger.logEvent(
      callTypeParam,
      bundleOf(
        "host_id" to host.id,
        "host_name" to host.name,
        "host_language" to host.language,
        "audio_price" to host.audioPrice,
        "video_price" to host.videoPrice,
        "talk_time" to host.totalTalkTime,
      ),
    )

  }

  fun tapCallFromRecent(callType: String, hostId: String) {
    val callTypeParam =
      if (callType == "audio") "tap_audio_call_recent" else "tap_video_call_recent"

    firebaseAnalytics.logEvent(callTypeParam, bundleOf("host_id" to hostId))
    BestieApp.fbLogger.logEvent(callTypeParam, bundleOf("host_id" to hostId))
   }

  fun callInitiated(callType: String, hostId: String, bookingId: String, userId: String, sourceBookingId: String) {
    val callTypeParam = if (callType == "audio") "call_initiated_audio" else "call_initiated_video"
    firebaseAnalytics.logEvent(
      callTypeParam,
      bundleOf(
        "host_id" to hostId,
        "booking_id" to bookingId,
        "source_booking_id" to sourceBookingId,
        "user_id" to userId)
    )

  }

  fun callConnected(bookingId: String, sourceBookingId: String) {
    firebaseAnalytics.logEvent("call_connected", bundleOf("booking_id" to bookingId , "source_booking_id" to sourceBookingId))
    BestieApp.fbLogger.logEvent("call_connected", bundleOf("booking_id" to bookingId, "source_booking_id" to sourceBookingId))
   }

  fun callCancelled(callId: String, sourceBookingId: String) {
    firebaseAnalytics.logEvent("call_cancel_reject", bundleOf("booking_id" to callId, "source_booking_id" to sourceBookingId))
    BestieApp.fbLogger.logEvent("call_cancel_reject", bundleOf("booking_id" to callId, "source_booking_id" to sourceBookingId))
   }

  fun callEnded(callId: String, hostId: String, userId: String, duration: String, sourceBookingId: String) {
    firebaseAnalytics.logEvent("call_ended", bundleOf("booking_id" to callId, "host_id" to hostId, "user_id" to userId, "duration" to duration, "source_booking_id" to sourceBookingId))
    BestieApp.fbLogger.logEvent("call_ended", bundleOf("booking_id" to callId, "host_id" to hostId, "user_id" to userId, "duration" to duration, "source_booking_id" to sourceBookingId))
   }

  fun setDefaultEvents(parameters: Bundle) {
    firebaseAnalytics.setDefaultEventParameters(parameters)
  }

  fun paymentFailed(reason: String, packageId: String, orderId: String, amount: String) {
    firebaseAnalytics.logEvent(
      "payment_failed",
      bundleOf(
        "reason" to reason,
        "order_id" to orderId,
        "package_id" to packageId,
        "amount" to amount,
      ),
    )
    BestieApp.fbLogger.logEvent(
      "payment_failed",
      bundleOf(
        "reason" to reason,
        "order_id" to orderId,
        "package_id" to packageId,
        "amount" to amount,
      ),
    )

  }

  fun toggleAudio(isEnabled: Boolean) {
    firebaseAnalytics.logEvent("host_audio_toggle", bundleOf("is_enabled" to if (isEnabled) "true" else "false"))
    BestieApp.fbLogger.logEvent("host_audio_toggle", bundleOf("is_enabled" to if (isEnabled) "true" else "false"))
  }

  fun toggleVideo(isEnabled: Boolean) {
    firebaseAnalytics.logEvent("host_video_toggle", bundleOf("is_enabled" to if (isEnabled) "true" else "false"))
    BestieApp.fbLogger.logEvent("host_video_toggle", bundleOf("is_enabled" to if (isEnabled) "true" else "false"))
  }

  fun userSwipedToRefresh(swiped: Boolean) {
    firebaseAnalytics.logEvent("swiped_to_refresh", bundleOf("did_swipe_to_refresh" to if (swiped) "true" else "false"))
    BestieApp.fbLogger.logEvent("swiped_to_refresh", bundleOf("did_swipe_to_refresh" to if (swiped) "true" else "false"))
  }

  fun userCallCancelled(callId: String, userId: String, hostId: String) {
    firebaseAnalytics.logEvent("user_cancelled_outgoing_call", bundleOf("booking_id" to callId, "host_id" to hostId, "user_id" to userId))
    BestieApp.fbLogger.logEvent("user_cancelled_outgoing_call", bundleOf("booking_id" to callId, "host_id" to hostId, "user_id" to userId))
   }

  fun hostMissedCall(callId: String, hostId: String) {
    firebaseAnalytics.logEvent(
      "host_rejected_call",
      bundleOf("booking_id" to callId, "host_id" to hostId)
    )
    BestieApp.fbLogger.logEvent(
      "host_rejected_call",
      bundleOf("booking_id" to callId, "host_id" to hostId)
    )
  }
}
