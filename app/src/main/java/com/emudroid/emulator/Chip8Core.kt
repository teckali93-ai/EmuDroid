package com.emudroid.emulator

import com.emudroid.Console
import kotlin.random.Random

/**
 * Emulador Chip-8 escrito em Kotlin puro.
 * Roda dentro do app sem NDK. Suporta ROMs clássicas (Pong, Tetris, Invaders, etc.).
 *
 * Memória: 4096 bytes (0x000-0xFFF)
 * Registradores: V0-VF, Índice I, PC, Stack (16), Delay Timer, Sound Timer
 * Display: 64x32 monocromático
 * Teclado: 16 teclas hexadecimais (0x0-0xF)
 */
class Chip8Core : EmulatorCore {
    override val name: String = "Chip-8"
    override val console: Console = Consoles.chip8

    private val memory = ByteArray(4096)
    private val V = IntArray(16)
    private var I: Int = 0
    private var pc: Int = 0x200   // programas começam em 0x200
    private val stack = IntArray(16)
    private var sp: Int = 0
    private var delayTimer: Int = 0
    private var soundTimer: Int = 0
    private val display = IntArray(64 * 32)   // 0 ou 0xFFFFFFFF
    private val keys = BooleanArray(16)

    private var drawFlag: Boolean = false

    // Sprites de fonte embutidos (0x0 - 0xF), cada um 5 bytes
    private val fontSet = byteArrayOf(
        0xF0, 0x90, 0x90, 0x90, 0xF0, // 0
        0x20, 0x60, 0x20, 0x20, 0x70, // 1
        0xF0, 0x10, 0xF0, 0x80, 0xF0, // 2
        0xF0, 0x10, 0xF0, 0x10, 0xF0, // 3
        0x90, 0x90, 0xF0, 0x10, 0x10, // 4
        0xF0, 0x80, 0xF0, 0x10, 0xF0, // 5
        0xF0, 0x80, 0xF0, 0x90, 0xF0, // 6
        0x10, 0x10, 0x10, 0x10, 0xF0, // 7
        0xF0, 0x90, 0xF0, 0x90, 0xF0, // 8
        0xF0, 0x90, 0xF0, 0x10, 0xF0, // 9
        0xF0, 0x90, 0xF0, 0x90, 0x90, // A
        0xE0, 0x90, 0xE0, 0x90, 0xE0, // B
        0xF0, 0x80, 0x80, 0x80, 0xF0, // C
        0xE0, 0x90, 0x90, 0x90, 0xE0, // D
        0xF0, 0x80, 0xF0, 0x80, 0xF0, // E
        0xF0, 0x80, 0xF0, 0x80, 0x80  // F
    )

    override val displayWidth: Int = 64
    override val displayHeight: Int = 32

    init {
        reset()
    }

    fun reset() {
        for (i in memory.indices) memory[i] = 0
        for (i in V.indices) V[i] = 0
        I = 0
        pc = 0x200
        sp = 0
        delayTimer = 0
        soundTimer = 0
        for (i in display.indices) display[i] = 0
        for (i in keys.indices) keys[i] = false
        drawFlag = false

        // carrega fonte na memória (0x000-0x0F0)
        for (i in fontSet.indices) memory[i] = fontSet[i]
    }

    override fun loadRom(bytes: ByteArray): Boolean {
        reset()
        if (bytes.size > 4096 - 0x200) return false
        for (i in bytes.indices) memory[0x200 + i] = bytes[i]
        return true
    }

    override fun runFrame() {
        // emula instruções até o próximo "tick" de display
        // Chip-8 não tem tempo fixo; rodamos um batch de instruções por frame
        for (cycle in 0 until 10) {
            if (pc >= 4096 - 1) break
            val opcode = (memory[pc].toInt() and 0xFF) shl 8 or (memory[pc + 1].toInt() and 0xFF)
            pc += 2
            execute(opcode)
        }

        // decrementa timers (simplificado: a cada frame)
        if (delayTimer > 0) delayTimer--
        if (soundTimer > 0) soundTimer--
    }

