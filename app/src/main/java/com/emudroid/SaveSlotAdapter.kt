package com.emudroid

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.DateFormat
import java.util.Date

data class SlotState(val slot: Int, val hasSave: Boolean, val lastModified: Long = 0)

class SaveSlotAdapter(
    private val context: Context,
    private val items: List<SlotState>,
    private val onToggle: (Int, Boolean) -> Unit // slot, jaTinhaSave
) : RecyclerView.Adapter<SaveSlotAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val slot: TextView = view.findViewById(R.id.textSlot)
        val date: TextView = view.findViewById(R.id.textSlotDate)
        val action: android.widget.Button = view.findViewById(R.id.buttonSlotAction)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_slot, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val state = items[position]
        holder.slot.text = context.getString(R.string.slot_title, state.slot)
        if (state.hasSave) {
            holder.date.text = DateFormat.getDateTimeInstance().format(Date(state.lastModified))
            holder.action.text = context.getString(R.string.deleted_ok)
        } else {
            holder.date.text = context.getString(R.string.empty_slot)
            holder.action.text = context.getString(R.string.save_state)
        }
        holder.action.setOnClickListener { onToggle(state.slot, state.hasSave) }
    }

    override fun getItemCount(): Int = items.size
}
