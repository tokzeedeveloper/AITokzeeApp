package com.bestiecall

import android.annotation.SuppressLint
import android.view.View
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.airbnb.epoxy.EpoxyAttribute
import com.airbnb.epoxy.EpoxyModelClass
import com.airbnb.epoxy.EpoxyModelWithHolder
import java.util.Locale
import com.bestiecall.app.R

@EpoxyModelClass
abstract class EarningsView : EpoxyModelWithHolder<EarningsView.Holder>() {

  @EpoxyAttribute lateinit var earnings: Earnings

  @EpoxyAttribute(EpoxyAttribute.Option.DoNotHash) var clickListener: View.OnClickListener? = null

  override fun getDefaultLayout(): Int {
    return R.layout.item_earnings
  }

  @SuppressLint("SetTextI18n")
  override fun bind(holder: Holder) {
    holder.tvTimestamp.text = "Date: "+formatDateTime(earnings.createdAtTimestamp)
    holder.tvStatus.text = earnings.status.capitalize(Locale.ROOT)
    holder.tvTransactionId.text = "Transaction ID: "+earnings.transferId
    holder.tvVpa.text = "Beneficiary: "+earnings.beneficiaryVpa
    holder.tvAmount.text = "\u20B9 "+ earnings.amount.toString()
    holder.tvStatus.text = earnings.status.capitalize(Locale.ROOT)

    /*when (earnings.status.lowercase(Locale.ROOT)) {
      "success" -> {
        holder.tvStatus.text = "Successful"
        holder.tvStatus.setTextColor(ContextCompat.getColor(holder.tvStatus.context, R.color.color_green))
      }

      "pending" -> {
        holder.tvStatus.text = "Pending"
        holder.tvStatus.setTextColor(ContextCompat.getColor(holder.tvStatus.context, R.color.color_yellow))
      }

      else -> {
        holder.tvStatus.text = "Failed"
        holder.tvStatus.setTextColor(ContextCompat.getColor(holder.tvStatus.context, R.color.color_red))
      }
    }*/
  }

  class Holder : KotlinEpoxyHolder() {
    val tvStatus by bind<TextView>(R.id.tvStatus)
    val tvTimestamp by bind<TextView>(R.id.tvTimestamp)
    val tvTransactionId by bind<TextView>(R.id.tvTransactionId)
    val tvVpa by bind<TextView>(R.id.tvVpa)
    val tvAmount by bind<TextView>(R.id.tvAmount)
  }
}
