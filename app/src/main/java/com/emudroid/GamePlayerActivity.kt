package com.emudroid

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.TextUtils
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.emudroid.databinding.ActivityGamePlayerBinding
import java.text.DateFormat
import java.util.Date
import java.util.Locale

class GamePlayerActivity : AppCompatActivity() {
    private lateinit var binding: ActivityGamePlayerBinding
    private val repository by lazy { RomRepository(applicationContext) }

    private var gameUri = ""
    private var gameName = ""
    private var console = Consoles.all.first()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGamePlayerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        gameUri = intent.getStringExtra("game_uri") ?: ""
        gameName = intent.getStringExtra("game_name") ?: getString(R.string.app_name)
        console = Consoles.byId[intent.getStringExtra("console_id") ?: ""] ?: Consoles.all.first()

        binding.textGame.text = gameName
        binding.chipConsole.text = console.name
        binding.chipConsole.setTextColor(console.color)

        showControls(console.controlLayout)

        binding.buttonLaunch.setOnClickListener { launchGame() }
        binding.buttonSave.setOnClickListener { toggleSave(true) }
        binding.buttonLoad.setOnClickListener { toggleSave(false) }
        binding.buttonClose.setOnClickListener { finish() }
    }

    override fun onOptionsItemSelected(item: android.view.MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    private fun showControls(layout: ControlLayout) {
        val container = binding.controlsContainer
        container.removeAllViews()
        val resId = when (layout) {
            ControlLayout.SIMPLE -> R.layout.control_simple
            ControlLayout.FOUR_BUTTON -> R.layout.control_four
            ControlLayout.SIX_BUTTON -> R.layout.control_six
            ControlLayout.PLAYSTATION -> R.layout.control_playstation
            ControlLayout.N64 -> R.layout.control_n64
            ControlLayout.DREAMCAST -> R.layout.control_dreamcast
        }
        val view = layoutInflater.inflate(resId, container, false)
        container.addView(view)

        val listener = object : ControlListener {
            override fun onButton(button: String) {
                Toast.makeText(this@GamePlayerActivity, "Botao: $button", Toast.LENGTH_SHORT).show()
            }
        }
        wireButtons(view, listener)
    }

    private fun wireButtons(view: View, listener: ControlListener) {
        val ids = intArrayOf(
            R.id.btn_up, R.id.btn_down, R.id.btn_left, R.id.btn_right,
            R.id.btn_a, R.id.btn_b, R.id.btn_x, R.id.btn_y,
            R.id.btn_l1, R.id.btn_r1, R.id.btn_l2, R.id.btn_r2,
            R.id.btn_start, R.id.btn_select, R.id.btn_z,
            R.id.btn_c_up, R.id.btn_c_down, R.id.btn_c_left, R.id.btn_c_right
        )
        for (id in ids) {
            view.findViewById<Button>(id)?.setOnClickListener {
                val name = view.resources.getResourceEntryName(id).removePrefix("btn_").uppercase(Locale.getDefault())
                listener.onButton(name)
            }
        }
    }

    private fun launchGame() {
        if (TextUtils.isEmpty(gameUri)) return
        val uri = Uri.parse(gameUri)
        val mime = if (gameUri.endsWith(".zip", ignoreCase = true)) "application/zip" else "application/octet-stream"
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            startActivity(Intent.createChooser(intent, getString(R.string.open_with)))
        } catch (e: Exception) {
            Toast.makeText(this, R.string.no_app, Toast.LENGTH_LONG).show()
        }
    }

    private fun toggleSave(save: Boolean) {
        val game = RomFile(gameUri, gameName, console, 0, 0)
        val slots = repository.listSaveSlots(console, game)
        if (slots.isEmpty()) {
            if (save) repository.writeSaveMarker(console, game, 1)
            Toast.makeText(this, if (save) R.string.saved_ok else R.string.empty_slot, Toast.LENGTH_SHORT).show()
            return
        }
        AlertDialog.Builder(this)
            .setTitle(if (save) getString(R.string.save_state) else getString(R.string.load_state))
            .setItems(slots.map { getString(R.string.slot_title, it) }.toTypedArray()) { _, which ->
                val slot = slots[which]
                if (save) {
                    repository.writeSaveMarker(console, game, slot)
                    val when = DateFormat.getDateTimeInstance().format(Date())
                    Toast.makeText(this, getString(R.string.saved_ok, when), Toast.LENGTH_SHORT).show()
                } else if (repository.hasSave(console, game, slot)) {
                    Toast.makeText(this, R.string.loaded_ok, Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, R.string.empty_slot, Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton(getString(R.string.close)) { _, _ -> }
            .show()
    }
}
