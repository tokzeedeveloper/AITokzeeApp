package live.videocall

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import live.videocall.chat.R

@Composable
fun Recharge() {
  Row(
    modifier = Modifier.height(50.dp).padding(end = 20.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.End,
  ) {
    Icon(
      modifier =
        Modifier.size(16.dp).padding(end = 32.dp), // Add some space between the icon and text
      painter = painterResource(id = R.drawable.coin_lowest),
      tint = Color.White,
      contentDescription = "call duration",
    )
  }
}

@Preview(showBackground = true)
@Composable
fun RechargePreview() {
  Recharge()
}
