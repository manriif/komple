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
package komple.gradle.util

import org.gradle.api.file.FileCollection
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.ObjectOutputStream
import java.io.Serializable
import java.nio.ByteBuffer
import java.nio.file.Files
import java.util.zip.CRC32
import java.util.zip.CRC32C

/**
 * Hash of 64 bits that tells whether something changed. It does not protect from someone who hides
 * a change on purpose.
 *
 * It is made of two checksums of the JDK, which the processor computes itself. Together, they are
 * worth a single one of 64 bits.
 */
internal class Hash {

    private val checksums = listOf(CRC32(), CRC32C())

    /**
     * The hash of everything that was appended, as 16 hexadecimal digits.
     */
    val value: String
        get() = checksums.joinToString("") { "%08x".format(it.value) }

    /**
     * Appends the first [count] elements of [bytes].
     */
    private fun update(bytes: ByteArray, count: Int = bytes.size) {
        checksums.forEach { it.update(bytes, 0, count) }
    }

    /**
     * Appends [bytes], after their number.
     * Without it, `ab` followed by `c` would give the hash of `a` followed by `bc`.
     */
    private fun append(bytes: ByteArray) {
        update(ByteBuffer.allocate(Int.SIZE_BYTES).putInt(bytes.size).array())
        update(bytes)
    }

    /**
     * Appends [value].
     */
    fun append(value: String) {
        append(value.toByteArray())
    }

    /**
     * Appends the serialized form of [value].
     */
    fun append(value: Serializable) {
        val bytesStream = ByteArrayOutputStream()

        ObjectOutputStream(bytesStream).use { it.writeObject(value) }
        append(bytesStream.toByteArray())
    }

    /**
     * Appends the content of [file].
     * The hash of a directory includes the relative path of its files. The one of a missing file
     * holds its path.
     */
    fun append(file: File) {
        when {
            file.isFile -> {
                append(file.length().toString())
                file.forEachBlock(DEFAULT_BUFFER_SIZE, ::update)
            }

            file.isDirectory -> file.walkTopDown()
                // A link can lead to a directory that holds it
                .onEnter { it == file || !Files.isSymbolicLink(it.toPath()) }
                .filter { it.isFile }
                .sortedBy { it.relativeTo(file).path }
                .forEach { childFile ->
                    append(childFile.relativeTo(file).path)
                    append(childFile)
                }

            else -> append("missing ${file.path}")
        }
    }

    /**
     * Appends the relative path and the content of each of [files].
     */
    fun append(files: FileCollection) {
        files.asFileTree.visit {
            if (!isDirectory) {
                append(path)
                append(file)
            }
        }
    }
}

///////////////////////////////////////////////////////////////////////////
// Functions
///////////////////////////////////////////////////////////////////////////

/**
 * Returns the hash of what [block] appends.
 */
internal inline fun hashOf(block: Hash.() -> Unit): String = Hash().apply(block).value
