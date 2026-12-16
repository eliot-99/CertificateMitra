package com.certificatemintra.app

import kotlin.math.abs

/**
 * Self-contained QR encoder (byte mode, error-correction level M,
 * versions 1-10, mask 0). No external dependency, works offline.
 * Returns a square module matrix; true = dark module (no quiet zone).
 */
object QrCode {
    // version -> (ec codewords per block, list of (block count, data cw per block))
    private val tableM = listOf(
        Triple(1, 10, listOf(1 to 16)),
        Triple(2, 16, listOf(1 to 28)),
        Triple(3, 26, listOf(1 to 44)),
        Triple(4, 18, listOf(2 to 32)),
        Triple(5, 24, listOf(2 to 43)),
        Triple(6, 16, listOf(4 to 27)),
        Triple(7, 18, listOf(4 to 31)),
        Triple(8, 22, listOf(2 to 38, 2 to 39)),
        Triple(9, 22, listOf(3 to 36, 2 to 37)),
        Triple(10, 26, listOf(4 to 43, 1 to 44))
    )
    private val alignCenters = listOf(
        intArrayOf(), intArrayOf(6, 18), intArrayOf(6, 22), intArrayOf(6, 26),
        intArrayOf(6, 30), intArrayOf(6, 34), intArrayOf(6, 22, 38),
        intArrayOf(6, 24, 42), intArrayOf(6, 26, 46), intArrayOf(6, 28, 50)
    )
    private val remainderBits = intArrayOf(0, 7, 7, 7, 7, 7, 0, 0, 0, 0)

    fun capacityBytes(version: Int): Int {
        val (_, _, groups) = tableM[version - 1]
        val dataCw = groups.sumOf { it.first * it.second }
        val headerBits = 4 + if (version <= 9) 8 else 16
        return (dataCw * 8 - headerBits) / 8
    }

    /** Encodes [text] (UTF-8); truncates safely if longer than version 10-M. */
    fun encode(text: String): Array<BooleanArray> {
        var bytes = text.toByteArray(Charsets.UTF_8)
        val maxCap = capacityBytes(10)
        if (bytes.size > maxCap) {
            // truncate on a UTF-8 boundary
            var end = maxCap
            while (end > 0 && (bytes[end].toInt() and 0xC0) == 0x80) end--
            bytes = bytes.copyOf(end)
        }
        val version = (1..10).first { capacityBytes(it) >= bytes.size }
        val (_, ecPerBlock, groups) = tableM[version - 1]
        val dataCwTotal = groups.sumOf { it.first * it.second }

        // ---- bitstream: byte mode ----
        val bits = mutableListOf<Boolean>()
        fun push(value: Int, len: Int) { for (i in len - 1 downTo 0) bits.add(((value ushr i) and 1) == 1) }
        push(0b0100, 4)
        push(bytes.size, if (version <= 9) 8 else 16)
        for (b in bytes) push(b.toInt() and 0xFF, 8)
        val capBits = dataCwTotal * 8
        repeat(minOf(4, capBits - bits.size)) { bits.add(false) }
        while (bits.size % 8 != 0) bits.add(false)
        var pad = 0xEC
        while (bits.size < capBits) { push(pad, 8); pad = pad xor 0xEC xor 0x11 }
        val data = IntArray(dataCwTotal)
        for (i in data.indices) {
            var v = 0; for (j in 0 until 8) v = (v shl 1) or (if (bits[i * 8 + j]) 1 else 0)
            data[i] = v
        }

        // ---- split into blocks, Reed-Solomon, interleave ----
        val blocks = mutableListOf<IntArray>(); val ecBlocks = mutableListOf<IntArray>()
        var offset = 0
        for ((count, per) in groups) repeat(count) {
            val block = data.copyOfRange(offset, offset + per); offset += per
            blocks.add(block); ecBlocks.add(reedSolomon(block, ecPerBlock))
        }
        val result = mutableListOf<Int>()
        val maxData = blocks.maxOf { it.size }
        for (i in 0 until maxData) for (b in blocks) if (i < b.size) result.add(b[i])
        for (i in 0 until ecPerBlock) for (b in ecBlocks) result.add(b[i])

        val finalBits = mutableListOf<Boolean>()
        for (cw in result) for (i in 7 downTo 0) finalBits.add(((cw ushr i) and 1) == 1)
        repeat(remainderBits[version - 1]) { finalBits.add(false) }

        // ---- matrix ----
        val size = version * 4 + 17
        val modules = Array(size) { BooleanArray(size) }
        val reserved = Array(size) { BooleanArray(size) }
        fun set(x: Int, y: Int, dark: Boolean) {
            if (x in 0 until size && y in 0 until size) { modules[y][x] = dark; reserved[y][x] = true }
        }
        fun finder(cx: Int, cy: Int) {
            for (dy in -4..4) for (dx in -4..4) {
                val dist = maxOf(abs(dx), abs(dy))
                set(cx + dx, cy + dy, dist != 2 && dist != 4)
            }
        }
        finder(3, 3); finder(size - 4, 3); finder(3, size - 4)
        // timing
        for (i in 0 until size) {
            if (!reserved[6][i]) set(i, 6, i % 2 == 0)
            if (!reserved[i][6]) set(6, i, i % 2 == 0)
        }
        // alignment patterns
        val centers = alignCenters[version - 1]
        for (cy in centers) for (cx in centers) {
            if ((cx == 6 && cy == 6) || (cx == 6 && cy == size - 7) || (cx == size - 7 && cy == 6)) continue
            for (dy in -2..2) for (dx in -2..2)
                set(cx + dx, cy + dy, maxOf(abs(dx), abs(dy)) != 1)
        }
        // dark module + reserve format areas
        set(8, size - 8, true)
        for (i in 0..8) {
            if (!reserved[8][i]) set(i, 8, false)
            if (!reserved[i][8]) set(8, i, false)
            if (i < 8) {
                if (!reserved[8][size - 1 - i]) set(size - 1 - i, 8, false)
                if (!reserved[size - 1 - i][8]) set(8, size - 1 - i, false)
            }
        }
        set(8, size - 8, true)
        // version info areas (>=7)
        if (version >= 7) {
            for (i in 0 until 18) {
                val bit = versionInfoBit(version, i)
                set(size - 11 + i % 3, i / 3, bit)
                set(i / 3, size - 11 + i % 3, bit)
            }
        }
        // ---- data placement (zigzag, mask 0: (x+y)%2==0 flips) ----
        var bitIdx = 0
        var upward = true
        var x = size - 1
        while (x > 0) {
            if (x == 6) x--
            val ys = if (upward) (size - 1 downTo 0) else (0 until size)
            for (y in ys) for (dx in 0..1) {
                val xx = x - dx
                if (!reserved[y][xx]) {
                    var dark = bitIdx < finalBits.size && finalBits[bitIdx]
                    bitIdx++
                    if ((xx + y) % 2 == 0) dark = !dark
                    modules[y][xx] = dark
                }
            }
            upward = !upward
            x -= 2
        }
        // ---- format info: EC level M = 00, mask 000 ----
        val formatBits = formatInfoBits(0b00000)
        val coords1 = listOf(8 to 0, 8 to 1, 8 to 2, 8 to 3, 8 to 4, 8 to 5, 8 to 7, 8 to 8,
            7 to 8, 5 to 8, 4 to 8, 3 to 8, 2 to 8, 1 to 8, 0 to 8)
        for (i in 0 until 15) {
            val bit = ((formatBits ushr i) and 1) == 1
            val (fx, fy) = coords1[i]; modules[fy][fx] = bit
            if (i < 8) modules[8][size - 1 - i] = bit
            else modules[size - 15 + i][8] = bit
        }
        modules[size - 8][8] = true
        return modules
    }

