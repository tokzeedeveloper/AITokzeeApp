package live.buddy

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.widget.RelativeLayout
import live.buddy.IntroUtil.setPrivacyPolicyLink
import live.buddycall.chat.R

class IntroImageView(context: Context, callback: () -> Unit) : RelativeLayout(context) {

  init {
    initView(callback)
  }

  private fun initView(callback: () -> Unit) {
    LayoutInflater.from(context).inflate(R.layout.layout_intro_image, this)
    setPrivacyPolicyLink(findViewById(R.id.tvTC), context)
    findViewById<View>(R.id.btnContinue).setOnClickListener { callback() }
  }
}
