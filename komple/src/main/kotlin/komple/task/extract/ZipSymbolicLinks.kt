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

import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

private const val END_SIGNATURE = 0x06054b50
private const val END_SIZE = 22
private const val COMMENT_MAX_SIZE = 65_535
private const val HEADER_SIZE = 46
private const val SYMBOLIC_LINK_MODE = 0xA
private const val ZIP64_OFFSET = 0xFFFFFFFF

/**
 * Returns the paths of the symbolic links of `this` zip file, which hold the target of the link as
 * their content.
 *
 * The JDK does not tell a link apart from a file, so this reads the directory at the end of the
 * archive. It finds no link in an archive of more than 4 GB, which has its directory elsewhere.
 */
internal fun File.zipSymbolicLinks(): List<String> = RandomAccessFile(this, "r").use { file ->
    val tail = file.read(
        offset = maxOf(0, file.length() - END_SIZE - COMMENT_MAX_SIZE),
        size = minOf(file.length(), (END_SIZE + COMMENT_MAX_SIZE).toLong()).toInt()
    )

    val end = (tail.limit() - END_SIZE downTo 0).first { tail.getInt(it) == END_SIGNATURE }

    val offset = tail.getInt(end + 16).toUInt().toLong()

    if (offset == ZIP64_OFFSET) {
        return@use emptyList()
    }

    val headers = file.read(
        offset = offset,
        size = tail.getInt(end + 12)
    )

    buildList {
        while (headers.remaining() >= HEADER_SIZE) {
            val header = headers.position()
            val name = ByteArray(headers.getUnsignedShort(header + 28))
            val extraSize = headers.getUnsignedShort(header + 30)
            val commentSize = headers.getUnsignedShort(header + 32)

            headers.get(header + HEADER_SIZE, name)

            // The Unix mode is in the upper half of the external attributes
            if (headers.getInt(header + 38) ushr 28 == SYMBOLIC_LINK_MODE) {
                add(name.decodeToString())
            }

            headers.position(header + HEADER_SIZE + name.size + extraSize + commentSize)
        }
    }
}

/**
 * Returns [size] bytes read at [offset].
 */
private fun RandomAccessFile.read(offset: Long, size: Int): ByteBuffer {
    val bytes = ByteArray(size)

    seek(offset)
    readFully(bytes)

    return ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
}

private fun ByteBuffer.getUnsignedShort(index: Int): Int = getShort(index).toInt() and 0xFFFF
