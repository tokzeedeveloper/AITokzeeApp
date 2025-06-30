package live.buddy

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.widget.RelativeLayout
import live.buddy.IntroUtil.setPrivacyPolicyLink
import live.buddycall.chat.R

class IntroStandardView(context: Context, callback: () -> Unit) : RelativeLayout(context) {

  init {
    initView(callback)
  }

  private var btnContinue: ButtonLoading? = null

  private fun initView(callback: () -> Unit) {
    LayoutInflater.from(context).inflate(R.layout.layout_intro_standard, this)
    setPrivacyPolicyLink(findViewById(R.id.tvTC), context)
    btnContinue = findViewById<ButtonLoading>(R.id.btnContinue)
    btnContinue?.setOnClickListener {
      callback()
    }
  }

  override fun onDetachedFromWindow() {
    super.onDetachedFromWindow()
    btnContinue?.cleanUp()
    btnContinue?.clearAnimation()
    btnContinue = null
  }
}