    private fun execute(opcode: Int) {
        when (opcode and 0xF000) {
            0x0000 -> when (opcode and 0x000F) {
                0x0000 -> { // 0x00E0: limpa display
                    for (i in display.indices) display[i] = 0
                    drawFlag = true
                }
                0x000E -> { // 0x00EE: return
                    if (sp > 0) {
                        sp--
                        pc = stack[sp]
                    }
                }
                else -> {} // 0x0NNN: chama máquina de 172 (ignorado)
            }
            0x1000 -> { // 0x1NNN: jump
                pc = opcode and 0x0FFF
            }
            0x2000 -> { // 0x2NNN: call
                if (sp < stack.size) {
                    stack[sp] = pc
                    sp++
                    pc = opcode and 0x0FFF
                }
            }
            0x3000 -> { // 0x3XKK: skip se Vx == kk
                val x = (opcode shr 8) and 0xF
                val kk = opcode and 0xFF
                if (V[x] == kk) pc += 2
            }
            0x4000 -> { // 0x4XKK: skip se Vx != kk
                val x = (opcode shr 8) and 0xF
                val kk = opcode and 0xFF
                if (V[x] != kk) pc += 2
            }
            0x5000 -> { // 0x5XY0: skip se Vx == Vy
                val x = (opcode shr 8) and 0xF
                val y = (opcode shr 4) and 0xF
                if (V[x] == V[y]) pc += 2
            }
            0x6000 -> { // 0x6XKK: Vx = kk
                val x = (opcode shr 8) and 0xF
                V[x] = opcode and 0xFF
            }
            0x7000 -> { // 0x7XKK: Vx += kk
                val x = (opcode shr 8) and 0xF
                V[x] = (V[x] + (opcode and 0xFF)) and 0xFF
            }
            0x8000 -> when (opcode and 0x000F) {
                0x0 -> { // 0x8XY0: Vx = Vy
                    val x = (opcode shr 8) and 0xF
                    val y = (opcode shr 4) and 0xF
                    V[x] = V[y]
                }
                0x1 -> { // 0x8XY1: Vx |= Vy
                    val x = (opcode shr 8) and 0xF
                    val y = (opcode shr 4) and 0xF
                    V[x] = (V[x] or V[y]) and 0xFF
                }
                0x2 -> { // 0x8XY2: Vx &= Vy
                    val x = (opcode shr 8) and 0xF
                    val y = (opcode shr 4) and 0xF
                    V[x] = (V[x] and V[y]) and 0xFF
                }
                0x3 -> { // 0x8XY3: Vx ^= Vy
                    val x = (opcode shr 8) and 0xF
                    val y = (opcode shr 4) and 0xF
                    V[x] = (V[x] xor V[y]) and 0xFF
                }
                0x4 -> { // 0x8XY4: Vx += Vy, VF = carry
                    val x = (opcode shr 8) and 0xF
                    val y = (opcode shr 4) and 0xF
                    val sum = V[x] + V[y]
                    V[0xF] = if (sum > 0xFF) 1 else 0
                    V[x] = sum and 0xFF
                }
                0x5 -> { // 0x8XY5: Vx -= Vy, VF = borrow
                    val x = (opcode shr 8) and 0xF
                    val y = (opcode shr 4) and 0xF
                    V[0xF] = if (V[x] > V[y]) 1 else 0
                    V[x] = (V[x] - V[y]) and 0xFF
                }
                0x6 -> { // 0x8XY6: Vx >>= 1, VF = LSB
                    val x = (opcode shr 8) and 0xF
                    V[0xF] = V[x] and 0x1
                    V[x] = V[x] ushr 1
                }
                0x7 -> { // 0x8XY7: Vx = Vy - Vx, VF = borrow
                    val x = (opcode shr 8) and 0xF
                    val y = (opcode shr 4) and 0xF
                    V[0xF] = if (V[y] > V[x]) 1 else 0
                    V[x] = (V[y] - V[x]) and 0xFF
                }
                0xE -> { // 0x8XYE: Vx <<= 1, VF = MSB
                    val x = (opcode shr 8) and 0xF
                    V[0xF] = (V[x] shr 7) and 0x1
                    V[x] = (V[x] shl 1) and 0xFF
                }
                else -> {}
            }
            0x9000 -> { // 0x9XY0: skip se Vx != Vy
                val x = (opcode shr 8) and 0xF
                val y = (opcode shr 4) and 0xF
                if (V[x] != V[y]) pc += 2
            }
            0xA000 -> { // 0xANNN: I = nnn
                I = opcode and 0x0FFF
            }
            0xB000 -> { // 0xBNNN: jump para V0 + nnn
                pc = (opcode and 0x0FFF) + V[0]
            }
            0xC000 -> { // 0xCXKK: Vx = random & kk
                val x = (opcode shr 8) and 0xF
                val kk = opcode and 0xFF
                V[x] = (Random.nextInt(256) and kk) and 0xFF
            }
            0xD000 -> { // 0xDXYN: draw sprite
                val x = (opcode shr 8) and 0xF
                val y = (opcode shr 4) and 0xF
                val n = opcode and 0xF
                V[0xF] = 0
                for (row in 0 until n) {
                    val spriteByte = memory[I + row].toInt() and 0xFF
                    for (col in 0 until 8) {
                        if ((spriteByte and (0x80 ushr col).toInt()) != 0) {
                            val index = ((V[x] + col) % 64 + ((V[y] + row) % 32) * 64)
                            if (display[index] != 0) V[0xF] = 1
                            display[index] = (display[index] xor 0xFFFFFFFF)
                        }
                    }
                }
                drawFlag = true
            }
            0xE000 -> when (opcode and 0x00FF) {
                0x009E -> { // 0xEX9E: skip se tecla Vx pressionada
                    val x = (opcode shr 8) and 0xF
                    if (keys[V[x]]) pc += 2
                }
                0x00A1 -> { // 0xEXA1: skip se tecla Vx não pressionada
                    val x = (opcode shr 8) and 0xF
                    if (!keys[V[x]]) pc += 2
                }
                else -> {}
            }
            0xF000 -> when (opcode and 0x00FF) {
                0x0007 -> { // 0xFX07: Vx = delay timer
                    val x = (opcode shr 8) and 0xF
                    V[x] = delayTimer
                }
                0x000A -> { // 0xFX0A: espera tecla (bloqueante simplificado)
                    val x = (opcode shr 8) and 0xF
                    // não bloqueia: se nenhuma tecla, não avança PC (re-executa)
                    var pressed = -1
                    for (i in keys.indices) if (keys[i]) { pressed = i; break }
                    if (pressed >= 0) V[x] = pressed else pc -= 2
                }
                0x0015 -> { // 0xFX15: delay timer = Vx
                    val x = (opcode shr 8) and 0xF
                    delayTimer = V[x]
                }
                0x0018 -> { // 0xFX18: sound timer = Vx
                    val x = (opcode shr 8) and 0xF
                    soundTimer = V[x]
                }
                0x001E -> { // 0xFX1E: I += Vx
                    val x = (opcode shr 8) and 0xF
                    I = (I + V[x]) and 0x0FFF
                }
                0x0029 -> { // 0xFX29: I = sprite do caractere Vx
                    val x = (opcode shr 8) and 0xF
                    I = (V[x] and 0xF) * 5
                }
                0x0033 -> { // 0xFX33: BCD de Vx em I, I+1, I+2
                    val x = (opcode shr 8) and 0xF
                    val value = V[x]
                    memory[I] = (value / 100).toByte()
                    memory[I + 1] = ((value % 100) / 10).toByte()
                    memory[I + 2] = (value % 10).toByte()
                }
                0x0055 -> { // 0xFX55: salva V0..Vx em memória a partir de I
                    val x = (opcode shr 8) and 0xF
                    for (i in 0..x) memory[I + i] = V[i].toByte()
                }
                0x0065 -> { // 0xFX65: carrega V0..Vx da memória a partir de I
                    val x = (opcode shr 8) and 0xF
                    for (i in 0..x) V[i] = memory[I + i].toInt() and 0xFF
                }
                else -> {}
            }
            else -> {}
        }
    }

