package com.netguard.app

data class Device(
    val ip: String,
    val mac: String,
    var vendor: String = "Неизвестно",
    var hostname: String = "",
    var isGateway: Boolean = false,
    var isSelf: Boolean = false,
    var isBlocked: Boolean = false,
    var isOnline: Boolean = true,
    var isNew: Boolean = false
) {
    val displayName: String
        get() = when {
            isSelf -> "Это устройство"
            isGateway -> "Роутер (шлюз)"
            hostname.isNotBlank() -> hostname
            else -> vendor
        }
}
