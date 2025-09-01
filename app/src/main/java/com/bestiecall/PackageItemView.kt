package com.bestiecall

import android.annotation.SuppressLint
import android.text.SpannableString
import android.text.Spanned
import android.text.style.StrikethroughSpan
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

    @EpoxyAttribute
    lateinit var packageItem: Package

    @EpoxyAttribute(EpoxyAttribute.Option.DoNotHash)
    lateinit var onClickListener: View.OnClickListener

    override fun getDefaultLayout(): Int {
        return R.layout.item_package
    }

    @SuppressLint("SetTextI18n")
    override fun bind(holder: Holder) {
        holder.tvCoinText.text = "${packageItem.coins} Coins"

        holder.tvFinalPrice.text = "\u20B9${packageItem.final_price}"

        if (packageItem.save_text.isEmpty()) {
            holder.tvSaver.visibility = View.GONE
        } else {
            holder.tvSaver.visibility = View.VISIBLE
            holder.tvSaver.text = packageItem.save_text
        }

        if (packageItem.initial_price == 0) {
            holder.tvInitialPrice.visibility = View.GONE
        } else {
            holder.tvInitialPrice.visibility = View.VISIBLE
            holder.tvInitialPrice.text = "\u20B9" + packageItem.initial_price
            holder.tvInitialPrice.showStrikeThrough(true)
        }

        if (packageItem.highlight_text.isNotEmpty()) {
            holder.ribbon.visibility = View.VISIBLE
            holder.ribbon.ribbon.text = packageItem.highlight_text
            holder.root.setBackgroundResource(R.drawable.selector_bg_focused)
        } else {
            holder.ribbon.visibility = View.INVISIBLE
            holder.root.setBackgroundResource(R.drawable.selector_bg_default)
        }

        holder.ivCoinImage.setImageResource(packageItem.getImageDrawable())



        holder.root.setOnClickListener(onClickListener)
    }


    class Holder : KotlinEpoxyHolder() {
        val ivCoinImage by bind<ImageView>(R.id.ivCoin)
        val tvInitialPrice by bind<TextView>(R.id.tvInitialPrice)
        val tvFinalPrice by bind<TextView>(R.id.tvFinalPrice)
        val tvCoinText by bind<TextView>(R.id.tvCoinText)
        val root by bind<RelativeLayout>(R.id.root)
        val ribbon by bind<ShimmerRibbonView>(R.id.ribbon)
        val tvSaver by bind<TextView>(R.id.tvSaveText)
    }
}
