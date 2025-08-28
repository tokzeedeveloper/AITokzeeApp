package com.bestiecall

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.widget.RelativeLayout
import com.bestiecall.app.R
import com.example.swipebutton_library.SwipeButton

class IntroStandardView(context: Context, callback: () -> Unit) : RelativeLayout(context) {

    init {
        initView(callback)
    }

    //private var btnContinue: ButtonLoading? = null

    private fun initView(callback: () -> Unit) {
        LayoutInflater.from(context).inflate(R.layout.layout_intro_standard, this)
        //setPrivacyPolicyLink(findViewById(R.id.tvTC), context)

        val swipeButton = findViewById<SwipeButton?>(R.id.btnContinue)
        swipeButton.setOnActiveListener {
            callback()
        }
    }

    /* override fun onDetachedFromWindow() {
       super.onDetachedFromWindow()
       btnContinue?.cleanUp()
       btnContinue?.clearAnimation()
       btnContinue = null
     }*/
}
