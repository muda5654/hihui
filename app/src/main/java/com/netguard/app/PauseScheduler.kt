package com.netguard.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock

object PauseScheduler {

    /** Планирует автоматическую разблокировку устройства через delayMinutes минут. */
    fun scheduleAutoUnblock(
        context: Context, delayMinutes: Int, iface: String,
        targetIp: String, targetMac: String, gatewayIp: String, gatewayMac: String
    ) {
        val intent = Intent(context, AutoUnblockReceiver::class.java).apply {
            putExtra(BlockService.EXTRA_IFACE, iface)
            putExtra(BlockService.EXTRA_TARGET_IP, targetIp)
            putExtra(BlockService.EXTRA_TARGET_MAC, targetMac)
            putExtra(BlockService.EXTRA_GATEWAY_IP, gatewayIp)
            putExtra(BlockService.EXTRA_GATEWAY_MAC, gatewayMac)
        }
        // уникальный requestCode на устройство, чтобы разные таймеры не перезаписывали друг друга
        val requestCode = targetIp.hashCode()
        val pending = PendingIntent.getBroadcast(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAt = SystemClock.elapsedRealtime() + delayMinutes * 60_000L
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pending)
    }

    /** Отменяет ранее запланированную авто-разблокировку (если пользователь снял блокировку вручную раньше). */
    fun cancel(context: Context, targetIp: String) {
        val intent = Intent(context, AutoUnblockReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context, targetIp.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending)
    }
}

class AutoUnblockReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val iface = intent.getStringExtra(BlockService.EXTRA_IFACE) ?: return
        val targetIp = intent.getStringExtra(BlockService.EXTRA_TARGET_IP) ?: return
        val targetMac = intent.getStringExtra(BlockService.EXTRA_TARGET_MAC) ?: return
        val gatewayIp = intent.getStringExtra(BlockService.EXTRA_GATEWAY_IP) ?: return
        val gatewayMac = intent.getStringExtra(BlockService.EXTRA_GATEWAY_MAC) ?: ""
        BlockService.start(context, BlockService.ACTION_UNBLOCK, iface, targetIp, targetMac, gatewayIp, gatewayMac)
    }
}
