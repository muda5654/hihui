package com.netguard.app

import android.content.Context
import android.net.wifi.WifiManager
import java.net.Inet4Address
import java.net.NetworkInterface

data class WifiRange(
    val iface: String,
    val myIp: String,
    val gatewayIp: String,
    val startIp: String,
    val endIp: String,
    val broadcastIp: String,
    val prefixLength: Int
)

object WifiInfoHelper {

    fun getCurrentRange(context: Context): WifiRange? {
        val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val dhcp = wm.dhcpInfo ?: return null

        val myIpInt = dhcp.ipAddress
        val maskInt = dhcp.netmask
        val gatewayInt = dhcp.gateway
        if (myIpInt == 0) return null

        val myIp = intToIp(myIpInt)
        val gatewayIp = intToIp(gatewayInt)

        val networkInt = myIpInt and maskInt
        val broadcastInt = networkInt or maskInt.inv()

        // первый и последний адреса хоста в подсети (исключая адрес сети и broadcast)
        val startInt = networkInt + 1
        val endInt = broadcastInt - 1

        val prefixLength = Integer.bitCount(maskInt)
        val iface = findWifiInterfaceName(myIp) ?: "wlan0"

        return WifiRange(
            iface = iface,
            myIp = myIp,
            gatewayIp = gatewayIp,
            startIp = intToIp(startInt),
            endIp = intToIp(endInt),
            broadcastIp = intToIp(broadcastInt),
            prefixLength = prefixLength
        )
    }

    private fun intToIp(value: Int): String {
        // DhcpInfo хранит адреса в little-endian
        return "${value and 0xFF}.${value shr 8 and 0xFF}.${value shr 16 and 0xFF}.${value shr 24 and 0xFF}"
    }

    private fun findWifiInterfaceName(myIp: String): String? {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
            for (ni in interfaces) {
                for (addr in ni.inetAddresses) {
                    if (addr is Inet4Address && addr.hostAddress == myIp) {
                        return ni.name
                    }
                }
            }
        } catch (_: Exception) { }
        return null
    }
}
