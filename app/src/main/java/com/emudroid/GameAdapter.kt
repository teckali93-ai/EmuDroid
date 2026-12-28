package com.emudroid

import android.content.Context
import android.text.Formatter
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.graphics.drawable.DrawableCompat
import androidx.recyclerview.widget.RecyclerView

class GameAdapter(
    private val context: Context,
    private val onGameClick: (RomFile) -> Unit,
    private val onSaveClick: (RomFile) -> Unit
) : RecyclerView.Adapter<GameAdapter.ViewHolder>() {

    var items: List<RomFile> = emptyList()
        private set

    fun submit(list: List<RomFile>) {
        items = list
        notifyDataSetChanged()
    }

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val icon: ImageView = view.findViewById(R.id.iconGame)
        val name: TextView = view.findViewById(R.id.textGameName)
        val chip: TextView = view.findViewById(R.id.textConsoleChip)
        val chipColor: View = view.findViewById(R.id.chipConsoleColor)
        val size: TextView = view.findViewById(R.id.textGameSize)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_game, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val game = items[position]
        val console = game.console
        holder.name.text = game.baseName
        holder.chip.text = console.name
        holder.chipColor.backgroundColor = console.color
        holder.size.text = Formatter.formatShortFileSize(context, game.size)
        val drawable = DrawableCompat.wrap(holder.icon.drawable).mutate()
        DrawableCompat.setTint(drawable, console.color)
        holder.icon.setImageDrawable(drawable)
        holder.itemView.setOnClickListener { onGameClick(game) }
        holder.itemView.setOnLongClickListener {
            onSaveClick(game)
            true
        }
    }

    override fun getItemCount(): Int = items.size
}
