package live.videocall

import android.annotation.SuppressLint
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import com.airbnb.epoxy.EpoxyAttribute
import com.airbnb.epoxy.EpoxyModelClass
import com.airbnb.epoxy.EpoxyModelWithHolder
import live.videocall.chat.R

@EpoxyModelClass
abstract class RecentHostView : EpoxyModelWithHolder<RecentHostView.Holder>() {

  @EpoxyAttribute lateinit var recentCall: RecentCallsManager.RecentCallView

  @EpoxyAttribute(EpoxyAttribute.Option.DoNotHash) var clickListener: View.OnClickListener? = null

  override fun getDefaultLayout(): Int {
    return R.layout.item_recent_host
  }

  @SuppressLint("SetTextI18n")
  override fun bind(holder: Holder) {
    holder.tvHostName.text = recentCall.hostName.capitalize()
    holder.tvTimestamp.text = recentCall.getTimeStamp()

    when {
      recentCall.busy -> {
        holder.ivAudioCall.disableWithAlphaVisible()
        holder.ivVideoCall.disableWithAlphaVisible()
      }
      recentCall.audioEnabled && recentCall.videoEnabled -> {
        holder.ivAudioCall.enableWithAlphaVisible()
        holder.ivVideoCall.enableWithAlphaVisible()
      }
      recentCall.audioEnabled -> {
        holder.ivAudioCall.enableWithAlphaVisible()
        holder.ivVideoCall.disableWithAlphaVisible()
      }
      recentCall.videoEnabled -> {
        holder.ivAudioCall.disableWithAlphaVisible()
        holder.ivVideoCall.enableWithAlphaVisible()
      }
      else -> {
        holder.ivAudioCall.disableWithAlphaVisible()
        holder.ivVideoCall.disableWithAlphaVisible()
      }
    }

    holder.ivAudioCall.setOnClickListener(clickListener)
    holder.ivVideoCall.setOnClickListener(clickListener)

    holder.ivAudioCall.tag = "audio"
    holder.ivVideoCall.tag = "video"

    if (recentCall.callType == "audio") {
      holder.tvCallType.text = "Audio Call"
    } else {
      holder.tvCallType.text = "Video Call"
    }

    renderHostImage(holder)
  }

  private fun renderHostImage(holder: Holder) {
    holder.ivHostImage.setImageResource(getHostImage(recentCall.hostAvatar))
  }

  class Holder : KotlinEpoxyHolder() {
    val tvHostName by bind<TextView>(R.id.tvHostName)
    val tvCallType by bind<TextView>(R.id.tvCallType)
    val tvTimestamp by bind<TextView>(R.id.tvTimestamp)
    val ivHostImage by bind<ImageView>(R.id.ivHostImage)
    val ivAudioCall by bind<ImageView>(R.id.ivAudioCall)
    val ivVideoCall by bind<ImageView>(R.id.ivVideoCall)
  }
}
