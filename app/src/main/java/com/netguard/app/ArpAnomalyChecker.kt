package com.netguard.app

import android.content.Context

object ArpAnomalyChecker {

    private const val PREFS = "netguard_arp_baseline"
    private const val KEY_GATEWAY_MAC = "gateway_mac"

    /**
     * Сверяет MAC шлюза с "эталонным" значением из прошлого скана.
     * Если он внезапно изменился — это главный признак того, что кто-то в сети
     * прямо сейчас делает ARP-спуфинг (выдаёт себя за роутер), в том числе
     * потенциально против самого этого телефона.
     * Возвращает текст предупреждения либо null, если всё штатно.
     */
    fun checkGatewaySpoofing(context: Context, devices: List<Device>): String? {
        val gateway = devices.firstOrNull { it.isGateway } ?: return null
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val knownMac = prefs.getString(KEY_GATEWAY_MAC, null)

        if (knownMac == null) {
            prefs.edit().putString(KEY_GATEWAY_MAC, gateway.mac).apply()
            return null
        }
        if (knownMac != gateway.mac) {
            return "MAC шлюза изменился: было $knownMac, стало ${gateway.mac}. " +
                "Возможен ARP-спуфинг в сети (кто-то выдаёт себя за роутер) — " +
                "либо вы недавно заменили роутер."
        }
        return null
    }

    /** Сбросить эталонный MAC шлюза вручную (например, после замены роутера). */
    fun resetBaseline(context: Context, newGatewayMac: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_GATEWAY_MAC, newGatewayMac).apply()
    }
}
