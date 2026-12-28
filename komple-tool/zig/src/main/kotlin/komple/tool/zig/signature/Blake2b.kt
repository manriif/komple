/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package komple.tool.zig.signature

import java.nio.ByteBuffer
import java.nio.ByteOrder

private const val BLOCK_SIZE = 128
private const val DIGEST_SIZE = 64
private const val ROUNDS = 12

/**
 * First state of a digest, which is the one of SHA-512.
 */
private val InitialState = longArrayOf(
    0x6a09e667f3bcc908, 0xbb67ae8584caa73bUL.toLong(),
    0x3c6ef372fe94f82b, 0xa54ff53a5f1d36f1UL.toLong(),
    0x510e527fade682d1, 0x9b05688c2b3e6c1fUL.toLong(),
    0x1f83d9abfb41bd6b, 0x5be0cd19137e2179
)

/**
 * Order in which each round reads the 16 words of a block, with one hexadecimal digit per word.
 */
private val WordOrders = listOf(
    "0123456789abcdef", "ea489fd61c02b753", "b8c052fdae367194", "7931dcbe265a40f8",
    "905724afe1bc683d", "2c6a0b834d75fe19", "c51fed4a0763928b", "db7ec13950f4862a",
    "6fe9b308c2d714a5", "a2847615fb9e3cd0"
).map { order -> IntArray(order.length) { order[it].digitToInt(16) } }

/**
 * Computes the digest of 64 bytes of [BLAKE2b](https://www.rfc-editor.org/rfc/rfc7693), which the
 * JDK does not have.
 */
internal class Blake2b {

    // The first word also holds the size of the digest, and says that there is no key
    private val state = InitialState.copyOf().also { it[0] = it[0] xor 0x01010040 }
    private val mixedState = LongArray(16)

    private val block = ByteBuffer.allocate(BLOCK_SIZE).order(ByteOrder.LITTLE_ENDIAN)
    private val words = LongArray(16)
    private var size = 0L

    /**
     * Mixes [firstWord] and [secondWord] into the elements of the state at [a], [b], [c] and [d].
     */
    private fun mix(a: Int, b: Int, c: Int, d: Int, firstWord: Long, secondWord: Long) {
        val state = mixedState

        state[a] += state[b] + firstWord
        state[d] = (state[d] xor state[a]).rotateRight(32)
        state[c] += state[d]
        state[b] = (state[b] xor state[c]).rotateRight(24)

        state[a] += state[b] + secondWord
        state[d] = (state[d] xor state[a]).rotateRight(16)
        state[c] += state[d]
        state[b] = (state[b] xor state[c]).rotateRight(63)
    }

    /**
     * Adds the block to the state.
     */
    private fun compress(isLast: Boolean) {
        block.rewind()
        block.asLongBuffer().get(words)

        state.copyInto(mixedState)
        InitialState.copyInto(mixedState, 8)
        mixedState[12] = mixedState[12] xor size

        if (isLast) {
            mixedState[14] = mixedState[14].inv()
        }

        for (round in 0 until ROUNDS) {
            val order = WordOrders[round % WordOrders.size]

            for (step in 0 until 8) {
                val column = step % 4
                val shift = step / 4 // The columns of the state come first, then its diagonals

                mix(
                    a = column,
                    b = 4 + (column + shift) % 4,
                    c = 8 + (column + 2 * shift) % 4,
                    d = 12 + (column + 3 * shift) % 4,
                    firstWord = words[order[2 * step]],
                    secondWord = words[order[2 * step + 1]]
                )
            }
        }

        for (index in state.indices) {
            state[index] = state[index] xor mixedState[index] xor mixedState[index + 8]
        }

        block.clear()
    }

    /**
     * Adds the first [count] elements of [bytes] to the digest.
     */
    fun update(bytes: ByteArray, count: Int = bytes.size) {
        var offset = 0

        while (offset < count) {
            // The last block is not like the others, so a full one waits for the next byte
            if (!block.hasRemaining()) {
                compress(isLast = false)
            }

            val length = minOf(block.remaining(), count - offset)

            block.put(bytes, offset, length)
            offset += length
            size += length
        }
    }

    /**
     * Returns the digest. Nothing can be added afterwards.
     */
    fun digest(): ByteArray {
        // Zeros fill the last block
        block.put(ByteArray(block.remaining()))
        compress(isLast = true)

        val digest = ByteBuffer.allocate(DIGEST_SIZE).order(ByteOrder.LITTLE_ENDIAN)
        digest.asLongBuffer().put(state)

        return digest.array()
    }
}