    override fun keyDown(key: Int) {
        if (key in 0 until 16) keys[key] = true
    }

    override fun keyUp(key: Int) {
        if (key in 0 until 16) keys[key] = false
    }

    override fun saveState(): ByteArray {
        // serialização simples: V(16) + I(4) + pc(4) + stack(16*4) + sp(4) + timers(2) + keys(16 bits) + display(64*32 bits)
        val size = 16 + 4 + 4 + 64 + 4 + 2 + 2 + 256
        val buf = ByteArray(size)
        var off = 0
        for (i in 0..15) { buf[off] = V[i].toByte(); off++ }
        buf[off++] = (I shr 24 and 0xFF).toByte()
        buf[off++] = (I shr 16 and 0xFF).toByte()
        buf[off++] = (I shr 8 and 0xFF).toByte()
        buf[off++] = (I and 0xFF).toByte()
        buf[off++] = (pc shr 24 and 0xFF).toByte()
        buf[off++] = (pc shr 16 and 0xFF).toByte()
        buf[off++] = (pc shr 8 and 0xFF).toByte()
        buf[off++] = (pc and 0xFF).toByte()
        for (i in 0..15) {
            val s = stack[i]
            buf[off++] = (s shr 24 and 0xFF).toByte()
            buf[off++] = (s shr 16 and 0xFF).toByte()
            buf[off++] = (s shr 8 and 0xFF).toByte()
            buf[off++] = (s and 0xFF).toByte()
        }
        buf[off++] = (sp shr 24 and 0xFF).toByte()
        buf[off++] = (sp shr 16 and 0xFF).toByte()
        buf[off++] = (sp shr 8 and 0xFF).toByte()
        buf[off++] = (sp and 0xFF).toByte()
        buf[off++] = delayTimer.toByte()
        buf[off++] = soundTimer.toByte()
        // keys: 16 bits em 2 bytes
        var keyBits = 0
        for (i in keys.indices) if (keys[i]) keyBits or= (1 shl i)
        buf[off++] = (keyBits shr 8 and 0xFF).toByte()
        buf[off++] = (keyBits and 0xFF).toByte()
        // display: cada pixel 1 bit, empacotado
        var bitIndex = 0
        for (i in display.indices) {
            if (display[i] != 0) {
                val byteIdx = bitIndex shr 3
                val bitIdx = bitIndex and 0x7
                buf[off + byteIdx] = (buf[off + byteIdx].toInt() or (1 shl bitIdx)).toByte()
            }
            bitIndex++
        }
        return buf
    }

