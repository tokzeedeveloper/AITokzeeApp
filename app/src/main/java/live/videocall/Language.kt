package live.videocall

import androidx.annotation.Keep
import java.util.Locale
import java.util.UUID
import live.videocall.chat.R

@Keep
data class Language(
  val id: String = UUID.randomUUID().toString(),
  val name: String,
  var isSelected: Boolean = false,
) {

  fun getLanguageName(): String {
    return when (name.lowercase(Locale.ROOT)) {
      "telugu" -> "తెలుగు"
      "hindi" -> "हिन्दी"
      "tamil" -> "தமிழ்"
      "kannada" -> "ಕನ್ನಡ"
      "malayalam" -> "മലയാളം"
      "bengali" -> "বাংলা"
      "marathi" -> "मराठी"
      "oriya" -> "ଓଡ଼ିଆ"
      else -> "English"
    }
  }

  fun getLanguageImage(language: String): Int {
    return when (language.capitalize(Locale.ROOT)) {
      "Telugu" -> R.drawable.lang_telugu
      "Hindi" -> R.drawable.hindi
      "Tamil" -> R.drawable.lang_tamil
      "Kannada" -> R.drawable.kannada
      "Malayalam" -> R.drawable.lang_malyalam
      "Bengali" -> R.drawable.bengali
      "Marathi" -> R.drawable.marathi
      "Oriya" -> R.drawable.oriya
      else -> R.drawable.lang_english
    }
  }
}
