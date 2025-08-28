package com.bestiecall

import android.graphics.Color
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources
import androidx.constraintlayout.widget.ConstraintLayout
import com.airbnb.epoxy.EpoxyAttribute
import com.airbnb.epoxy.EpoxyModelClass
import com.airbnb.epoxy.EpoxyModelWithHolder
import com.bestiecall.app.R

@EpoxyModelClass
abstract class LanguageView : EpoxyModelWithHolder<LanguageView.Holder>() {

  @EpoxyAttribute lateinit var language: Language

  @EpoxyAttribute(EpoxyAttribute.Option.DoNotHash) var clickListener: View.OnClickListener? = null

  override fun getDefaultLayout(): Int {
    return R.layout.item_language
  }

  override fun bind(holder: Holder) {
    val context = holder.languageRoot.context

    // Animate the ivCheck visibility
    holder.ivCheck.visibility = if (language.isSelected) View.VISIBLE else View.GONE
    if (language.isSelected) {
      holder.ivCheck.animate().alpha(1f).setDuration(300).start()
    } else {
      holder.ivCheck.animate().alpha(0f).setDuration(300).start()
    }

    // Animate background change
    val backgroundResource =
      if (language.isSelected) R.drawable.selector_bg_focused else R.drawable.selector_bg_default
    holder.languageRoot.background = AppCompatResources.getDrawable(context, backgroundResource)

    // Set the language name and image
    holder.tvLanguage.text = /*language.name.capitalize() + "\n" +*/ language.getLanguageName()
    holder.ivLanguage.setImageResource(language.getLanguageImage(language.name))

    holder.languageRoot.setOnClickListener(clickListener)
  }

  class Holder : KotlinEpoxyHolder() {
    val ivLanguage by bind<ImageView>(R.id.ivLanguage)
    val tvLanguage by bind<TextView>(R.id.tvLanguage)
    val languageRoot by bind<LinearLayout>(R.id.languageRoot)
    val ivCheck by bind<ImageView>(R.id.ivCheck)
  }
}
