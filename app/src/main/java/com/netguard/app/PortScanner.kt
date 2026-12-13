package com.netguard.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

object PortScanner {

    // Порты, которые чаще всего интересны в домашней сети: веб-интерфейсы роутеров/камер,
    // telnet/ssh с дефолтными паролями на IoT, RTSP камер видеонаблюдения, принтеры и т.д.
    val COMMON_PORTS: List<Pair<Int, String>> = listOf(
        21 to "FTP",
        22 to "SSH",
        23 to "Telnet",
        80 to "HTTP (веб-интерфейс)",
        443 to "HTTPS",
        554 to "RTSP (IP-камера)",
        1900 to "UPnP",
        5000 to "UPnP/NAS",
        7547 to "TR-069 (управление роутером)",
        8080 to "HTTP-alt",
        8443 to "HTTPS-alt",
        8554 to "RTSP-alt",
        9100 to "Принтер (RAW)",
        37777 to "DVR/IP-камера"
    )

    suspend fun scan(
        ip: String,
        ports: List<Pair<Int, String>> = COMMON_PORTS,
        timeoutMs: Int = 400
    ): List<Pair<Int, String>> = withContext(Dispatchers.IO) {
        ports.map { (port, label) ->
            async {
                val open = try {
                    Socket().use { s ->
                        s.connect(InetSocketAddress(ip, port), timeoutMs)
                        true
                    }
                } catch (_: Exception) {
                    false
                }
                if (open) port to label else null
            }
        }.awaitAll().filterNotNull()
    }
}
