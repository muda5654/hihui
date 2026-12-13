package com.netguard.app

import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

object WakeOnLan {

    /** Отправляет "magic packet" на broadcast-адрес сети. MAC в формате "AA:BB:CC:DD:EE:FF". */
    fun wake(mac: String, broadcastIp: String, port: Int = 9): Boolean {
        return try {
            val macBytes = mac.split(":", "-")
                .map { it.toInt(16).toByte() }
                .toByteArray()
            if (macBytes.size != 6) return false

            val packet = ByteArray(6 + 16 * 6)
            for (i in 0 until 6) packet[i] = 0xFF.toByte()
            for (i in 0 until 16) System.arraycopy(macBytes, 0, packet, 6 + i * 6, 6)

            DatagramSocket().use { socket ->
                socket.broadcast = true
                val addr = InetAddress.getByName(broadcastIp)
                socket.send(DatagramPacket(packet, packet.size, addr, port))
            }
            true
        } catch (_: Exception) {
            false
        }
    }
}
