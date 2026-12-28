package com.emudroid

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.graphics.drawable.DrawableCompat
import androidx.recyclerview.widget.RecyclerView

class ConsoleAdapter(
    private val context: Context,
    private val listener: (Console) -> Unit
) : RecyclerView.Adapter<ConsoleAdapter.ViewHolder>() {

    data class Item(val console: Console, val gameCount: Int)

    var items: List<Item> = emptyList()
        private set

    fun submit(list: List<Item>) {
        items = list
        notifyDataSetChanged()
    }

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val strip: View = view.findViewById(R.id.stripConsole)
        val icon: ImageView = view.findViewById(R.id.iconConsole)
        val name: TextView = view.findViewById(R.id.textConsoleName)
        val count: TextView = view.findViewById(R.id.textConsoleCount)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_console, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val console = item.console
        holder.strip.setBackgroundColor(console.color)
        holder.name.text = console.name
        holder.count.text = context.getString(R.string.games_count, item.gameCount)
        val drawable = DrawableCompat.wrap(holder.icon.drawable).mutate()
        DrawableCompat.setTint(drawable, console.color)
        holder.icon.setImageDrawable(drawable)
        holder.itemView.setOnClickListener { listener(console) }
    }

    override fun getItemCount(): Int = items.size
}