    override fun loadState(data: ByteArray): Boolean {
        if (data.size < 256) return false
        var off = 0
        for (i in 0..15) { V[i] = data[off].toInt() and 0xFF; off++ }
        I = (data[off].toInt() and 0xFF) shl 24 or (data[off+1].toInt() and 0xFF) shl 16 or
            (data[off+2].toInt() and 0xFF) shl 8 or (data[off+3].toInt() and 0xFF); off += 4
        pc = (data[off].toInt() and 0xFF) shl 24 or (data[off+1].toInt() and 0xFF) shl 16 or
            (data[off+2].toInt() and 0xFF) shl 8 or (data[off+3].toInt() and 0xFF); off += 4
        for (i in 0..15) {
            stack[i] = (data[off].toInt() and 0xFF) shl 24 or (data[off+1].toInt() and 0xFF) shl 16 or
                (data[off+2].toInt() and 0xFF) shl 8 or (data[off+3].toInt() and 0xFF); off += 4
        }
        sp = (data[off].toInt() and 0xFF) shl 24 or (data[off+1].toInt() and 0xFF) shl 16 or
            (data[off+2].toInt() and 0xFF) shl 8 or (data[off+3].toInt() and 0xFF); off += 4
        delayTimer = data[off++].toInt() and 0xFF
        soundTimer = data[off++].toInt() and 0xFF
        val keyBits = (data[off].toInt() and 0xFF) shl 8 or (data[off+1].toInt() and 0xFF); off += 2
        for (i in 0 until 16) keys[i] = (keyBits and (1 shl i)) != 0
        // display
        for (i in display.indices) display[i] = 0
        var bitIndex = 0
        while (off < data.size && bitIndex < display.size) {
            val byteIdx = bitIndex shr 3
            val bitIdx = bitIndex and 0x7
            if ((data[off + byteIdx].toInt() and (1 shl bitIdx)) != 0) display[bitIndex] = 0xFFFFFFFF
            bitIndex++
        }
        drawFlag = true
        return true
    }

    override fun release() {}
}
