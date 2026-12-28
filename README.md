# EmuDroid

Organizador e lançador de emuladores de consoles para Android. Escolhe uma pasta, varre os arquivos, detecta os jogos, agrupa por console, cria saves e coloca controles touch na tela — tudo com uma interface simples e escura.

## O que o app faz

1. **Escolha a pasta** dos seus ROMs (o app pede acesso apenas a essa pasta).
2. **Digitalização automática**: varre a pasta (incluindo subpastas), detecta cada jogo pela extensão e nome do arquivo.
3. **Agrupamento por console**: Atari 2600, NES, SNES, N64, Game Boy, Game Boy Color, GBA, Sega Mega Drive/Genesis, Master System, Game Gear, Sega CD, PlayStation 1, DreamCast, Arcade (MAME), Nintendo DS e PSP.
4. **Controles touch por console**: cada console tem seu próprio layout de botões na tela (direcional + botoes especificos).
5. **Saves por jogo**: cada jogo tem 4 slots de save, salvos na pasta privada do app.
6. **Iniciar o jogo**: o EmuDroid abre o ROM em qualquer emulador instalado no celular (escolha no menu "Abrir com").

## Consoles suportados

| Console | Extensoes | Controle touch |
|---|---|---|
| Atari 2600 | .a26, .bin, .rom | direcional + A, B |
| Nintendo NES | .nes, .fds | direcional + A, B, X, Y |
| Nintendo SNES | .smc, .sfc, .fig, .bs | direcional + 6 botoes |
| Nintendo N64 | .n64, .v64, .z64 | direcional + A, B, C botoes, Start, Z |
| Game Boy | .gb | direcional + A, B |
| Game Boy Color | .gbc | direcional + A, B, X, Y |
| Game Boy Advance | .gba | direcional + A, B, X, Y |
| Sega Mega Drive / Genesis | .gen, .md, .bin | direcional + 6 botoes |
| Sega Master System | .sms | direcional + A, B, X, Y |
| Sega Game Gear | .gg | direcional + A, B, X, Y |
| Sega CD | .iso, .bin, .cue | direcional + 6 botoes |
| Sony PlayStation 1 | .iso, .bin, .cue, .pbp, .img, .mdf | direcional + triangulo/circulo/cruz/quadrado + L1 R1 L2 R2 |
| Sega DreamCast | .cdi, .gdi, .chd | direcional + A, B, X, Y + Start + L/R |
| Arcade (MAME) | .zip, .chd | direcional + 6 botoes |
| Nintendo DS | .nds | direcional + 6 botoes |
| Sony PSP | .iso, .cso, .pbp | direcional + triangulo/circulo/cruz/quadrado + ombros |

Quando a mesma extensao serve a varios consoles (ex: `.bin`, `.iso`), o app usa pistas no nome do arquivo (ex: `ps1`, `playstation`, `cd`, `segacd`) para acertar o console.

## Como usar no celular

1. Baixe o APK mais recente no artefato **EmuDroid-32bits** da execucao do GitHub Actions (branch `main`) e instale.
   * O APK e gerado so para **32 bits (armeabi-v7a)**, ideal para celulares mais antigos.
2. Abra o EmuDroid e toque em **Escolher pasta**; selecione a pasta onde estao seus ROMs.
3. Toque em um console, depois no jogo que quer jogar.
4. Toque em **Iniciar jogo** — escolha um emulador instalado no celular para abrir o ROM.
5. Em **Salvar estado** / **Carregar estado**, escolha um dos 4 slots do jogo.

## Como o APK e criado

Pelo GitHub Actions (`.github/workflows/build-apk.yml`): Java 17 + Android SDK (compileSdk 34) + Gradle 8.5, gerando apenas o APK de release para `armeabi-v7a`. O artefato fica disponível apos cada push em `main` ou quando disparado manualmente.

## Compilar localmente

Requisitos: JDK 17, Android SDK 34 (build-tools 34.0.0) e Gradle 8.5.

```bash
export ANDROID_SDK_ROOT=<caminho-do-sdk>
gradle :app:assembleRelease
```

O APK fica em `app/build/outputs/apk/release/app-release.apk`.

## Integracao de nucleos de emulacao (futuro)

Esta versao e um frontend/launcher: ela detecta, organiza e abre os ROMs em emuladores instalados. A tela do jogo (`GamePlayerActivity`) ja tem os controles touch de cada console prontos e pontos marcados com `// TODO` onde um nucleo de emulacao nativo (PS1, N64, DreamCast etc.) pode ser integrado para rodar os jogos dentro do proprio app.

## Estrutura

- `app/src/main/java/com/emudroid` — codigo Kotlin
- `app/src/main/res` — layouts, drawables, tema, strings (portugues)
- `app/build.gradle` — so 32 bits (`armeabi-v7a`)
- `.github/workflows/build-apk.yml` — build do APK via GitHub Actions

Feito para celulares 32 bits, interface escura e simples, minimo de permissoes (so acesso a pasta escolhida pelo usuario).
