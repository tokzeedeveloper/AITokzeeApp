package live.videocall

import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.widget.RelativeLayout
import android.widget.VideoView
import live.videocall.IntroUtil.setPrivacyPolicyLink
import live.videocall.chat.R

class IntroVideoView(context: Context, callback: () -> Unit) : RelativeLayout(context) {

  init {
    initView(callback)
  }

  private fun initView(callback: () -> Unit) {
    LayoutInflater.from(context).inflate(R.layout.layout_intro_video, this)
    val videoView = findViewById<VideoView>(R.id.videoView)
    val videoUri =
      Uri.parse(("android.resource://" + context.packageName).toString() + "/" + R.raw.onboarding)
    videoView.setVideoURI(videoUri)

    videoView.setOnPreparedListener { mp: MediaPlayer? -> videoView.start() }
    videoView.setOnCompletionListener { mp: MediaPlayer? -> videoView.start() }

    setPrivacyPolicyLink(findViewById(R.id.tvTC), context)

    findViewById<View>(R.id.btnContinue).setOnClickListener { callback() }
  }
}
