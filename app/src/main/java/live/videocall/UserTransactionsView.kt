package live.videocall

import android.annotation.SuppressLint
import android.view.View
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.airbnb.epoxy.EpoxyAttribute
import com.airbnb.epoxy.EpoxyModelClass
import com.airbnb.epoxy.EpoxyModelWithHolder
import java.util.Locale
import live.videocall.chat.R

@EpoxyModelClass
abstract class UserTransactionsView : EpoxyModelWithHolder<UserTransactionsView.Holder>() {

    @EpoxyAttribute
    lateinit var userTransaction: UserTransaction

    @EpoxyAttribute(EpoxyAttribute.Option.DoNotHash)
    var clickListener: View.OnClickListener? = null

    override fun getDefaultLayout(): Int {
        return R.layout.item_user_transaction
    }

    @SuppressLint("SetTextI18n")
    override fun bind(holder: Holder) {
        holder.tvTimestamp.text = "Date: " + formatDateTime(userTransaction.createdAtTimestamp)
        holder.tvCoins.text = userTransaction.coins + " " + "Coins"
        holder.tvTransactionId.text = "Transaction ID: " + userTransaction.id
        val context = holder.tvStatus.context
        holder.tvAmount.text = "₹ " + userTransaction.amount.toString()
        //holder.tvStatus.text = userTransaction.status.capitalize(Locale.ROOT)

        when (userTransaction.status.lowercase(Locale.ROOT)) {
            "success" -> {
                holder.tvStatus.text = "Successful"
                holder.tvStatus.setTextColor(ContextCompat.getColor(context, R.color.color_green))
            }

            "pending" -> {
                holder.tvStatus.text = "Pending"
                holder.tvStatus.setTextColor(ContextCompat.getColor(context, R.color.color_red))
            }

            else -> {
                holder.tvStatus.text = "Failed"
                holder.tvStatus.setTextColor(ContextCompat.getColor(context, R.color.color_yellow))
            }
        }
    }

    class Holder : KotlinEpoxyHolder() {
        val tvTransactionId by bind<TextView>(R.id.tvTransactionId)
        val tvTimestamp by bind<TextView>(R.id.tvTimestamp)
        val tvAmount by bind<TextView>(R.id.tvAmount)
        val tvCoins by bind<TextView>(R.id.tvCoins)
        val tvStatus by bind<TextView>(R.id.tvStatus)
    }
}
