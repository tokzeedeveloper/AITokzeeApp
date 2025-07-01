package com.bestiecall

import com.tencent.mmkv.MMKV
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import timber.log.Timber

object AvailabilityManager {

  @OptIn(DelicateCoroutinesApi::class)
  fun checkAvailability() {
    Timber.i(
        """
      Checking for busy status
      Network Connection: ${NetworkUtils.isNetworkAvailable()}
      isCallRunning: ${BestieApp.isCallRunning}
      isHost: ${Storage.isHost()}
      hasToCheckAvailability: ${Storage.hasToCheckAvailability()}
    """
            .trimIndent())

    if (Storage.isHost() && NetworkUtils.isNetworkAvailable() &&
        !BestieApp.isCallRunning &&
        Storage.hasToCheckAvailability()) {
      GlobalScope.launch {
        val host = UserManager.getCurrentHost()
        Timber.i("Host busy: ${host.busy}")
        if (host.busy) {
          HostManager.updateHostAvailability(HostManager.HostAvailabilityStatus.AVAILABLE) {
              MMKV.defaultMMKV().encode("check_host_availability", false)
          }
        }
      }
    }
  }
}
