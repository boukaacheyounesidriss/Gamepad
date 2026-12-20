package com.example.util

/**
 * Pure Kotlin ISO/IEC 18004 QR Code encoder (Byte mode, Error Correction Level M, Versions 1..4).
 * Zero external dependencies — encodes payloads up to 62 UTF-8 bytes cleanly for offline pairing.
 */
object QrCodeEncoder {

  private data class VersionSpec(
    val version: Int,
    val size: Int,
    val dataBytes: Int,
    val ecBytes: Int,
    val alignmentCenters: IntArray,
  )

  private val VERSIONS = arrayOf(
    VersionSpec(1, 21, 16, 10, intArrayOf()),
    VersionSpec(2, 25, 28, 16, intArrayOf(6, 18)),
    VersionSpec(3, 29, 44, 26, intArrayOf(6, 22)),
    VersionSpec(4, 33, 64, 18 * 2, intArrayOf(6, 26)), // V4-M uses 2 blocks of (32 data, 18 ec)
  )

  private val GF_EXP = IntArray(512)
  private val GF_LOG = IntArray(256)

  init {
    var x = 1
    for (i in 0 until 255) {
      GF_EXP[i] = x
      GF_LOG[x] = i
      x = x shl 1
      if (x and 0x100 != 0) x = x xor 0x11D
    }
    for (i in 255 until 512) {
      GF_EXP[i] = GF_EXP[i - 255]
    }
  }

  /**
   * Returns a square boolean matrix (true = dark module) representing the QR code for [text].
   * Uses Error Correction Level M and Mask Pattern 0 (with BCH format info baked in).
   */
  fun encode(text: String): Array<BooleanArray> {
    val payload = text.toByteArray(Charsets.UTF_8)
    val spec = VERSIONS.firstOrNull { payload.size + 2 <= it.dataBytes } ?: VERSIONS.last()
    val dataCodewords = buildDataCodewords(payload, spec.dataBytes)
    val allCodewords = if (spec.version == 4) {
      interleaveTwoBlocks(dataCodewords, blockDataLen = 32, ecLen = 18)
    } else {
      val ec = reedSolomon(dataCodewords, spec.ecBytes)
      dataCodewords + ec
    }

    val size = spec.size
    val matrix = Array(size) { BooleanArray(size) }
    val reserved = Array(size) { BooleanArray(size) }

    drawFinder(matrix, reserved, 0, 0)
    drawFinder(matrix, reserved, size - 7, 0)
    drawFinder(matrix, reserved, 0, size - 7)

    // Separators
    for (i in 0..7) {
      reserveIfInside(reserved, 7, i)
      reserveIfInside(reserved, i, 7)
      reserveIfInside(reserved, size - 8, i)
      reserveIfInside(reserved, size - 1 - i, 7)
      reserveIfInside(reserved, 7, size - 1 - i)
      reserveIfInside(reserved, i, size - 8)
    }

    // Alignment patterns
    for (cy in spec.alignmentCenters) {
      for (cx in spec.alignmentCenters) {
        val overlapsFinder =
          (cx < 9 && cy < 9) || (cx > size - 10 && cy < 9) || (cx < 9 && cy > size - 10)
        if (!overlapsFinder) drawAlignment(matrix, reserved, cx, cy)
      }
    }

    // Timing patterns
    for (i in 8 until size - 8) {
      val dark = i % 2 == 0
      setReserved(matrix, reserved, i, 6, dark)
      setReserved(matrix, reserved, 6, i, dark)
    }

    // Dark module
    setReserved(matrix, reserved, 8, size - 8, true)

    // Reserve format information areas
    for (i in 0..8) {
      if (i != 6) {
        reserved[8][i] = true
        reserved[i][8] = true
      }
    }
    for (i in 0..7) {
      reserved[8][size - 1 - i] = true
      reserved[size - 1 - i][8] = true
    }

    // Place data bits in zig-zag columns from right to left
    val bits = BooleanArray(allCodewords.size * 8)
    for (i in allCodewords.indices) {
      val b = allCodewords[i] and 0xFF
      for (bit in 0..7) {
        bits[i * 8 + bit] = ((b ushr (7 - bit)) and 1) == 1
      }
    }

    var bitIdx = 0
    var col = size - 1
    var upward = true
    while (col > 0) {
      if (col == 6) col-- // Skip vertical timing pattern
      val rows = if (upward) (size - 1 downTo 0) else (0 until size)
      for (row in rows) {
        for (c in intArrayOf(col, col - 1)) {
          if (!reserved[row][c]) {
            val rawBit = if (bitIdx < bits.size) bits[bitIdx++] else false
            val masked = if ((row + c) % 2 == 0) !rawBit else rawBit // Mask 0
            matrix[row][c] = masked
          }
        }
      }
      upward = !upward
      col -= 2
    }

    // Write format info for ECC Level M (00) + Mask 0 (000) -> masked BCH = 0x5412
    val formatBits = 0x5412
    val bitAt: (Int) -> Boolean = { idx -> ((formatBits ushr idx) and 1) == 1 }

    // Top-left format strip
    val topRowCols = intArrayOf(0, 1, 2, 3, 4, 5, 7, 8)
    for (i in topRowCols.indices) matrix[8][topRowCols[i]] = bitAt(14 - i)
    val leftColRows = intArrayOf(7, 5, 4, 3, 2, 1, 0)
    for (i in leftColRows.indices) matrix[leftColRows[i]][8] = bitAt(6 - i)

    // Bottom-left and top-right format strips
    for (i in 0..6) matrix[size - 1 - i][8] = bitAt(14 - i)
    for (i in 0..7) matrix[8][size - 8 + i] = bitAt(7 - i)

    return matrix
  }

