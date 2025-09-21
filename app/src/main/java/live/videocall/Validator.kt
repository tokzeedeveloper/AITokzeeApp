package live.videocall

object Validator {

  fun validatePhoneNumber(phoneNumber: String): Boolean {
    if (phoneNumber.isEmpty()) {
      return false
    }
    val pattern = "^[6-9][0-9]{9}$".toRegex()
    val matches = pattern.matches(phoneNumber)
    if (!matches) {
      AnalyticsWrapper.invalidPhoneNumberEvent(phoneNumber)
    }
    return matches
  }
}
