package com.netguard.app

import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var adapter: DeviceAdapter
    private lateinit var progressBar: ProgressBar
    private lateinit var statusText: TextView
    private lateinit var anomalyText: TextView
    private var currentRange: WifiRange? = null
    private var lastDevices: List<Device> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        progressBar = findViewById(R.id.progressBar)
        statusText = findViewById(R.id.textStatus)
        anomalyText = findViewById(R.id.textAnomaly)
        val recycler = findViewById<RecyclerView>(R.id.recyclerDevices)
        val scanButton = findViewById<Button>(R.id.buttonScan)

        adapter = DeviceAdapter(
            onToggleBlock = { device -> onToggleBlock(device) },
            onWake = { device -> onWake(device) },
            onPortScan = { device -> onPortScan(device) },
            onPause = { device, minutes -> onPauseInternet(device, minutes) }
        )
        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = adapter

        scanButton.setOnClickListener { runScan() }

        runScan()
    }

    private fun runScan() {
        progressBar.visibility = View.VISIBLE
        statusText.text = "Сканирование сети..."
        anomalyText.visibility = View.GONE

        CoroutineScope(Dispatchers.Main).launch {
            try {
                currentRange = WifiInfoHelper.getCurrentRange(this@MainActivity)
                val onlineDevices = DeviceScanner.scan(this@MainActivity)

                // новые устройства, которых раньше не видели
                val newDevices = DeviceHistoryStore.updateAndFindNew(this@MainActivity, onlineDevices)

                // устройства из истории, которые сейчас не ответили — показываем как офлайн
                val offlineDevices = DeviceHistoryStore.findOffline(this@MainActivity, onlineDevices)

                val fullList = onlineDevices + offlineDevices
                lastDevices = onlineDevices
                adapter.submitList(fullList)
                statusText.text = "Онлайн: ${onlineDevices.size}   Офлайн (известные ранее): ${offlineDevices.size}"

                if (newDevices.isNotEmpty()) {
                    val names = newDevices.joinToString(", ") { it.mac }
                    Toast.makeText(this@MainActivity, "Новое устройство в сети: $names", Toast.LENGTH_LONG).show()
                }

                val anomaly = ArpAnomalyChecker.checkGatewaySpoofing(this@MainActivity, onlineDevices)
                if (anomaly != null) {
                    anomalyText.text = "⚠ $anomaly"
                    anomalyText.visibility = View.VISIBLE
                }

            } catch (e: ScanException) {
                statusText.text = e.message
                Toast.makeText(this@MainActivity, e.message, Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                statusText.text = "Ошибка: ${e.message}"
            } finally {
                progressBar.visibility = View.GONE
            }
        }
    }

    private fun onToggleBlock(device: Device) {
        val range = currentRange ?: return
        val gatewayMac = findGatewayMac() ?: ""

        if (!device.isBlocked) {
            BlockService.start(
                this, BlockService.ACTION_BLOCK, range.iface,
                device.ip, device.mac, range.gatewayIp, gatewayMac
            )
            device.isBlocked = true
            Toast.makeText(this, "${device.displayName}: отключаю от сети", Toast.LENGTH_SHORT).show()
        } else {
            PauseScheduler.cancel(this, device.ip)
            BlockService.start(
                this, BlockService.ACTION_UNBLOCK, range.iface,
                device.ip, device.mac, range.gatewayIp, gatewayMac
            )
            device.isBlocked = false
            Toast.makeText(this, "${device.displayName}: доступ восстановлен", Toast.LENGTH_SHORT).show()
        }
        adapter.notifyDataSetChanged()
    }

    private fun onPauseInternet(device: Device, minutes: Int) {
        val range = currentRange ?: return
        val gatewayMac = findGatewayMac() ?: ""

        BlockService.start(
            this, BlockService.ACTION_BLOCK, range.iface,
            device.ip, device.mac, range.gatewayIp, gatewayMac
        )
        PauseScheduler.scheduleAutoUnblock(
            this, minutes, range.iface, device.ip, device.mac, range.gatewayIp, gatewayMac
        )
        device.isBlocked = true
        adapter.notifyDataSetChanged()
        Toast.makeText(this, "${device.displayName}: интернет приостановлен на $minutes мин", Toast.LENGTH_SHORT).show()
    }

    private fun onWake(device: Device) {
        val range = currentRange
        val broadcastIp = range?.broadcastIp ?: "255.255.255.255"
        val ok = WakeOnLan.wake(device.mac, broadcastIp)
        Toast.makeText(
            this,
            if (ok) "Magic packet отправлен на ${device.mac}" else "Не удалось отправить Wake-on-LAN",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun onPortScan(device: Device) {
        val dialog = AlertDialog.Builder(this)
            .setTitle("Сканирование портов ${device.ip}")
            .setMessage("Идёт сканирование...")
            .setCancelable(false)
            .show()

        CoroutineScope(Dispatchers.Main).launch {
            val openPorts = PortScanner.scan(device.ip)
            dialog.dismiss()

            val message = if (openPorts.isEmpty()) {
                "Открытых портов из проверяемого списка не найдено."
            } else {
                openPorts.joinToString("\n") { (port, label) -> "• $port — $label" }
            }

            AlertDialog.Builder(this@MainActivity)
                .setTitle("Порты ${device.displayName} (${device.ip})")
                .setMessage(message)
                .setPositiveButton("ОК", null)
                .show()
        }
    }

    private fun findGatewayMac(): String? {
        return lastDevices.firstOrNull { it.isGateway }?.mac
    }
}
