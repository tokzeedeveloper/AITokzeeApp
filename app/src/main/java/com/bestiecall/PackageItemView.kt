package com.bestiecall

import android.annotation.SuppressLint
import android.view.View
import android.widget.ImageView
import android.widget.RelativeLayout
import android.widget.TextView
import com.airbnb.epoxy.EpoxyAttribute
import com.airbnb.epoxy.EpoxyModelClass
import com.airbnb.epoxy.EpoxyModelWithHolder
import com.skydoves.androidribbon.ShimmerRibbonView
import com.bestiecall.app.R

@EpoxyModelClass
abstract class PackageItemView : EpoxyModelWithHolder<PackageItemView.Holder>() {

  @EpoxyAttribute lateinit var packageItem: Package

  @EpoxyAttribute(EpoxyAttribute.Option.DoNotHash)
  lateinit var onClickListener: View.OnClickListener

  override fun getDefaultLayout(): Int {
    return R.layout.item_package
  }

  @SuppressLint("SetTextI18n")
  override fun bind(holder: Holder) {
    holder.tvCoinText.text = "${packageItem.coins}"

    holder.tvPrice.text = "\u20B9 ${packageItem.final_price}"

    if (packageItem.save_text.isEmpty()) {
      holder.tvSaver.visibility = View.INVISIBLE
    } else {
      holder.tvSaver.visibility = View.VISIBLE
      holder.tvSaver.text = packageItem.save_text
    }

    if (packageItem.highlight_text.isNotEmpty()) {
      holder.ribbon.visibility = View.VISIBLE
      holder.ribbon.ribbon.text = packageItem.highlight_text
    } else {
      holder.ribbon.visibility = View.INVISIBLE
    }

    holder.ivCoinImage.setImageResource(packageItem.getImageDrawable())

    holder.root.setOnClickListener(onClickListener)
  }

  class Holder : KotlinEpoxyHolder() {
    val ivCoinImage by bind<ImageView>(R.id.ivCoin)
    val tvPrice by bind<TextView>(R.id.tvPrice)
    val tvCoinText by bind<TextView>(R.id.tvCoinText)
    val root by bind<RelativeLayout>(R.id.root)
    val ribbon by bind<ShimmerRibbonView>(R.id.ribbon)
    val tvSaver by bind<TextView>(R.id.tvSaveText)
  }
}
