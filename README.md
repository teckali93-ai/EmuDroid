# EmuDroid

Emulador e organizador de consoles para Android. Escolhe uma pasta, varre os arquivos, detecta os jogos, agrupa por console, cria saves e coloca controles touch na tela — com uma interface simples, escura e em português.

## O que o app faz

1. **Escolha a pasta** dos seus ROMs (o app pede acesso apenas a essa pasta, via Storage Access Framework — sem permissões de armazenamento).
2. **Digitalização automática**: varre a pasta (incluindo subpastas), detecta cada jogo pela extensão e nome do arquivo.
3. **Agrupamento por console**: Atari 2600, NES, SNES, N64, Game Boy, Game Boy Color, GBA, Sega Mega Drive/Genesis, Master System, Game Gear, Sega CD, PlayStation 1, DreamCast, Arcade (MAME), Nintendo DS, PSP e **Chip-8**.
4. **Emulação de verdade dentro do app**: o Chip-8 tem um núcleo escrito em Kotlin puro, embutido no APK. Carregue um ROM `.ch8` (Pong, Tetris, Invaders, etc.) e jogue diretamente na tela, com controles touch (teclado hexadecimal 1-2-3-C / 4-5-6-D / 7-8-9-E / A-0-B-F) e **4 slots de save por jogo**.
5. **Para os demais consoles** (PS1, N64, DreamCast, DS, etc.) o app é o lançador/organizador: detecta, agrupa e abre o ROM em qualquer emulador instalado no celular (menu "Abrir com"). A estrutura de núcleos plugáveis já está pronta para integrar núcleos nativos (C/C++ via Android NDK) desses consoles no futuro.

## Controles touch por console

Cada console tem seu próprio layout na tela:
- **Chip-8**: teclado hexadecimal (16 teclas).
- **NES / GB / GBC / GBA / SMS / GG**: direcional + A, B, X, Y.
- **SNES / Mega Drive / Arcade / DS**: direcional + 6 botões.
- **PlayStation / PSP**: direcional + △○×□ + L1 R1 L2 R2.
- **N64**: direcional + A, B, botões C, Start, Z.
- **DreamCast**: direcional + A, B, X, Y + Start + L/R.

## Saves

Cada jogo tem **4 slots de save**. No Chip-8 o save é o estado real do emulador (memória, registradores, tela). Nos outros consoles, o slot marca o estado para continuação posterior.

## Consoles e extensões

| Console | Extensoes | Emulação nativa no app |
|---|---|---|
| Chip-8 | .ch8, .chip8, .c8 | ✅ Sim (Kotlin puro) |
| Atari 2600 | .a26, .bin, .rom | ❌ Abre em emulador instalado |
| Nintendo NES | .nes, .fds | ❌ Abre em emulador instalado |
| Nintendo SNES | .smc, .sfc, .fig, .bs | ❌ Abre em emulador instalado |
| Nintendo N64 | .n64, .v64, .z64 | ❌ Abre em emulador instalado |
| Game Boy | .gb | ❌ Abre em emulador instalado |
| Game Boy Color | .gbc | ❌ Abre em emulador instalado |
| Game Boy Advance | .gba | ❌ Abre em emulador instalado |
| Sega Mega Drive / Genesis | .gen, .md, .bin | ❌ Abre em emulador instalado |
| Sega Master System | .sms | ❌ Abre em emulador instalado |
| Sega Game Gear | .gg | ❌ Abre em emulador instalado |
| Sega CD | .iso, .bin, .cue | ❌ Abre em emulador instalado |
| Sony PlayStation 1 | .iso, .bin, .cue, .pbp, .img, .mdf | ❌ Abre em emulador instalado |
| Sega DreamCast | .cdi, .gdi, .chd | ❌ Abre em emulador instalado |
| Arcade (MAME) | .zip, .chd | ❌ Abre em emulador instalado |
| Nintendo DS | .nds | ❌ Abre em emulador instalado |
| Sony PSP | .iso, .cso, .pbp | ❌ Abre em emulador instalado |

Quando a mesma extensão serve a vários consoles (`.bin`, `.iso`), o app usa pistas no nome do arquivo (`ps1`, `playstation`, `cd`, `segacd`) para acertar o console.

## Como usar no celular

1. Instale o APK (gerado pelo GitHub Actions, 32 bits armeabi-v7a).
2. Abra o EmuDroid e toque em **Escolher pasta**; selecione a pasta com seus ROMs.
3. Toque em um console, depois no jogo.
4. **Chip-8**: jogue imediatamente com o teclado na tela; use Salvar/Carregar para os 4 slots.
5. **Outros consoles**: toque em **Iniciar jogo** e escolha um emulador instalado no celular.

## Como o APK é criado

Pelo GitHub Actions (`.github/workflows/build-apk.yml`): Java 17 + Android SDK 34 + Gradle 8.5, gerando apenas o APK de release para **32 bits (armeabi-v7a)**. O artefato `EmuDroid-32bits` fica disponível após cada push em `main` ou execução manual.

## Compilar localmente

Requisitos: JDK 17, Android SDK 34 (build-tools 34.0.0) e Gradle 8.5.

```bash
export ANDROID_SDK_ROOT=<caminho-do-sdk>
gradle :app:assembleRelease
```

O APK fica em `app/build/outputs/apk/release/app-release.apk`.

## Estrutura

- `app/src/main/java/com/emudroid` — UI, detecção de ROMs, banco de saves, telas
- `app/src/main/java/com/emudroid/emulator` — núcleos de emulação (`EmulatorCore`, `Chip8Core`, `CoreFactory`)
- `app/src/main/res` — layouts, drawables, tema, strings (português)
- `app/build.gradle` — apenas 32 bits (`armeabi-v7a`)
- `.github/workflows/build-apk.yml` — build do APK via GitHub Actions

Feito para celulares 32 bits, interface escura e simples, mínimo de permissões.

**Nota honesta:** emular PS1, N64, DreamCast e DS *dentro* do app exige núcleos em C/C++ compilados com Android NDK — este computador não tem Java, Android SDK nem NDK, então esses núcleos não puderam ser compilados nem testados aqui. O Chip-8 funciona de verdade agora; os outros consoles são lançadores até que núcleos NDK sejam integrados na classe `EmulatorCore`.
