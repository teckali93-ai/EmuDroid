package com.emudroid

/**
 * Detecta o console a partir do nome do arquivo.
 * Regras: extensao primeiro; quando a mesma extensao serve a varios consoles
 * (bin, iso), usa pistas no nome do arquivo.
 */
object ConsoleDetector {
    fun detect(fileName: String): Console? {
        val lower = fileName.lowercase()
        val dot = lower.lastIndexOf('.')
        if (dot <= 0) return null
        val ext = lower.substring(dot + 1)

        var console = Consoles.byExtension[ext] ?: return null

        return when (console.id) {
            "genesis" -> if (lower.contains("cd") || lower.contains("segacd")) Consoles.segaCd else console
            "sega_cd", "playstation" ->
                if (lower.contains("ps1") || lower.contains("psx") || lower.contains("playstation")) Consoles.playstation else console
            else -> console
        }
    }
}
