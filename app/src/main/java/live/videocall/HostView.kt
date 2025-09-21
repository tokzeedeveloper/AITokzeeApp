package live.videocall

import android.annotation.SuppressLint
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.constraintlayout.widget.ConstraintLayout
import com.airbnb.epoxy.EpoxyAttribute
import com.airbnb.epoxy.EpoxyModelClass
import com.airbnb.epoxy.EpoxyModelWithHolder
import com.bumptech.glide.Glide
import com.bumptech.glide.load.DecodeFormat
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.request.RequestOptions
import java.util.Locale
import live.videocall.chat.R

@EpoxyModelClass
abstract class HostView : EpoxyModelWithHolder<HostView.Holder>() {

    @EpoxyAttribute
    lateinit var host: UserManager.Host

    @EpoxyAttribute(EpoxyAttribute.Option.DoNotHash)
    var clickListener: View.OnClickListener? = null

    override fun getDefaultLayout(): Int {
        return R.layout.item_host
    }

    @SuppressLint("SetTextI18n")
    override fun bind(holder: Holder) {
        holder.tvHostName.text = host.name.capitalize(Locale.ROOT)

        val hostLanguage = host.language.capitalize(Locale.ROOT)
        holder.tvLanguage.text = hostLanguage

        when {
            Storage.getRechargeCount() == 0 -> {
                holder.ivAudioCall.enableWithAlphaVisible()
                holder.ivVideoCall.enableWithAlphaVisible()
                holder.callLayout.enableWithAlphaVisible()
                holder.tvUnavailable.gone()
                //holder.callDivider.visible()
            }

            host.busy -> {
                holder.ivAudioCall.gone()
                holder.ivVideoCall.gone()
                holder.tvUnavailable.visible()
                holder.tvUnavailable.text = "Busy"
                //holder.callDivider.gone()
                holder.callLayout.disableWithAlphaVisible4()
            }

            host.audioEnabled && host.videoEnabled -> {
                holder.ivAudioCall.enableWithAlphaVisible()
                holder.ivVideoCall.enableWithAlphaVisible()
                holder.callLayout.enableWithAlphaVisible()

                holder.tvUnavailable.gone()
                //holder.callDivider.visible()
            }

            host.audioEnabled -> {
                holder.ivAudioCall.visible()
                holder.ivVideoCall.visible()
                //holder.callDivider.visible()
                holder.ivAudioCall.enableWithAlphaVisible()
                holder.ivVideoCall.disableWithAlphaVisible()
                holder.callLayout.enableWithAlphaVisible()

                holder.tvUnavailable.gone()
            }

            host.videoEnabled -> {
                holder.ivAudioCall.visible()
                holder.ivVideoCall.visible()
                //holder.callDivider.visible()
                holder.ivAudioCall.disableWithAlphaVisible()
                holder.ivVideoCall.enableWithAlphaVisible()
                holder.callLayout.enableWithAlphaVisible()
                holder.tvUnavailable.gone()
            }

            else -> {
                holder.ivAudioCall.gone()
                holder.ivVideoCall.gone()
                holder.tvUnavailable.visible()
                holder.tvUnavailable.text = "Unavailable"
                //holder.callDivider.gone()
                holder.callLayout.disableWithAlphaVisible()
            }
        }

        holder.ivAudioCall.setOnClickListener(clickListener)
        holder.ivVideoCall.setOnClickListener(clickListener)

        holder.ivAudioCall.tag = "audio"
        holder.ivVideoCall.tag = "video"

        holder.tvAudioCallRate.text = " " + Storage.getAudioPrice().toString() + "/min"
        holder.tvVideoCallRate.text = " " + Storage.getVideoPrice().toString() + "/min"
        renderHostImage(holder)
    }

    private fun renderHostImage(holder: Holder) {
        Glide.with(holder.ivHostImage)
            .load(getHostImage(host.avatar))
            .thumbnail(0.5f)  // Load a smaller version first
            .diskCacheStrategy(DiskCacheStrategy.ALL)
            .apply(
                RequestOptions()
                    .override(300, 300)  // Specify reasonable dimensions
                    .format(DecodeFormat.PREFER_RGB_565)  // Use less memory-intensive format
                    .encodeQuality(80)
            )  // Reduce quality slightly for memory savings
            .into(holder.ivHostImage)
    }

    class Holder : KotlinEpoxyHolder() {
        val tvHostName by bind<TextView>(R.id.tvHostName)
        val tvLanguage by bind<TextView>(R.id.tvLanguage)
        val ivHostImage by bind<ImageView>(R.id.ivHostImage)
        val ivAudioCall by bind<LinearLayout>(R.id.llAudioCall)
        val tvAudioCallRate by bind<TextView>(R.id.tvAudioCallRate)
        val ivVideoCall by bind<LinearLayout>(R.id.llVideoCall)
        val tvVideoCallRate by bind<TextView>(R.id.tvVideoCallRate)
        val tvUnavailable by bind<TextView>(R.id.tvUnavailable)

        //val callDivider by bind<View>(R.id.callDivider)
        val callLayout by bind<LinearLayout>(R.id.layoutRates)
    }
}
