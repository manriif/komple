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

import java.util.HexFormat
import kotlin.test.Test
import kotlin.test.assertEquals

class Blake2bTest {

    private fun Blake2b.hexDigest(): String = HexFormat.of().formatHex(digest())

    @Test
    fun digestIsTheOneOfTheStandard() {
        val digest = Blake2b().apply { update("abc".toByteArray()) }

        assertEquals(
            "ba80a53f981c4d0d6a2797b69f12f6e94c212f14685ac4b74b12bb6fdbffa2d1" +
                    "7d87c5392aab792dc252d5de4533cc9518d38aa8dbf1925ab92386edd4009923",
            digest.hexDigest()
        )
    }

    @Test
    fun digestIsRightAroundTheSizeOfABlock() {
        // The first digits that `hashlib.blake2b` of Python gives
        val expectedDigits = mapOf(
            0 to "786a02f742015903",
            1 to "2fa3f686df876995",
            127 to "b6292669ccd38d5f",
            128 to "2319e3789c47e2da",
            129 to "f59711d44a031d5f",
            256 to "1ecc896f34d3f9ca",
            257 to "d8bfe068de0b4f9f"
        )

        expectedDigits.forEach { (size, digits) ->
            val digest = Blake2b().apply { update(ByteArray(size) { it.toByte() }) }
            assertEquals(digits, digest.hexDigest().take(digits.length), "$size bytes")
        }
    }

    @Test
    fun digestIgnoresHowTheBytesCome() {
        val bytes = ByteArray(1000) { it.toByte() }
        val expectedDigest = Blake2b().apply { update(bytes) }.hexDigest()

        listOf(1, 127, 128, 129, 300).forEach { size ->
            val digest = Blake2b()
            bytes.asList().chunked(size).forEach { digest.update(it.toByteArray()) }

            assertEquals(expectedDigest, digest.hexDigest(), "$size bytes at a time")
        }
    }
}
