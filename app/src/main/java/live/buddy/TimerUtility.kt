package live.buddy

import android.os.CountDownTimer
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf

class TimerUtility {
  private var countDownTimer: CountDownTimer? = null
  private val _elapsedTime = mutableStateOf(0L)
  private var startTime: Long = 0

  fun startTimer() {
    startTime = System.currentTimeMillis()
    countDownTimer =
      object : CountDownTimer(Long.MAX_VALUE, 1000) {
          override fun onTick(millisUntilFinished: Long) {
            _elapsedTime.value = System.currentTimeMillis() - startTime
          }

          override fun onFinish() {
            // Not used in this implementation
          }
        }
        .start()
  }

  fun stopTimerAndFetchElapsedTime(): String {
    countDownTimer?.cancel()
    val totalSeconds = _elapsedTime.value / 1000
    return totalSeconds.toString()
  }

  fun stopTimer(): String {
    countDownTimer?.cancel()
    val totalSeconds = _elapsedTime.value / 1000

    return when {
      totalSeconds == 0L -> "Less than 10s"
      totalSeconds < 10 -> "${totalSeconds}s"
      totalSeconds < 60 -> "${totalSeconds}s"
      else -> {
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        "${minutes}m ${seconds}s"
      }
    }
  }
}
