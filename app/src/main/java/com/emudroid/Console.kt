package com.emudroid

import android.graphics.Color

/**
 * Layout de controles touch disponível para cada console.
 */
enum class ControlLayout {
    SIMPLE,        // direcional + 2 botoes
    FOUR_BUTTON,   // direcional + A B X Y
    SIX_BUTTON,    // direcional + 6 botoes (Mega Drive / SNES)
    PLAYSTATION,   // direcional + triangulo/circulo/cruz/quadrado + ombros
    N64,           // direcional + A B + C botoes + Start + Z
    DREAMCAST      // direcional + A B X Y + Start + gatilhos
}

data class Console(
    val id: String,
    val name: String,
    /** Extensoes de arquivo reconhecidas (sem ponto, minusculas). */
    val extensions: Set<String>,
    val colorHex: String,
    val controlLayout: ControlLayout
) {
    val color: Int get() = Color.parseColor(colorHex)
}

object Consoles {
    val atari2600 = Console("atari2600", "Atari 2600", setOf("a26", "bin", "rom"), "#EF4444", ControlLayout.SIMPLE)
    val nes = Console("nes", "Nintendo NES", setOf("nes", "fds"), "#22C55E", ControlLayout.FOUR_BUTTON)
    val snes = Console("snes", "Nintendo SNES", setOf("smc", "sfc", "fig", "bs"), "#A855F7", ControlLayout.SIX_BUTTON)
    val n64 = Console("n64", "Nintendo N64", setOf("n64", "v64", "z64"), "#0891B2", ControlLayout.N64)
    val gameboy = Console("gameboy", "Game Boy", setOf("gb"), "#6B7280", ControlLayout.SIMPLE)
    val gbc = Console("gbc", "Game Boy Color", setOf("gbc"), "#7C3AED", ControlLayout.FOUR_BUTTON)
    val gba = Console("gba", "Game Boy Advance", setOf("gba"), "#F59E0B", ControlLayout.FOUR_BUTTON)
    val genesis = Console("genesis", "Sega Mega Drive / Genesis", setOf("gen", "md", "bin"), "#EC4899", ControlLayout.SIX_BUTTON)
    val masterSystem = Console("master_system", "Sega Master System", setOf("sms"), "#14B8A6", ControlLayout.FOUR_BUTTON)
    val gameGear = Console("game_gear", "Sega Game Gear", setOf("gg"), "#8B5CF6", ControlLayout.FOUR_BUTTON)
    val segaCd = Console("sega_cd", "Sega CD", setOf("iso", "bin", "cue"), "#6366F1", ControlLayout.SIX_BUTTON)
    val playstation = Console("playstation", "Sony PlayStation 1", setOf("iso", "bin", "cue", "pbp", "img", "mdf"), "#EF4444", ControlLayout.PLAYSTATION)
    val dreamcast = Console("dreamcast", "Sega DreamCast", setOf("cdi", "gdi", "chd"), "#06B6D4", ControlLayout.DREAMCAST)
    val arcade = Console("arcade", "Arcade (MAME)", setOf("zip", "chd"), "#F43F5E", ControlLayout.SIX_BUTTON)
    val nintendoDs = Console("nintendo_ds", "Nintendo DS", setOf("nds"), "#84CC16", ControlLayout.SIX_BUTTON)
    val psp = Console("psp", "Sony PSP", setOf("iso", "cso", "pbp"), "#C026D3", ControlLayout.PLAYSTATION)
    val chip8 = Console("chip8", "Chip-8", setOf("ch8", "chip8", "c8"), "#10B981", ControlLayout.SIX_BUTTON)

    val all: List<Console> = listOf(
        chip8, atari2600, nes, snes, n64, gameboy, gbc, gba,
        genesis, masterSystem, gameGear, segaCd, playstation,
        dreamcast, arcade, nintendoDs, psp
    )
    val byId: Map<String, Console> = all.associateBy { it.id }
    val byExtension: Map<String, Console> = all.flatMap { c ->
        c.extensions.map { ext -> ext to c }
    }.toMap()
}