  private fun buildDataCodewords(payload: ByteArray, capacity: Int): IntArray {
    val maxBytes = minOf(payload.size, capacity - 2)
    val bits = StringBuilder(capacity * 8)
    bits.append("0100") // Byte mode indicator
    bits.append(maxBytes.toString(2).padStart(8, '0'))
    for (i in 0 until maxBytes) {
      bits.append((payload[i].toInt() and 0xFF).toString(2).padStart(8, '0'))
    }
    // Terminator (up to 4 zeros)
    val remaining = capacity * 8 - bits.length
    repeat(minOf(4, remaining)) { bits.append('0') }
    while (bits.length % 8 != 0) bits.append('0')

    val out = IntArray(capacity)
    var idx = 0
    while (idx * 8 < bits.length && idx < capacity) {
      out[idx] = bits.substring(idx * 8, idx * 8 + 8).toInt(2)
      idx++
    }
    var padToggle = true
    while (idx < capacity) {
      out[idx++] = if (padToggle) 0xEC else 0x11
      padToggle = !padToggle
    }
    return out
  }

  private fun interleaveTwoBlocks(data: IntArray, blockDataLen: Int, ecLen: Int): IntArray {
    val b1 = data.copyOfRange(0, blockDataLen)
    val b2 = data.copyOfRange(blockDataLen, blockDataLen * 2)
    val ec1 = reedSolomon(b1, ecLen)
    val ec2 = reedSolomon(b2, ecLen)
    val result = IntArray(data.size + ecLen * 2)
    var pos = 0
    for (i in 0 until blockDataLen) {
      result[pos++] = b1[i]
      result[pos++] = b2[i]
    }
    for (i in 0 until ecLen) {
      result[pos++] = ec1[i]
      result[pos++] = ec2[i]
    }
    return result
  }

  private fun reedSolomon(data: IntArray, ecLen: Int): IntArray {
    var gen = intArrayOf(1)
    for (i in 0 until ecLen) {
      val next = IntArray(gen.size + 1)
      val factor = GF_EXP[i]
      for (j in gen.indices) {
        next[j] = next[j] xor gen[j]
        next[j + 1] = next[j + 1] xor gfMul(gen[j], factor)
      }
      gen = next
    }
    val rem = IntArray(ecLen)
    for (byte in data) {
      val factor = byte xor rem[0]
      System.arraycopy(rem, 1, rem, 0, ecLen - 1)
      rem[ecLen - 1] = 0
      if (factor != 0) {
        for (i in 0 until ecLen) {
          rem[i] = rem[i] xor gfMul(gen[i + 1], factor)
        }
      }
    }
    return rem
  }

  private fun gfMul(a: Int, b: Int): Int =
    if (a == 0 || b == 0) 0 else GF_EXP[GF_LOG[a] + GF_LOG[b]]

  private fun drawFinder(matrix: Array<BooleanArray>, reserved: Array<BooleanArray>, x: Int, y: Int) {
    for (dy in 0..6) {
      for (dx in 0..6) {
        val outer = dx == 0 || dx == 6 || dy == 0 || dy == 6
        val center = dx in 2..4 && dy in 2..4
        setReserved(matrix, reserved, x + dx, y + dy, outer || center)
      }
    }
  }

  private fun drawAlignment(
    matrix: Array<BooleanArray>,
    reserved: Array<BooleanArray>,
    cx: Int,
    cy: Int,
  ) {
    for (dy in -2..2) {
      for (dx in -2..2) {
        val outer = kotlin.math.abs(dx) == 2 || kotlin.math.abs(dy) == 2
        val center = dx == 0 && dy == 0
        setReserved(matrix, reserved, cx + dx, cy + dy, outer || center)
      }
    }
  }

  private fun setReserved(
    matrix: Array<BooleanArray>,
    reserved: Array<BooleanArray>,
    x: Int,
    y: Int,
    dark: Boolean,
  ) {
    matrix[y][x] = dark
    reserved[y][x] = true
  }

  private fun reserveIfInside(reserved: Array<BooleanArray>, x: Int, y: Int) {
    if (y in reserved.indices && x in reserved[y].indices) {
      reserved[y][x] = true
    }
  }
}
