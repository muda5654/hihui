package com.netguard.app

import android.content.Context
import org.json.JSONObject
import java.io.File

data class HistoryEntry(
    val mac: String,
    var lastIp: String,
    var firstSeen: Long,
    var lastSeen: Long,
    var label: String = ""
)

object DeviceHistoryStore {
    private const val FILE_NAME = "known_devices.json"

    fun load(context: Context): MutableMap<String, HistoryEntry> {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return mutableMapOf()
        return try {
            val json = JSONObject(file.readText())
            val map = mutableMapOf<String, HistoryEntry>()
            json.keys().forEach { mac ->
                val o = json.getJSONObject(mac)
                map[mac] = HistoryEntry(
                    mac = mac,
                    lastIp = o.optString("lastIp"),
                    firstSeen = o.optLong("firstSeen"),
                    lastSeen = o.optLong("lastSeen"),
                    label = o.optString("label")
                )
            }
            map
        } catch (_: Exception) {
            mutableMapOf()
        }
    }

    fun save(context: Context, entries: Map<String, HistoryEntry>) {
        val json = JSONObject()
        entries.forEach { (mac, e) ->
            val o = JSONObject()
            o.put("lastIp", e.lastIp)
            o.put("firstSeen", e.firstSeen)
            o.put("lastSeen", e.lastSeen)
            o.put("label", e.label)
            json.put(mac, o)
        }
        File(context.filesDir, FILE_NAME).writeText(json.toString())
    }

    /**
     * Обновляет историю по результатам скана.
     * Возвращает подмножество устройств, которые видим впервые (новые в сети).
     */
    fun updateAndFindNew(context: Context, devices: List<Device>): List<Device> {
        val history = load(context)
        val now = System.currentTimeMillis()
        val newDevices = mutableListOf<Device>()

        devices.forEach { device ->
            val existing = history[device.mac]
            if (existing == null) {
                history[device.mac] = HistoryEntry(device.mac, device.ip, now, now)
                if (!device.isSelf) {
                    device.isNew = true
                    newDevices.add(device)
                }
            } else {
                existing.lastIp = device.ip
                existing.lastSeen = now
            }
        }
        save(context, history)
        return newDevices
    }

    /** Устройства из истории, которых НЕТ в текущем скане — показываем их как "офлайн". */
    fun findOffline(context: Context, currentDevices: List<Device>): List<Device> {
        val history = load(context)
        val onlineMacs = currentDevices.map { it.mac }.toSet()
        return history.values
            .filter { it.mac !in onlineMacs }
            .map { entry ->
                Device(
                    ip = entry.lastIp,
                    mac = entry.mac,
                    vendor = OuiLookup.vendorFor(entry.mac),
                    hostname = entry.label,
                    isOnline = false
                )
            }
    }
}
