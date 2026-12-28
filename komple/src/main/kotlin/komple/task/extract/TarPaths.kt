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
package komple.task.extract

import java.io.InputStream

private const val BLOCK_SIZE = 512
private const val SIZE_OFFSET = 124
private const val SIZE_LENGTH = 12
private const val TYPE_OFFSET = 156
private const val DESCRIPTION_TYPES = "xgLK"

/**
 * Returns whether the paths of `this` tar start with a dot, like `./demo-1.0/bin`.
 *
 * The first entries can only describe the next one, under a name of their own that starts with a dot
 * too, like the `././@PaxHeader` of Python.
 */
internal fun InputStream.isTarOfRelativePaths(): Boolean {
    var header = readNBytes(BLOCK_SIZE)

    while (header.size == BLOCK_SIZE && header[TYPE_OFFSET].toInt().toChar() in DESCRIPTION_TYPES) {
        val size = header.decodeToString(SIZE_OFFSET, SIZE_OFFSET + SIZE_LENGTH)
            .trim { it <= ' ' }
            .toLong(8)

        // The content fills whole blocks
        skipNBytes((size + BLOCK_SIZE - 1) / BLOCK_SIZE * BLOCK_SIZE)
        header = readNBytes(BLOCK_SIZE)
    }

    return header.size == BLOCK_SIZE && header.decodeToString(0, 2) == "./"
}
