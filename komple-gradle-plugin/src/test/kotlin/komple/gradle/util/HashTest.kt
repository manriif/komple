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

import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.condition.DisabledOnOs
import org.junit.jupiter.api.condition.OS
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class HashTest {

    @Test
    fun hashTellsTheValuesApart() {
        val hash = hashOf {
            append("ab")
            append("c")
        }

        val otherHash = hashOf {
            append("a")
            append("bc")
        }

        assertNotEquals(hash, otherHash)
    }

    @Test
    fun hashOfAFolderFollowsItsFiles(@TempDir directory: File) {
        val file = directory.resolve("one.txt").apply { writeText("1") }
        val hash = hashOf { append(directory) }

        assertEquals(hash, hashOf { append(directory) })

        file.writeText("2")
        assertNotEquals(hash, hashOf { append(directory) })

        file.writeText("1")
        file.renameTo(directory.resolve("two.txt"))
        assertNotEquals(hash, hashOf { append(directory) })
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    fun hashOfAFolderIgnoresALinkToItself(@TempDir directory: File) {
        directory.resolve("one.txt").writeText("1")
        val hash = hashOf { append(directory) }

        Files.createSymbolicLink(directory.resolve("link").toPath(), directory.toPath())
        assertEquals(hash, hashOf { append(directory) })
    }

    @Test
    fun hashOfTheInputsFollowsThePathOfAFile(@TempDir directory: File) {
        val file = directory.resolve("one.txt").apply { writeText("1") }
        val inputs = ProjectBuilder.builder().build().fileTree(directory)
        val hash = hashOf { append(inputs) }

        file.renameTo(directory.resolve("two.txt"))
        assertNotEquals(hash, hashOf { append(inputs) })
    }

    @Test
    fun missingFileHasAHashOfItsOwn(@TempDir directory: File) {
        val file = directory.resolve("source.c")
        val missingHash = hashOf { append(file) }

        file.writeText("")

        assertNotEquals(missingHash, hashOf { append(file) })
    }
}
