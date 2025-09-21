package live.videocall

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.text.SpannableString
import android.text.Spanned
import android.text.TextPaint
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.view.View
import android.widget.TextView
import androidx.core.content.ContextCompat
import live.videocall.chat.BuildConfig
import live.videocall.chat.R

object IntroUtil {

    fun setSupportLink(tvSupport: TextView, context: Context) {
        val fullText = "For queries or support, please contact support@bestiecall.com"
        val spannableString = SpannableString(fullText)

        val spanColor = context.getColor(R.color.color_theme)

        val supportClickableSpan =
            object : ClickableSpan() {
                override fun onClick(widget: View) {
                    sendSupportEmailViaMailto(
                        context,
                        "Help Request - ${Storage.getUserPhoneNumber()}",
                        """
                Name: ${Storage.getUserName()}
                Phone Number: ${Storage.getUserPhoneNumber()}
               
                Android Version: ${Build.VERSION.RELEASE}
                App Version: ${BuildConfig.VERSION_NAME}
                App Build: ${BuildConfig.VERSION_CODE}
                
                Please describe the issue you are facing.

            """
                            .trimIndent(),
                    )
                }

                override fun updateDrawState(ds: TextPaint) {
                    super.updateDrawState(ds)
                    ds.color = spanColor
                    ds.isUnderlineText = false // Remove underline
                }
            }

        val termsStart = fullText.indexOf("support@bestiecall.com")
        val termsEnd = termsStart + "support@bestiecall.com".length

        spannableString.setSpan(
            supportClickableSpan,
            termsStart,
            termsEnd,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
        )

        tvSupport.text = spannableString
        tvSupport.movementMethod = LinkMovementMethod.getInstance()
    }

    fun setPrivacyPolicyLink(tvTC: TextView, context: Context) {
        val fullText = "By continuing, you agree to our Terms of Service and Privacy Policy."
        val spannableString = SpannableString(fullText)

        val spanColor = context.getColor(R.color.color_theme)

        val termsOfServiceClickableSpan =
            object : ClickableSpan() {
                override fun onClick(widget: View) {
                    openUrlInBrowser(context, "https://www.bestiecall.com/tnc")
                }

                override fun updateDrawState(ds: TextPaint) {
                    super.updateDrawState(ds)
                    ds.color = spanColor
                    ds.isUnderlineText = false // Remove underline
                }
            }

        val privacyPolicyClickableSpan =
            object : ClickableSpan() {
                override fun onClick(widget: View) {
                    openUrlInBrowser(context, "https://www.bestiecall.com/privacypolicy")
                }

                override fun updateDrawState(ds: TextPaint) {
                    super.updateDrawState(ds)
                    ds.color = spanColor
                    ds.isUnderlineText = false // Remove underline
                }
            }

        val termsStart = fullText.indexOf("Terms of Service")
        val termsEnd = termsStart + "Terms of Service".length
        val privacyStart = fullText.indexOf("Privacy Policy")
        val privacyEnd = privacyStart + "Privacy Policy".length

        spannableString.setSpan(
            termsOfServiceClickableSpan,
            termsStart,
            termsEnd,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
        )
        spannableString.setSpan(
            privacyPolicyClickableSpan,
            privacyStart,
            privacyEnd,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
        )

        tvTC.text = spannableString
        tvTC.movementMethod = LinkMovementMethod.getInstance()
    }

    fun openUrlInBrowser(context: Context, url: String) {
        AnalyticsWrapper.clickedTNCEvent(url)
        val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        ContextCompat.startActivity(context, browserIntent, null)
    }

    fun sendSupportEmailViaMailto(context: Context, subject: String = "", body: String = "") {

        val SUPPORT_EMAIL = "support@bestiecall.com"
        val EMAIL_TYPE = "message/rfc822"

        try {
            val uriText =
                "mailto:$SUPPORT_EMAIL" + "?subject=" + Uri.encode(subject) + "&body=" + Uri.encode(
                    body
                )

            val uri = Uri.parse(uriText)
            val intent = Intent(Intent.ACTION_SENDTO, uri)
            context.startActivity(Intent.createChooser(intent, "Send email..."))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
