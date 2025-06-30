package live.buddy

import android.annotation.SuppressLint
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.compose.ui.text.toLowerCase
import com.airbnb.epoxy.EpoxyAttribute
import com.airbnb.epoxy.EpoxyModelClass
import com.airbnb.epoxy.EpoxyModelWithHolder
import java.util.Locale
import live.buddycall.chat.R

@EpoxyModelClass
abstract class EarningsView : EpoxyModelWithHolder<EarningsView.Holder>() {

  @EpoxyAttribute lateinit var earnings: Earnings

  @EpoxyAttribute(EpoxyAttribute.Option.DoNotHash) var clickListener: View.OnClickListener? = null

  override fun getDefaultLayout(): Int {
    return R.layout.item_earnings
  }

  @SuppressLint("SetTextI18n")
  override fun bind(holder: Holder) {
    holder.tvTimestamp.text = formatDateTime(earnings.createdAtTimestamp)
    holder.tvStatus.text = earnings.status.capitalize(Locale.ROOT)
    holder.tvTransactionId.text = earnings.transferId
    holder.tvVpa.text = earnings.beneficiaryVpa
    holder.tvAmount.text = "\u20B9 "+ earnings.amount.toString()
  }

  class Holder : KotlinEpoxyHolder() {
    val tvStatus by bind<TextView>(R.id.tvStatus)
    val tvTimestamp by bind<TextView>(R.id.tvTimestamp)
    val tvTransactionId by bind<TextView>(R.id.tvTransactionId)
    val tvVpa by bind<TextView>(R.id.tvVpa)
    val tvAmount by bind<TextView>(R.id.tvAmount)
  }
}
