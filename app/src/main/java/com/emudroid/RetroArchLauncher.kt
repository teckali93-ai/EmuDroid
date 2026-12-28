package com.emudroid

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast

/**
 * Integração com RetroArch instalado no celular.
 *
 * O EmuDroid não emula esses consoles sozinho: ele detecta o jogo, escolhe o núcleo libretro
 * correto e pede ao RetroArch para abrir o ROM. O usuário precisa ter o RetroArch (e o núcleo
 * desejado instalado dentro dele) no celular.
 *
 * Consoles suportados pelo RetroArch (gerações anteriores a PS1/N64/DreamCast):
 *   Atari 2600, NES, SNES, Mega Drive/Genesis, Master System, Game Gear,
 *   Game Boy, Game Boy Color, Game Boy Advance, Arcade (MAME/FBNeo), etc.
 *
 * Se o RetroArch não estiver instalado, o app avisa o usuário com a opção de instalar.
 */
object RetroArchLauncher {
    private const val PACKAGE_MAIN = "com.retroarch"
    private const val PACKAGE_ARM = "com.retroarch.arm"
    private const val PACKAGE_AARCH64 = "com.retroarch.aarch64"

    /** Nome do núcleo libretro (core) sugerido para cada console. */
    fun coreFor(console: Console): String? = when (console.id) {
        "atari2600" -> "stella_libretro" // Atari 2600
        "nes" -> "fceumm_libretro"      // Nintendo NES
        "snes" -> "snes9x_libretro"     // Nintendo SNES
        "genesis" -> "genesis_plus_gx_libretro" // Sega Mega Drive / Genesis
        "master_system" -> "genesis_plus_gx_libretro"
        "game_gear" -> "genesis_plus_gx_libretro"
        "sega_cd" -> "genesis_plus_gx_libretro" // Sega CD (precisa de BIOS)
        "gameboy" -> "gambatte_libretro"
        "gbc" -> "gambatte_libretro"
        "gba" -> "mgba_libretro"
        "playstation" -> "beetle_psx_libretro" // PS1 (se o usuário quiser)
        "dreamcast" -> "flycast_libretro"      // DreamCast
        "arcade" -> "mame_libretro"
        "nintendo_ds" -> "melonds_libretro"
        "psp" -> "ppsspp_libretro"
        "chip8" -> null // Chip-8 roda embutido no EmuDroid
        else -> null
    }

    fun isInstalled(context: Context): Boolean {
        return installedPackageName(context) != null
    }

    fun installedPackageName(context: Context): String? {
        return listOf(PACKAGE_MAIN, PACKAGE_ARM, PACKAGE_AARCH64).firstOrNull { pkg ->
            context.packageManager.getLaunchIntentForPackage(pkg) != null
        }
    }

    /**
     * Lança o jogo no RetroArch. Retorna true se conseguiu iniciar.
     * Se o RetroArch não estiver instalado, retorna false (o chamador deve avisar o usuário).
     */
    fun launch(context: Context, console: Console, game: RomFile): Boolean {
        val pkg = installedPackageName(context) ?: return false
        val uri = Uri.parse(game.uri)

        // Tenta a intent nativa do RetroArch para carregar conteúdo com núcleo específico
        val loadContent = Intent("com.retroarch.intent.action.LOAD_CONTENT").apply {
            setPackage(pkg)
            putExtra("content", uri.toString())
            coreFor(console)?.let { putExtra("core", it) }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val pm = context.packageManager
        if (pm.resolveActivity(loadContent, 0) != null) {
            context.startActivity(loadContent)
            return true
        }

        // Fallback: deixa o RetroArch abrir o arquivo pelo tipo MIME
        val mime = when {
            game.name.endsWith(".zip", ignoreCase = true) -> "application/zip"
            game.name.endsWith(".chd", ignoreCase = true) -> "application/octet-stream"
            else -> "application/octet-stream"
        }
        val view = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            setPackage(pkg)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        if (pm.resolveActivity(view, 0) != null) {
            context.startActivity(view)
            return true
        }

        return false
    }

    fun showNotInstalledDialog(context: Context, console: Console) {
        val core = coreFor(console)
        val msg = if (core != null) {
            "Para jogar ${console.name}, instale o RetroArch na Play Store ou F-Droid e adicione o núcleo \"$core\" dentro dele."
        } else {
            "Não há núcleo de emulação disponível para ${console.name} ainda."
        }
        android.app.AlertDialog.Builder(context)
            .setTitle("RetroArch não encontrado")
            .setMessage(msg)
            .setPositiveButton("Instalar RetroArch") { _, _ ->
                val store = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$PACKAGE_MAIN"))
                context.startActivity(store)
            }
            .setNegativeButton("Fechar") { _, _ -> }
            .show()
    }
}
