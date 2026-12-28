package com.emudroid.emulator

import com.emudroid.Console

/**
 * Mapeia cada console para o nome do arquivo do núcleo libretro (.so) e a URL base
 * do buildbot oficial do libretro/RetroArch.
 *
 * O buildbot disponibiliza núcleos pré-compilados para Android armv7a (32 bits),
 * que é a arquitetura do seu celular. Exemplos de URL:
 *   https://buildbot.libretro.com/nightly/latest/android/armv7a-eabi/stella_libretro.android.so
 *
 * Se alguma URL mudar, basta ajustar o mapa abaixo. O usuário também pode substituir
 * manualmente o arquivo .so na pasta privada do app.
 */
object CorePaths {
    /** Base do buildbot nightly para Android 32 bits (armeabi-v7a / armv7a-eabi). */
    const val BUILDBOT_BASE = "https://buildbot.libretro.com/nightly/latest/android/armv7a-eabi/"

    /** Nome do arquivo .so esperado para cada console. */
    fun coreFileName(console: Console): String? = when (console.id) {
        "atari2600" -> "stella_libretro.android.so"
        "nes" -> "fceumm_libretro.android.so"
        "snes" -> "snes9x_libretro.android.so"
        "n64" -> "mupen64plus_libretro.android.so"
        "gameboy" -> "gambatte_libretro.android.so"
        "gbc" -> "gambatte_libretro.android.so"
        "gba" -> "mgba_libretro.android.so"
        "genesis" -> "genesis_plus_gx_libretro.android.so"
        "master_system" -> "genesis_plus_gx_libretro.android.so"
        "game_gear" -> "genesis_plus_gx_libretro.android.so"
        "sega_cd" -> "genesis_plus_gx_libretro.android.so"
        "playstation" -> "beetle_psx_libretro.android.so"
        "dreamcast" -> "flycast_libretro.android.so"
        "arcade" -> "mame_libretro.android.so"
        "nintendo_ds" -> "melonds_libretro.android.so"
        "psp" -> "ppsspp_libretro.android.so"
        "chip8" -> null // núcleo embutido em Kotlin, não precisa de .so
        else -> null
    }

    /** URL completa para baixar o núcleo de um console. */
    fun coreUrl(console: Console): String? {
        val file = coreFileName(console) ?: return null
        return "$BUILDBOT_BASE$file"
    }
}
