package com.netguard.app

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.PopupMenu
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class DeviceAdapter(
    private val onToggleBlock: (Device) -> Unit,
    private val onWake: (Device) -> Unit,
    private val onPortScan: (Device) -> Unit,
    private val onPause: (Device, Int) -> Unit
) : RecyclerView.Adapter<DeviceAdapter.ViewHolder>() {

    private val items = mutableListOf<Device>()

    fun submitList(devices: List<Device>) {
        items.clear()
        items.addAll(devices)
        notifyDataSetChanged()
    }

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val name: TextView = view.findViewById(R.id.textName)
        val details: TextView = view.findViewById(R.id.textDetails)
        val blockButton: Button = view.findViewById(R.id.buttonBlock)
        val moreButton: ImageButton = view.findViewById(R.id.buttonMore)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_device, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val device = items[position]

        val prefix = when {
            device.isNew -> "\uD83C\uDD95 "
            !device.isOnline -> "\u26AA "
            else -> ""
        }
        holder.name.text = prefix + device.displayName
        holder.details.text = buildString {
            append(device.ip).append("   ").append(device.mac).append("   ").append(device.vendor)
            if (!device.isOnline) append("   (офлайн)")
        }

        when {
            device.isSelf || device.isGateway -> {
                holder.blockButton.visibility = View.GONE
            }
            !device.isOnline -> {
                holder.blockButton.visibility = View.GONE
            }
            else -> {
                holder.blockButton.visibility = View.VISIBLE
                holder.blockButton.text = if (device.isBlocked) "Разблокировать" else "Отключить"
                holder.blockButton.setOnClickListener { onToggleBlock(device) }
            }
        }

        if (device.isSelf) {
            holder.moreButton.visibility = View.GONE
        } else {
            holder.moreButton.visibility = View.VISIBLE
            holder.moreButton.setOnClickListener { anchor -> showMenu(anchor, device) }
        }
    }

    private fun showMenu(anchor: View, device: Device) {
        val popup = PopupMenu(anchor.context, anchor)
        popup.menu.add("Разбудить (Wake-on-LAN)")
        if (device.isOnline && !device.isGateway) {
            popup.menu.add("Сканировать порты")
            popup.menu.add("Пауза интернета на 15 мин")
            popup.menu.add("Пауза интернета на 60 мин")
        }
        popup.setOnMenuItemClickListener { item ->
            when (item.title) {
                "Разбудить (Wake-on-LAN)" -> onWake(device)
                "Сканировать порты" -> onPortScan(device)
                "Пауза интернета на 15 мин" -> onPause(device, 15)
                "Пауза интернета на 60 мин" -> onPause(device, 60)
            }
            true
        }
        popup.show()
    }

    override fun getItemCount(): Int = items.size
}
