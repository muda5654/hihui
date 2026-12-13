package com.netguard.app

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext

class ScanException(message: String) : Exception(message)

object DeviceScanner {

    /** Выполняет полный скан текущей Wi-Fi сети. Должен вызываться из корутины (IO-поток). */
    suspend fun scan(context: Context): List<Device> = withContext(Dispatchers.IO) {
        if (!RootShell.isRootAvailable()) {
            throw ScanException("Root недоступен. Проверьте Magisk/KernelSU и разрешение для приложения.")
        }

        val range = WifiInfoHelper.getCurrentRange(context)
            ?: throw ScanException("Не удалось определить параметры Wi-Fi. Подключены ли вы к сети?")

        val binPath = NativeTool.ensureInstalled(context)

        val cmd = "$binPath ${range.iface} scan ${range.startIp} ${range.endIp}"
        val lines = RootShell.exec(cmd)

        val devices = lines.mapNotNull { line ->
            val parts = line.trim().split(" ")
            if (parts.size != 2) return@mapNotNull null
            val ip = parts[0]
            val mac = parts[1]
            Device(
                ip = ip,
                mac = mac,
                vendor = OuiLookup.vendorFor(mac),
                isGateway = ip == range.gatewayIp,
                isSelf = ip == range.myIp
            )
        }.distinctBy { it.ip }

        // Резолвим hostname параллельно (NetBIOS, с таймаутом ~0.6с на устройство)
        val resolved = devices.map { device ->
            async {
                if (!device.isSelf) {
                    device.hostname = NetBiosResolver.resolve(device.ip) ?: ""
                }
                device
            }
        }.awaitAll()

        resolved.sortedWith(compareByDescending<Device> { it.isGateway }.thenBy { it.ip })
    }
}
