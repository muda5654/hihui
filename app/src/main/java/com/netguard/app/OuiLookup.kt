package com.netguard.app

/**
 * Небольшая встроенная таблица OUI → производитель (только самые частые).
 * Для полного покрытия скачайте актуальный список IEEE OUI
 * (https://standards-oui.ieee.org/oui/oui.txt), сконвертируйте в map "AA:BB:CC" -> "Vendor"
 * и подключите как assets/oui.csv, подгружая в map при старте приложения.
 */
object OuiLookup {

    private val table = mapOf(
        "DC:A6:32" to "Raspberry Pi",
        "B8:27:EB" to "Raspberry Pi",
        "F4:F5:D8" to "Google",
        "DA:A1:19" to "Google",
        "AC:DE:48" to "Apple",
        "F0:18:98" to "Apple",
        "3C:22:FB" to "Apple",
        "A4:83:E7" to "Apple",
        "00:1A:11" to "Google",
        "FC:A1:3E" to "Samsung",
        "8C:79:F5" to "Samsung",
        "5C:0A:5B" to "Xiaomi",
        "64:09:80" to "Xiaomi",
        "28:6C:07" to "Xiaomi",
        "00:1D:D8" to "Microsoft",
        "7C:ED:8D" to "Hon Hai (роутеры/ТВ-приставки)",
        "00:14:BF" to "Cisco-Linksys",
        "00:1F:33" to "Netgear",
        "C0:4A:00" to "TP-Link",
        "50:C7:BF" to "TP-Link",
        "B0:4E:26" to "Xiaomi",
        "E4:5F:01" to "Raspberry Pi",
    )

    fun vendorFor(mac: String): String {
        val prefix = mac.uppercase().take(8) // "AA:BB:CC"
        return table[prefix] ?: "Неизвестно"
    }
}
