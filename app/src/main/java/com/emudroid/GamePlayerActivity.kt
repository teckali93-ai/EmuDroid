package com.emudroid

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.emudroid.databinding.ActivityGamePlayerBinding
import com.emudroid.RetroArchLauncher
import com.emudroid.emulator.CoreDownloader
import com.emudroid.emulator.CoreFactory
import com.emudroid.emulator.CoreResult
import com.emudroid.emulator.EmulatorCore
import com.emudroid.emulator.LibretroCore
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers

class GamePlayerActivity : AppCompatActivity() {
    private lateinit var binding: ActivityGamePlayerBinding
    private val repository by lazy { RomRepository(applicationContext) }

    private var gameUri = ""
    private var gameName = ""
    private var console = Consoles.all.first()
    private var core: EmulatorCore? = null
    private var bitmap: Bitmap? = null
    private val frameHandler = Handler(Looper.getMainLooper())
    private var frameRunnable: Runnable = Runnable { }
    private var isRunning = false
    private var downloadDialog: AlertDialog? = null
    private var downloadProgress: ProgressBar? = null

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

        // ---------- Chip-8: emulação embutida (funciona agora, sem NDK) ----------
        if (console.id == "chip8") {
            val result = CoreFactory.createFor(this, console)
            core = if (result is CoreResult.CoreAvailable) result.core else null
            if (core != null) {
                setupChip8Controls()
                loadRomAndStart()
            } else {
                binding.textNoCore.text = "Núcleo Chip-8 não disponível"
                binding.textNoCore.visibility = View.VISIBLE
                binding.emuDisplay.visibility = View.GONE
                binding.controlsPanel.visibility = View.GONE
            }
            return
        }

        // ---------- Outros consoles: baixar núcleo .so do buildbot libretro ----------
        binding.textNoCore.visibility = View.GONE
        binding.emuDisplay.visibility = View.GONE
        binding.controlsPanel.visibility = View.GONE

        startDownloadAndLoad()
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

    /** Inicia o download do núcleo .so e tenta carregá-lo. */
    private fun startDownloadAndLoad() {
        val consoleId = console.id
        val file = CoreDownloader.coreFile(this, console)
        if (file == null) {
            showNoCoreError("Não há núcleo disponível para ${console.name}.")
            return
        }

        if (file.exists()) {
            // já baixado: tenta carregar
            attemptLoadNativeCore()
            return
        }

        // mostra dialog de download
        showDownloadDialog()

        // baixa em background
        val job = GlobalScope.launch(Dispatchers.IO) {
            try {
                val resultFile = CoreDownloader.downloadIfNeeded(
                    this@GamePlayerActivity,
                    console,
                    onProgress = { current, total ->
                        // atualiza progresso (post para UI)
                        Handler(Looper.getMainLooper()).post {
                            downloadProgress?.let { pb ->
                                if (total > 0) pb.max = total.toInt()
                                pb.progress = current.toInt()
                            }
                        }
                    }
                )
                Handler(Looper.getMainLooper()).post {
                    downloadDialog?.dismiss()
                    if (resultFile != null && resultFile.exists()) {
                        attemptLoadNativeCore()
                    } else {
                        showDownloadFailed()
                    }
                }
            } catch (e: Exception) {
                Handler(Looper.getMainLooper()).post {
                    downloadDialog?.dismiss()
                    showDownloadFailed()
                }
            }
        }
    }

    /** Tenta carregar o núcleo nativo já baixado. */
    private fun attemptLoadNativeCore() {
        val core = LibretroCore(this, console)
        if (core.loadLibrary()) {
            this.core = core
            // tenta carregar o ROM pelo caminho (via JNI no futuro)
            loadRomPath()
        } else {
            showNativeLoadFailed()
        }
    }

    private fun loadRomPath() {
        // No futuro, aqui chamaria retro_load_game(caminho do ROM) via JNI.
        // Por enquanto, informa que o núcleo está carregado mas o binding JNI ainda precisa ser ajustado.
        Toast.makeText(
            this,
            "Núcleo de ${console.name} carregado. O binding JNI para rodar o jogo ainda está em ajustes.",
            Toast.LENGTH_LONG
        ).show()
        binding.textNoCore.text = "Núcleo ${console.name} carregado (.so). Aguardando binding JNI para rodar o jogo."
        binding.textNoCore.visibility = View.VISIBLE
    }

