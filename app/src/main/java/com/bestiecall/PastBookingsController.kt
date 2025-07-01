package com.bestiecall

import com.airbnb.epoxy.AsyncEpoxyController

class PastBookingsController : AsyncEpoxyController() {

  private val bookingsList = mutableListOf<Bookings>()

  fun addBookings(bookings: List<Bookings>) {
    bookingsList.addAll(bookings)
    requestModelBuild()
  }

  override fun buildModels() {
    bookingsList.forEach {
      pastBookingsView {
        id(it.id)
        bookings(it)
      }
    }
  }
}
