package live.videocall

import android.view.View
import android.widget.ImageView
import com.airbnb.epoxy.EpoxyAttribute
import com.airbnb.epoxy.EpoxyModelClass
import com.airbnb.epoxy.EpoxyModelWithHolder
import com.bumptech.glide.Glide
import live.videocall.chat.R

@EpoxyModelClass
abstract class HostCarouselView : EpoxyModelWithHolder<HostCarouselView.Holder>() {

  @EpoxyAttribute lateinit var hostCarouselData: HostsCarouselController.HostCarouselData

  @EpoxyAttribute(EpoxyAttribute.Option.DoNotHash) var clickListener: View.OnClickListener? = null

  override fun getDefaultLayout(): Int {
    return R.layout.item_carousel_host
  }

  override fun bind(holder: Holder) {
    Glide.with(holder.ivHostImage.context)
      .load(hostCarouselData.hostImageUrl)
      .into(holder.ivHostImage)

    holder.ivHostImage.setOnClickListener(clickListener)

    if (hostCarouselData.selected) {
      holder.ivSelectedHost.visibility = View.VISIBLE
      holder.gradientOverlay.visibility = View.VISIBLE
    } else {
      holder.ivSelectedHost.visibility = View.GONE
      holder.gradientOverlay.visibility = View.GONE
    }
  }

  class Holder : KotlinEpoxyHolder() {
    val ivHostImage by bind<ImageView>(R.id.ivHostImage)
    val ivSelectedHost by bind<ImageView>(R.id.ivSelectedHost)
    val gradientOverlay by bind<View>(R.id.gradientOverlay)
  }
}
