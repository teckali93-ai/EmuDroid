package com.emudroid

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.charset.Charset
import java.util.*

class RomRepository(private val context: Context) {
    private val prefs = context.getSharedPreferences("emudroid_prefs", Context.MODE_PRIVATE)

    companion object {
        const val KEY_FOLDER = "folder_uri"
        const val SAVE_SLOTS = 4
    }

    /** URI da pasta escolhida pelo usuario (persistida entre reinicializacoes). */
    var folderUri: String?
        get() = prefs.getString(KEY_FOLDER, null)
        set(value) {
            prefs.edit().putString(KEY_FOLDER, value).apply()
        }

    fun selectFolder(uri: Uri) {
        context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION
        )
        folderUri = uri.toString()
    }

    fun clearFolder() {
        prefs.edit().remove(KEY_FOLDER).apply()
    }

    /**
     * Varre a pasta selecionada (recursivamente), detecta jogos e agrupa por console.
     * Roda em thread de background.
     */
    suspend fun scan(): Map<Console, List<RomFile>> {
        val uri = folderUri ?: return emptyMap()
        return withContext(Dispatchers.Default) {
            val doc = androidx.documentfile.provider.DocumentFile.fromTreeUri(context, Uri.parse(uri)) ?: return@withContext emptyMap()
            val files = mutableListOf<RomFile>()
            collect(doc, files)
            val grouped = files.groupBy { it.console }
            val result = linkedMapOf<Console, List<RomFile>>()
            for (key in grouped.keys.sortedBy { it.name }) {
                result[key] = grouped[key]!!.sortedBy { it.name.lowercase() }
            }
            return@withContext result
        }
    }

    private fun collect(doc: androidx.documentfile.provider.DocumentFile, out: MutableList<RomFile>) {
        for (file in doc.listFiles() ?: emptyArray()) {
            if (file.isDirectory) {
                collect(file, out)
            } else {
                val name = file.name ?: continue
                val console = ConsoleDetector.detect(name) ?: continue
                out.add(
                    RomFile(
                        uri = file.uri?.toString() ?: "",
                        name = name,
                        console = console,
                        size = file.length(),
                        lastModified = file.lastModified()
                    )
                )
            }
        }
    }

    // ---------- Saves ----------

    fun saveRoot(): File = context.getDir("emudroid_saves", Context.MODE_PRIVATE)

    fun gameSaveDir(console: Console, game: RomFile): File {
        val dir = File(saveRoot(), "${console.id}/${safeName(game.baseName)}")
        dir.mkdirs()
        return dir
    }

    fun slotFile(console: Console, game: RomFile, slot: Int): File =
        File(gameSaveDir(console, game), "slot_$slot.sav")

    fun hasSave(console: Console, game: RomFile, slot: Int): Boolean =
        slotFile(console, game, slot).exists()

    fun listSaveSlots(console: Console, game: RomFile): List<Int> =
        (1..SAVE_SLOTS).filter { hasSave(console, game, it) }

    fun saveDate(console: Console, game: RomFile, slot: Int): Long =
        slotFile(console, game, slot).lastModified()

    /** Salva bytes brutos de estado de emulacao (slot 1..4). */
    fun saveStateBytes(console: Console, game: RomFile, slot: Int, data: ByteArray) {
        val file = slotFile(console, game, slot)
        file.parentFile.mkdirs()
        file.outputStream().use { it.write(data) }
    }

    /** Carrega bytes brutos de estado de emulacao (slot 1..4), ou null se nao houver. */
    fun loadStateBytes(console: Console, game: RomFile, slot: Int): ByteArray? {
        val file = slotFile(console, game, slot)
        return if (file.exists()) file.readBytes() else null
    }

    /** Marca um save (compatibilidade com versoes anteriores). */
    fun writeSaveMarker(console: Console, game: RomFile, slot: Int) {
        saveStateBytes(console, game, slot, "emudroid-save\n".toByteArray(Charset.forName("UTF-8")))
    }

    fun clearSave(console: Console, game: RomFile, slot: Int): Boolean =
        slotFile(console, game, slot).delete()

    private fun safeName(s: String): String = s.replace(Regex("[^A-Za-z0-9._-]"), "_")
}
