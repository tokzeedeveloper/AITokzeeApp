package live.videocall

import android.annotation.SuppressLint
import android.view.View
import android.widget.TextView
import androidx.cardview.widget.CardView
import com.airbnb.epoxy.EpoxyAttribute
import com.airbnb.epoxy.EpoxyModelClass
import com.airbnb.epoxy.EpoxyModelWithHolder
import com.airbnb.lottie.LottieAnimationView
import live.videocall.BecomeHostManager.BecomeHostData
import live.videocall.chat.R

@EpoxyModelClass
abstract class BecomeHostView : EpoxyModelWithHolder<BecomeHostView.Holder>() {

  @EpoxyAttribute var becomeHostData: BecomeHostData? = null

  @EpoxyAttribute(EpoxyAttribute.Option.DoNotHash) var clickListener: View.OnClickListener? = null

  override fun getDefaultLayout(): Int {
    return R.layout.item_become_host
  }

  @SuppressLint("SetTextI18n")
  override fun bind(holder: Holder) {
    holder.tvHeader.text = becomeHostData?.header
    holder.tvSubHeader.text = becomeHostData?.subHeader
    holder.root.setOnClickListener(clickListener)
  }

  class Holder : KotlinEpoxyHolder() {
    val tvHeader by bind<TextView>(R.id.tvHeader)
    val tvSubHeader by bind<TextView>(R.id.tvSubHeader)
    val root by bind<CardView>(R.id.root)
    val lottieAnimationView by bind<LottieAnimationView>(R.id.lottieAnimationView)
  }
}
