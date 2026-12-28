package com.emudroid

import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.recyclerview.widget.LinearLayoutManager
import com.emudroid.databinding.ActivitySavesBinding
import java.text.DateFormat
import java.util.Date

class SavesActivity : AppCompatActivity() {
    private lateinit var binding: ActivitySavesBinding
    private val repository by lazy { RomRepository(applicationContext) }
    private lateinit var console: Console
    private lateinit var game: RomFile

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySavesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        console = Consoles.byId[intent.getStringExtra("console_id") ?: ""] ?: Consoles.all.first()
        game = RomFile(
            uri = intent.getStringExtra("game_uri") ?: "",
            name = intent.getStringExtra("game_name") ?: "Jogo",
            console = console,
            size = 0,
            lastModified = 0
        )
        title = "${getString(R.string.console_label, console.name)} — ${game.baseName}"
        binding.textSavesInfo.text = getString(R.string.console_label, console.name)

        loadSlots()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    private fun loadSlots() {
        val states = (1..4).map { slot ->
            SlotState(slot, repository.hasSave(console, game, slot), repository.saveDate(console, game, slot))
        }
        val adapter = SaveSlotAdapter(this, states) { slot, hadSave ->
            if (hadSave) {
                repository.clearSave(console, game, slot)
                Toast.makeText(this, R.string.deleted_ok, Toast.LENGTH_SHORT).show()
            } else {
                repository.saveStateBytes(console, game, slot, "emudroid-save\n".toByteArray())
                val savedWhen = DateFormat.getDateTimeInstance().format(Date())
                Toast.makeText(this, getString(R.string.saved_ok, savedWhen), Toast.LENGTH_SHORT).show()
            }
            loadSlots()
        }
        binding.recyclerSaves.adapter = adapter
        binding.recyclerSaves.layoutManager = LinearLayoutManager(this)
        binding.emptySaves.visibility = View.GONE
    }
}
