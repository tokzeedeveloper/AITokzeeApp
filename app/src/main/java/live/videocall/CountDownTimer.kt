package live.videocall

import android.annotation.SuppressLint
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import live.videocall.chat.R
import org.json.JSONArray
import org.json.JSONObject
import timber.log.Timber

val DownloadableFont =
  FontFamily(
    Font(R.font.exo_2_medium) // Replace with your downloadable font resource
  )

@Composable
fun CountdownTimer(hostAppVersion: String?, isCallCreateByMe: Boolean, callback: (showInCallRecharge: Boolean, timeLeft: Int) -> Unit) {
  val timerManager = remember { CountdownTimerManager.getInstance() }
  val timeLeft by timerManager.remainingTime.collectAsState()
  var isCallCreateByMe by remember { mutableStateOf(isCallCreateByMe) }
  var isInCallRechargeEnabled by remember { mutableStateOf(false) }

  val listOfTimesToShow = remember {
    val inCallConfig = FirebaseRemoteConfig.getInstance().getValue("in_call_recharge_config").asString()
    val enabledInConfig = JSONObject(inCallConfig).optBoolean("enabled")
    val hostVersion = hostAppVersion?.toIntOrNull() ?: 0
    isInCallRechargeEnabled = hostVersion >= 53 && enabledInConfig
    val freqArr: JSONArray = JSONObject(inCallConfig).getJSONArray("show_time_frequency")
    val showTimeFrequency: List<Int> = List(freqArr.length()) { idx ->
      freqArr.getInt(idx)
    }
    if (isInCallRechargeEnabled) {
      showTimeFrequency
    } else listOf()
  }

  LaunchedEffect(timeLeft) {
    Timber.i("InCallTimesToShow: $listOfTimesToShow")
    if (isCallCreateByMe && listOfTimesToShow.contains(timeLeft)) {
      callback.invoke(true, timeLeft)
    }
  }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .height(50.dp)
      .padding(horizontal = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = if (isCallCreateByMe && isInCallRechargeEnabled)
      Arrangement.SpaceBetween
    else
      Arrangement.Center
  ) {
    // Countdown text
    Text(
      text = "Ends in ${formatTime(timeLeft)}",
      fontFamily = DownloadableFont,
      fontSize = 16.sp,
      color = if (timeLeft <= 60) Color.Red else Color.White
    )

    if (isCallCreateByMe && isInCallRechargeEnabled) {
      Row(
        modifier = Modifier
          .clickable { callback.invoke(true, timeLeft) }
          .padding(vertical = 4.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Icon(
          painter = painterResource(id = R.drawable.coin_wallet),
          contentDescription = "Coin Icon",
          tint = Color.Yellow,
          modifier = Modifier
            .height(20.dp)
            .width(20.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = "Add Coins",
          fontSize = 14.sp,
          color = Color.Yellow,
          fontFamily = DownloadableFont
        )
      }
    }
  }
}

// Utility function to format time
@SuppressLint("DefaultLocale")
fun formatTime(totalSeconds: Int): String {
  val hours = totalSeconds / 3600
  val minutes = (totalSeconds % 3600) / 60
  val seconds = totalSeconds % 60

  return when {
    // Less than a minute, show seconds
    totalSeconds < 60 -> String.format("%02ds", seconds)

    // Less than an hour, show minutes and seconds
    hours == 0 -> String.format("%dm %02ds", minutes, seconds)

    // For an hour or more, show hours, minutes, and optional seconds if any
    seconds == 0 -> String.format("%dh %02dm", hours, minutes)
    else -> String.format("%dh %02dm %02ds", hours, minutes, seconds)
  }
}

// Optional: Preview for Android Studio
@Preview(showBackground = true)
@Composable
fun CountdownTimerPreview() {
  CountdownTimer("", false) { showInCallRecharge, timeLeft ->

  }
}