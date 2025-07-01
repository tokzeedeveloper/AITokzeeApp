package com.bestiecall.foregroundService

import android.content.Context
import android.content.SharedPreferences

enum class ServiceState {
  STARTED,
  STOPPED,
}

private const val name = "SPYSERVICE_KEY"
private const val key = "SPYSERVICE_STATE"

fun setServiceState(context: Context, state: ServiceState) {
  val sharedPrefs = getPreferences(context)
  sharedPrefs.edit().let {
    it.putString(key, state.name)
    it.apply()
  }
}

private fun getPreferences(context: Context): SharedPreferences {
  return context.getSharedPreferences(name, 0)
}
