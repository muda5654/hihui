package com.netguard.app

import android.app.*
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import kotlin.concurrent.thread

/**
 * Держит один фоновый root-процесс arp_tool на заблокированное устройство.
 * EXTRA_ACTION = ACTION_BLOCK запускает непрерывный спуфинг (пока сервис жив).
 * EXTRA_ACTION = ACTION_UNBLOCK один раз посылает корректный ARP и останавливает спуфинг.
 */
class BlockService : Service() {

    companion object {
        const val ACTION_BLOCK = "block"
        const val ACTION_UNBLOCK = "unblock"
        const val EXTRA_ACTION = "action"
        const val EXTRA_TARGET_IP = "target_ip"
        const val EXTRA_TARGET_MAC = "target_mac"
        const val EXTRA_GATEWAY_IP = "gateway_ip"
        const val EXTRA_GATEWAY_MAC = "gateway_mac"
        const val EXTRA_IFACE = "iface"
        private const val CHANNEL_ID = "netguard_block"

        fun start(
            context: Context, action: String, iface: String,
            targetIp: String, targetMac: String, gatewayIp: String, gatewayMac: String
        ) {
            val intent = Intent(context, BlockService::class.java).apply {
                putExtra(EXTRA_ACTION, action)
                putExtra(EXTRA_IFACE, iface)
                putExtra(EXTRA_TARGET_IP, targetIp)
                putExtra(EXTRA_TARGET_MAC, targetMac)
                putExtra(EXTRA_GATEWAY_IP, gatewayIp)
                putExtra(EXTRA_GATEWAY_MAC, gatewayMac)
            }
            context.startForegroundService(intent)
        }
    }

    // ip -> активный процесс блокировки
    private val activeProcesses = mutableMapOf<String, Process>()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.getStringExtra(EXTRA_ACTION) ?: return START_NOT_STICKY
        val iface = intent.getStringExtra(EXTRA_IFACE) ?: "wlan0"
        val targetIp = intent.getStringExtra(EXTRA_TARGET_IP) ?: return START_NOT_STICKY
        val targetMac = intent.getStringExtra(EXTRA_TARGET_MAC) ?: return START_NOT_STICKY
        val gatewayIp = intent.getStringExtra(EXTRA_GATEWAY_IP) ?: return START_NOT_STICKY
        val gatewayMac = intent.getStringExtra(EXTRA_GATEWAY_MAC) ?: ""

        ensureChannel()
        startForeground(1, buildNotification(activeProcesses.size))

        when (action) {
            ACTION_BLOCK -> {
                if (!activeProcesses.containsKey(targetIp)) {
                    val binPath = NativeTool.ensureInstalled(this)
                    val cmd = "$binPath $iface block $targetIp $targetMac $gatewayIp"
                    val process = RootShell.execPersistent(cmd)
                    activeProcesses[targetIp] = process
                }
            }
            ACTION_UNBLOCK -> {
                activeProcesses.remove(targetIp)?.destroy()
                if (gatewayMac.isNotBlank()) {
                    thread {
                        val binPath = NativeTool.ensureInstalled(this)
                        RootShell.exec("$binPath $iface restore $targetIp $targetMac $gatewayIp $gatewayMac")
                    }
                }
                if (activeProcesses.isEmpty()) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
        }

        updateNotification()
        return START_STICKY
    }

    override fun onDestroy() {
        // при уничтожении сервиса все блокировки снимаются, чтобы не оставлять сеть "подвешенной"
        activeProcesses.values.forEach { it.destroy() }
        activeProcesses.clear()
        super.onDestroy()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = getSystemService(NotificationManager::class.java)
            if (mgr.getNotificationChannel(CHANNEL_ID) == null) {
                mgr.createNotificationChannel(
                    NotificationChannel(CHANNEL_ID, "Блокировка устройств", NotificationManager.IMPORTANCE_LOW)
                )
            }
        }
    }

    private fun buildNotification(blockedCount: Int): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("NetGuard")
            .setContentText("Заблокировано устройств: $blockedCount")
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setOngoing(true)
            .build()
    }

    private fun updateNotification() {
        val mgr = getSystemService(NotificationManager::class.java)
        mgr.notify(1, buildNotification(activeProcesses.size))
    }
}
