package com.example.network

import android.content.Context
import android.net.wifi.WifiManager
import java.net.Inet4Address
import java.net.NetworkInterface
import java.security.SecureRandom

object NetworkUtils {
  private val secureRandom = SecureRandom()

  fun generatePairingPin(): String {
    val number = 1000 + secureRandom.nextInt(9000)
    return number.toString()
  }

  /**
   * Returns the device's local Wi-Fi/LAN IPv4 address using NetworkInterface enumeration
   * (with WifiManager fallback) so it works across Android 7–16 without requiring location perms.
   */
  fun getLocalIpv4Address(context: Context): String {
    try {
      val interfaces = NetworkInterface.getNetworkInterfaces()
      var fallback: String? = null
      while (interfaces != null && interfaces.hasMoreElements()) {
        val ni = interfaces.nextElement()
        if (!ni.isUp || ni.isLoopback) continue
        val addrs = ni.inetAddresses
        while (addrs.hasMoreElements()) {
          val addr = addrs.nextElement()
          if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
            val host = addr.hostAddress ?: continue
            if (ni.name.startsWith("wlan", ignoreCase = true) ||
              ni.name.startsWith("eth", ignoreCase = true)
            ) {
              return host
            }
            if (fallback == null) fallback = host
          }
        }
      }
      if (fallback != null) return fallback
    } catch (_: Exception) {
      // Fall through to WifiManager
    }

    return try {
      val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
      @Suppress("DEPRECATION")
      val ipInt = wm?.connectionInfo?.ipAddress ?: 0
      if (ipInt == 0) {
        "127.0.0.1"
      } else {
        "%d.%d.%d.%d".format(
          ipInt and 0xFF,
          (ipInt shr 8) and 0xFF,
          (ipInt shr 16) and 0xFF,
          (ipInt shr 24) and 0xFF,
        )
      }
    } catch (_: Exception) {
      "127.0.0.1"
    }
  }
}
