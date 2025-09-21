package live.videocall

import android.media.MediaPlayer

class AudioPlayer {

  private var mediaPlayer: MediaPlayer? = null
  private var isPlaying: Boolean = false

  fun playStopAudio(filePath: String, callback: ((isPlaying: Boolean) -> Unit)? = null) {
    if (isPlaying) {
      // Stop and reset the MediaPlayer if currently playing
      mediaPlayer?.stop()
      mediaPlayer?.reset()
      releasePlayer()
      callback?.invoke(false)
    } else {
      // Initialize MediaPlayer and set the data source
      mediaPlayer =
        MediaPlayer().apply {
          setDataSource(filePath)
          prepare() // Prepares the player synchronously
          setOnCompletionListener {
            this@AudioPlayer.isPlaying = false
            releasePlayer() // Release player resources when playback completes
            callback?.invoke(false)
          }
          start() // Start playing the audio
          callback?.invoke(true)
        }
      isPlaying = true
    }
  }

  private fun releasePlayer() {
    mediaPlayer?.release()
    mediaPlayer = null
    isPlaying = false
  }
}
