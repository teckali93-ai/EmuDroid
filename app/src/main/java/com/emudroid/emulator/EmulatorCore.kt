package com.emudroid.emulator

/**
 * Interface de um núcleo de emulação plugável.
 *
 * Cada console suportado deve ter sua própria implementação desta interface.
 * Núcleos complexos (PS1, N64, DreamCast, DS) exigem código C/C++ via Android NDK
 * e podem ser integrados aqui no futuro, sem reescrever o app.
 */
interface EmulatorCore {
    /** Nome amigável do núcleo (ex: "Chip-8", "PlayStation 1"). */
    val name: String

    /** Console ao qual este núcleo pertence. */
    val console: Console

    /**
     * Carrega uma ROM. Retorna true se conseguiu.
     * Roda em thread de background.
     */
    fun loadRom(bytes: ByteArray): Boolean

    /** Executa um frame de emulação e desenha no display interno. */
    fun runFrame()

    /** Retorna os pixels atuais (ARGB, largura x altura). */
    val display: IntArray

    val displayWidth: Int
    val displayHeight: Int

    /** Envia pressionamento de tecla para o emulado (chip-8 keypad 0x0..0xF, botões genéricos, etc.). */
    fun keyDown(key: Int)

    fun keyUp(key: Int)

    /** Salva o estado atual em um array de bytes. */
    fun saveState(): ByteArray

    /** Carrega um estado previamente salvo. */
    fun loadState(data: ByteArray): Boolean

    /** Libera recursos. */
    fun release()
}

/** Resultado de uma tentativa de criar um núcleo para um jogo. */
sealed class CoreResult {
    object NoCoreAvailable : CoreResult()
    data class CoreAvailable(val core: EmulatorCore) : CoreResult()
    data class Error(val message: String) : CoreResult()
}

/**
 * Fabrica núcleos com base no console do jogo.
 * Núcleos em Kotlin puro (Chip-8) funcionam imediatamente.
 * Núcleos NDK (PS1, N64, etc.) retornam Error com aviso até serem implementados.
 */
object CoreFactory {
    fun createFor(console: Console): CoreResult {
        return when (console.id) {
            "chip8" -> CoreResult.CoreAvailable(Chip8Core())
            else -> CoreResult.Error(
                "Núcleo nativo para ${console.name} ainda não está embutido no app. " +
                "Este console exige um núcleo compilado via Android NDK (C/C++). " +
                "A estrutura está pronta: implemente EmulatorCore para esse console e registre aqui."
            )
        }
    }
}