    private fun formatInfoBits(data5: Int): Int {
        var rem = data5
        repeat(10) { rem = (rem shl 1) xor (if ((rem ushr 9) and 1 == 1) 0x537 else 0) }
        return ((data5 shl 10) or (rem and 0x3FF)) xor 0x5412
    }

    private fun versionInfoBit(version: Int, i: Int): Boolean {
        var rem = version
        repeat(12) { rem = (rem shl 1) xor (if ((rem ushr 11) and 1 == 1) 0x1F25 else 0) }
        val bits = (version shl 12) or (rem and 0xFFF)
        return ((bits ushr i) and 1) == 1
    }

    // GF(256) with primitive polynomial 0x11D, generator 2
    private val exp = IntArray(512); private val log = IntArray(256)
    init {
        var v = 1
        for (i in 0 until 255) { exp[i] = v; log[v] = i; v = v shl 1; if (v and 0x100 != 0) v = v xor 0x11D }
        for (i in 255 until 512) exp[i] = exp[i - 255]
    }
    private fun gfMul(a: Int, b: Int) = if (a == 0 || b == 0) 0 else exp[log[a] + log[b]]

    private fun reedSolomon(data: IntArray, ecLen: Int): IntArray {
        // generator polynomial
        var gen = intArrayOf(1)
        for (i in 0 until ecLen) {
            val next = IntArray(gen.size + 1)
            for (j in gen.indices) {
                next[j] = next[j] xor gfMul(gen[j], exp[i])
                next[j + 1] = next[j + 1] xor gen[j]
            }
            gen = next
        }
        // gen is in ascending order; divide
        val res = IntArray(ecLen)
        for (b in data) {
            val factor = b xor res[ecLen - 1]
            for (i in ecLen - 1 downTo 1) res[i] = res[i - 1] xor gfMul(gen[i], factor)
            res[0] = gfMul(gen[0], factor)
        }
        return res.reversedArray()
    }
}
