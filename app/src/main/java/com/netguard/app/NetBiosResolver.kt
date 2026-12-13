package com.netguard.app

import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.nio.charset.Charset

/**
 * Простая реализация NBSTAT-запроса (NetBIOS Name Service, UDP/137).
 * Позволяет получить сетевое имя устройства без root — многие Windows-ПК,
 * принтеры и часть IoT-устройств отвечают на такой запрос.
 * Если устройство не отвечает (Android/iOS обычно не отвечают), возвращается null —
 * в этом случае в UI показывается производитель по MAC.
 */
object NetBiosResolver {

    private val QUERY: ByteArray = byteArrayOf(
        0x82.toByte(), 0x28, 0x00, 0x00, 0x00, 0x01, 0x00, 0x00,
        0x00, 0x00, 0x00, 0x00,
        0x20, 0x43, 0x4B, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41,
        0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41,
        0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41,
        0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x00,
        0x00, 0x21, 0x00, 0x01
    )

    fun resolve(ip: String, timeoutMs: Int = 600): String? {
        return try {
            DatagramSocket().use { socket ->
                socket.soTimeout = timeoutMs
                val addr = InetAddress.getByName(ip)
                val req = DatagramPacket(QUERY, QUERY.size, addr, 137)
                socket.send(req)

                val buf = ByteArray(1024)
                val resp = DatagramPacket(buf, buf.size)
                socket.receive(resp)
                parseName(buf)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun parseName(buf: ByteArray): String? {
        // Ответ NBSTAT: заголовок 12 байт, затем имя (1 байт), затем кол-во записей (1 байт),
        // затем записи по 18 байт: 15 байт имени + 1 байт суффикса + 2 байта флагов.
        try {
            val numNames = buf[56].toInt() and 0xFF
            if (numNames <= 0) return null
            val nameBytes = buf.copyOfRange(57, 57 + 15)
            val name = String(nameBytes, Charset.forName("US-ASCII")).trim()
            return if (name.isNotBlank()) name else null
        } catch (_: Exception) {
            return null
        }
    }
}
