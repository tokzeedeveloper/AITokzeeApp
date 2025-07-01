package com.bestiecall

data class WelcomeOffer(
  val type: String = "video",
  val header: String = "50% OFF",
  val subHeader: String = "One time offer, only for new user",
  val ctaText: String = "Get Now",
  val offerDetails: OfferDetails = OfferDetails(),
) {
  data class OfferDetails(
    val coins: Int = 100,
    val initialPrice: String = "₹100",
    val finalPrice: String = "₹70",
  )
}
