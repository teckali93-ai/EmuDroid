package com.emudroid

import android.app.AlertDialog
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.emudroid.databinding.ActivityGamePlayerBinding
import com.emudroid.emulator.CoreFactory
import com.emudroid.emulator.CoreResult
import com.emudroid.emulator.EmulatorCore

class GamePlayerActivity : AppCompatActivity() {
    private lateinit var binding: ActivityGamePlayerBinding
    private val repository by lazy { RomRepository(applicationContext) }

    private var gameUri = ""
    private var gameName = ""
    private var console = Consoles.all.first()
    private var core: EmulatorCore? = null
    private var bitmap: Bitmap? = null
    private val frameHandler = Handler(Looper.getMainLooper())
    private var frameRunnable: Runnable = {}
    private var isRunning = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGamePlayerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        gameUri = intent.getStringExtra("game_uri") ?: ""
        gameName = intent.getStringExtra("game_name") ?: getString(R.string.app_name)
        console = Consoles.byId[intent.getStringExtra("console_id") ?: ""] ?: Consoles.all.first()

        binding.textGameOverlay.text = gameName
        binding.chipConsoleOverlay.text = console.name
        binding.chipConsoleOverlay.setTextColor(console.color)

        // Tenta criar o núcleo de emulação para este console
        val result = CoreFactory.createFor(console)
        core = when (result) {
            is CoreResult.CoreAvailable -> result.core
            is CoreResult.Error -> {
                binding.textNoCore.text = result.message
                binding.textNoCore.visibility = View.VISIBLE
                binding.emuDisplay.visibility = View.GONE
                binding.controlsPanel.visibility = View.GONE
                null
            }
            is CoreResult.NoCoreAvailable -> null
        }

        if (core != null) {
            loadRomAndStart()
        }

        // Teclado hexadecimal do Chip-8 (0x1..0xF, 0x0)
        val keyIds = intArrayOf(
            R.id.key_1, R.id.key_2, R.id.key_3, R.id.key_c,
            R.id.key_4, R.id.key_5, R.id.key_6, R.id.key_d,
            R.id.key_7, R.id.key_8, R.id.key_9, R.id.key_e,
            R.id.key_a, R.id.key_0, R.id.key_b, R.id.key_f
        )
        val chipKeys = intArrayOf(
            0x1, 0x2, 0x3, 0xC,
            0x4, 0x5, 0x6, 0xD,
            0x7, 0x8, 0x9, 0xE,
            0xA, 0x0, 0xB, 0xF
        )
        for (i in keyIds.indices) {
            val btn = binding.root.findViewById<View>(keyIds[i])
            val key = chipKeys[i]
            btn.setOnTouchListener { _, event ->
                if (core == null) return@setOnTouchListener false
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        core!!.keyDown(key)
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        core!!.keyUp(key)
                        true
                    }
                    else -> false
                }
            }
        }

        binding.btn_emu_save.setOnClickListener { promptAndSave() }
        binding.btn_emu_load.setOnClickListener { promptAndLoad() }
        binding.btn_emu_close.setOnClickListener { stopEmulator(); finish() }
    }

    override fun onOptionsItemSelected(item: android.view.MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            stopEmulator()
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    override fun onPause() {
        super.onPause()
        stopEmulator()
    }

    override fun onResume() {
        super.onResume()
        if (core != null && !isRunning) {
            startFrameLoop()
        }
    }

    override fun onDestroy() {
        stopEmulator()
        core?.release()
        super.onDestroy()
    }

    private fun loadRomAndStart() {
        val uri = Uri.parse(gameUri)
        try {
            contentResolver.openInputStream(uri)?.use { stream ->
                val bytes = readFully(stream)
                if (core!!.loadRom(bytes)) {
                    startFrameLoop()
                } else {
                    Toast.makeText(this, "Falha ao carregar ROM", Toast.LENGTH_LONG).show()
                }
            } ?: run {
                Toast.makeText(this, "Não foi possível abrir o arquivo", Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Erro ao ler ROM: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun readFully(stream: java.io.InputStream): ByteArray {
        val buffer = ByteArray(8192)
        val out = java.io.ByteArrayOutputStream()
        var read: Int
        while (stream.read(buffer).also { read = it } >= 0) {
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun startFrameLoop() {
        if (isRunning) return
        isRunning = true

        val c = core!!
        val width = c.displayWidth
        val height = c.displayHeight
        bitmap = Bitmap.createBitmap(c.display.toTypedArray(), width, height, Bitmap.Config.ARGB_8888)
        binding.emuDisplay.setImageBitmap(bitmap)

        frameRunnable = object : Runnable {
            override fun run() {
                if (!isRunning) return
                c.runFrame()
                val pixels = c.display.toTypedArray()
                bitmap?.setPixels(pixels, 0, width, 0, 0, width, height)
                binding.emuDisplay.invalidate()
                frameHandler.postDelayed(this, 16) // ~60 fps
            }
        }
        frameHandler.postDelayed(frameRunnable, 16)
    }

    private fun stopEmulator() {
        isRunning = false
        frameHandler.removeCallbacks(frameRunnable)
    }

    private fun promptAndSave() {
        val c = core ?: return
        AlertDialog.Builder(this)
            .setTitle("Salvar em qual slot?")
            .setItems(arrayOf("Slot 1", "Slot 2", "Slot 3", "Slot 4")) { _, which ->
                val slot = which + 1
                repository.saveStateBytes(console, currentRom(), slot, c.saveState())
                Toast.makeText(this, "Salvo no slot $slot", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancelar") { _, _ -> }
            .show()
    }

    private fun promptAndLoad() {
        val c = core ?: return
        val file = currentRom()
        AlertDialog.Builder(this)
            .setTitle("Carregar de qual slot?")
            .setItems(arrayOf("Slot 1", "Slot 2", "Slot 3", "Slot 4")) { _, which ->
                val slot = which + 1
                val data = repository.loadStateBytes(console, file, slot) ?: return@setItems
                if (c.loadState(data)) {
                    Toast.makeText(this, "Carregado slot $slot", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Falha ao carregar slot $slot", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancelar") { _, _ -> }
            .show()
    }

    private fun currentRom(): RomFile =
        RomFile(gameUri, gameName, console, 0, 0)
}
