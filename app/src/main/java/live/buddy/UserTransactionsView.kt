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
abstract class UserTransactionsView : EpoxyModelWithHolder<UserTransactionsView.Holder>() {

  @EpoxyAttribute lateinit var userTransaction: UserTransaction

  @EpoxyAttribute(EpoxyAttribute.Option.DoNotHash) var clickListener: View.OnClickListener? = null

  override fun getDefaultLayout(): Int {
    return R.layout.item_user_transaction
  }

  @SuppressLint("SetTextI18n")
  override fun bind(holder: Holder) {
    holder.tvTimestamp.text = formatDateTime(userTransaction.createdAtTimestamp)
    holder.tvCoins.text = userTransaction.coins + " " + "Coins"
    holder.tvTransactionId.text = userTransaction.id

    when (userTransaction.status.toLowerCase(Locale.ROOT)) {
      "success" -> {
        holder.ivStatus.setImageResource(R.drawable.round_check_circle_outline_24)
        holder.tvAmount.text = "₹ " + userTransaction.amount.toString() + " " + " Successful"
      }
      "pending" -> {
        holder.ivStatus.setImageResource(R.drawable.history_2_24px)
        holder.tvAmount.text = "₹ " + userTransaction.amount.toString() + " " + " Pending"
      }
      else -> {
        holder.ivStatus.setImageResource(R.drawable.round_cancel_24)
        holder.tvAmount.text = "₹ " + userTransaction.amount.toString() + " " + " Failed"
      }
    }
  }

  class Holder : KotlinEpoxyHolder() {
    val tvTransactionId by bind<TextView>(R.id.tvTransactionId)
    val tvTimestamp by bind<TextView>(R.id.tvTimestamp)
    val tvAmount by bind<TextView>(R.id.tvAmount)
    val tvCoins by bind<TextView>(R.id.tvCoins)
    val ivStatus by bind<ImageView>(R.id.ivStatus)
  }
}
