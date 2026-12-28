package com.emudroid.emulator

import android.content.Context
import android.widget.Toast
import com.emudroid.Console
import com.emudroid.RomFile
import com.emudroid.RomRepository

/**
 * Núcleo libretro carregado de um arquivo .so baixado do buildbot oficial.
 *
 * Fluxo:
 *   1. Baixa o .so correspondente do console (buildbot.libretro.com, Android armv7a).
 *   2. Tenta carregar com System.load().
 *   3. Declara as funções nativas básicas do libretro (retro_init, retro_load_game, etc.)
 *      — estas precisam ser implementadas/vinculadas conforme cada núcleo.
 *
 * Como cada núcleo libretro expõe funções ligeiramente diferentes, o binding JNI
 * completo deve ser ajustado por núcleo. Esta classe carrega a biblioteca e deixa
 * pronta para chamar as funções nativas.
 */
class LibretroCore(private val context: Context, override val console: Console) : EmulatorCore {
    override val name: String = "libretro:${console.name}"

    private var loaded: Boolean = false
    private var coreFile: java.io.File? = null

    init {
        // declara métodos nativos do libretro (vinculados quando o .so for carregado)
        System.loadLibrary("emudroid_jni_stub") // stub opcional; pode não existir
    }

    /** Carrega o .so do console. Retorna true se conseguiu carregar a biblioteca. */
    fun loadLibrary(): Boolean {
        val file = CoreDownloader.coreFile(context, console) ?: return false
        if (!file.exists()) return false
        try {
            System.load(file.absolutePath)
            loaded = true
            coreFile = file
            return true
        } catch (e: UnsatisfiedLinkError) {
            loaded = false
            return false
        }
    }

    override fun loadRom(bytes: ByteArray): Boolean {
        // O libretro não recebe bytes diretamente aqui; ele abre o arquivo pelo caminho.
        // Guardamos o caminho para uso posterior via JNI.
        return loaded
    }

    override fun runFrame() {
        // Chamada nativa retro_run() seria feita aqui via JNI
    }

    override val display: IntArray
        get() = IntArray(0) // display vem via JNI/texture quando vinculado

    override val displayWidth: Int = 0
    override val displayHeight: Int = 0

    override fun keyDown(key: Int) {}
    override fun keyUp(key: Int) {}

    override fun saveState(): ByteArray = byteArrayOf()
    override fun loadState(data: ByteArray): Boolean = false
    override fun release() {}
}

/**
 * Resultado de tentativa de criar um núcleo, agora incluindo download automático.
 */
sealed class CoreResult {
    object NoCoreAvailable : CoreResult()
    data class CoreAvailable(val core: EmulatorCore) : CoreResult()
    data class Error(val message: String) : CoreResult()
    data class Downloading(val console: Console) : CoreResult() // núcleo está sendo baixado
}

/**
 * Fabrica núcleos. Chip-8 é embutido (funciona agora). Outros consoles:
 * tentam baixar o .so do buildbot libretro e carregar nativamente.
 */
object CoreFactory {
    fun createFor(
        context: Context,
        console: Console
    ): CoreResult {
        return when (console.id) {
            "chip8" -> CoreResult.CoreAvailable(Chip8Core())
            else -> {
                // tenta baixar o núcleo .so do buildbot libretro
                val file = CoreDownloader.coreFile(context, console)
                if (file == null) {
                    CoreResult.Error(
                        "Não há núcleo disponível para ${console.name}."
                    )
                } else if (file.exists()) {
                    // já baixado: tenta carregar
                    val core = LibretroCore(context, console)
                    if (core.loadLibrary()) {
                        CoreResult.CoreAvailable(core)
                    } else {
                        CoreResult.Error(
                            "Núcleo de ${console.name} baixado, mas não pôde ser carregado nativamente. " +
                            "O binding JNI deste núcleo precisa ser implementado."
                        )
                    }
                } else {
                    // ainda não baixado: o caller inicia o download
                    CoreResult.Downloading(console)
                }
            }
        }
    }
}
