package live.videocall

import android.os.CountDownTimer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class CountdownTimerManager {
  private val _remainingTime = MutableStateFlow(0)
  val remainingTime: StateFlow<Int> = _remainingTime.asStateFlow()

  private var countDownTimer: CountDownTimer? = null
  private var endTimeMillis: Long = 0
  private var totalDuration: Int = 0 // Store the original timer duration

  fun startTimer(durationInSeconds: Int) {
    // Store the total duration
    totalDuration = durationInSeconds

    // Store the absolute end time
    endTimeMillis = System.currentTimeMillis() + (durationInSeconds * 1000L)

    // Calculate current remaining time based on end time
    val currentRemainingMillis = endTimeMillis - System.currentTimeMillis()
    val currentRemainingSeconds = (currentRemainingMillis / 1000).toInt().coerceAtLeast(0)

    _remainingTime.value = currentRemainingSeconds

    countDownTimer?.cancel() // Cancel any existing timer

    // Create new countdown timer
    countDownTimer =
      object : CountDownTimer(currentRemainingMillis, 1000) {
        override fun onTick(millisUntilFinished: Long) {
          _remainingTime.value = (millisUntilFinished / 1000).toInt()
        }

        override fun onFinish() {
          _remainingTime.value = 0
        }
      }
        .start()
  }

  fun stopTimer() {
    countDownTimer?.cancel()
    _remainingTime.value = 0
  }

  fun getRemainingTime(): Int {
    return _remainingTime.value
  }

  companion object {
    // Singleton pattern
    private var instance: CountdownTimerManager? = null

    fun getInstance(): CountdownTimerManager {
      if (instance == null) {
        instance = CountdownTimerManager()
      }
      return instance!!
    }
  }
}