    private fun showDownloadDialog() {
        downloadProgress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal)
        downloadProgress?.max = 100
        downloadDialog = AlertDialog.Builder(this)
            .setTitle("Baixando núcleo de ${console.name}")
            .setMessage("Baixando o núcleo de emulação do buildbot oficial do libretro (32 bits).")
            .setView(downloadProgress)
            .setCancelable(false)
            .setNegativeButton("Cancelar") { _, _ ->
                downloadDialog = null
                finish()
            }
            .show()
    }

    private fun showDownloadFailed() {
        AlertDialog.Builder(this)
            .setTitle("Falha ao baixar núcleo")
            .setMessage(
                "Não foi possível baixar o núcleo de ${console.name} do buildbot do libretro. " +
                "Verifique sua internet e tente novamente, ou instale o RetroArch para jogar."
            )
            .setPositiveButton("Tentar RetroArch") { _, _ -> launchViaRetroArch() }
            .setNegativeButton("Fechar") { _, _ -> finish() }
            .setCancelable(false)
            .show()
    }

    private fun showNativeLoadFailed() {
        AlertDialog.Builder(this)
            .setTitle("Núcleo não pôde ser carregado")
            .setMessage(
                "O núcleo de ${console.name} foi baixado, mas não pôde ser carregado nativamente. " +
                "O binding JNI deste núcleo precisa ser implementado no código do app. " +
                "Você pode tentar abrir o jogo pelo RetroArch instalado no celular."
            )
            .setPositiveButton("Tentar RetroArch") { _, _ -> launchViaRetroArch() }
            .setNegativeButton("Fechar") { _, _ -> finish() }
            .setCancelable(false)
            .show()
    }

    private fun showNoCoreError(message: String) {
        binding.textNoCore.text = message
        binding.textNoCore.visibility = View.VISIBLE
    }

    /** Tenta abrir o jogo no RetroArch instalado no celular (fallback). */
    private fun launchViaRetroArch() {
        if (RetroArchLauncher.isInstalled(this)) {
            val ok = RetroArchLauncher.launch(this, console, RomFile(gameUri, gameName, console, 0, 0))
            if (ok) {
                finish()
            } else {
                showNotInstalled()
            }
        } else {
            showNotInstalled()
        }
    }

    private fun showNotInstalled() {
        AlertDialog.Builder(this)
            .setTitle("Instale o RetroArch")
            .setMessage(
                "Para jogar ${console.name}, instale o RetroArch (Play Store ou F-Droid) " +
                "e adicione o núcleo correspondente dentro dele."
            )
            .setPositiveButton("Instalar RetroArch") { _, _ ->
                val store = Intent(
                    android.content.Intent.ACTION_VIEW,
                    android.net.Uri.parse("https://play.google.com/store/apps/details?id=com.retroarch")
                )
                startActivity(store)
            }
            .setNegativeButton("Fechar") { _, _ -> finish() }
            .setCancelable(false)
            .show()
    }

    // ==================== Chip-8 embutido (abaixo) ====================

    private fun setupChip8Controls() {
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

        val btnSave = binding.root.findViewById<View>(R.id.btn_emu_save)
        val btnLoad = binding.root.findViewById<View>(R.id.btn_emu_load)
        val btnClose = binding.root.findViewById<View>(R.id.btn_emu_close)
        btnSave.setOnClickListener { promptAndSave() }
        btnLoad.setOnClickListener { promptAndLoad() }
        btnClose.setOnClickListener { stopEmulator(); finish() }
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
        val pixels: IntArray = c.display.copyOf()
        bitmap = Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
        binding.emuDisplay.setImageBitmap(bitmap)

        frameRunnable = Runnable {
            runFrameLoop(c, width, height)
        }
        frameHandler.postDelayed(frameRunnable, 16) // ~60 fps
    }

    private fun runFrameLoop(c: EmulatorCore, width: Int, height: Int) {
        if (!isRunning) return
        c.runFrame()
        val pixels: IntArray = c.display.copyOf()
        bitmap?.setPixels(pixels, 0, width, 0, 0, width, height)
        binding.emuDisplay.invalidate()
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
