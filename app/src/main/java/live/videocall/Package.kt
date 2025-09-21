package live.videocall

import androidx.annotation.Keep
import live.videocall.chat.R

@Keep
data class Package(
  val id: Int = 0,
  val coins: Int = 0,
  val initial_price: Int = 0,
  val final_price: Int = 0,
  val image: Int = 1,
  val save_text: String = "",
  val highlight_text: String = "",
  val orderId: String = "",
) {
  fun getImageDrawable(): Int {
    return when (image) {
      1 -> R.drawable.coin_1
      2 -> R.drawable.coin_2
      3 -> R.drawable.coin_3
      4 -> R.drawable.coins_4

      else -> {
        R.drawable.coin_1
      }
    }
  }
}
