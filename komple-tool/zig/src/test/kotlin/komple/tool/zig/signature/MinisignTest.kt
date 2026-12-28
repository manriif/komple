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

import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails

/**
 * Checks a signature that minisign wrote for a file that holds `test`. It comes from the tests of
 * [minisign-verify](https://github.com/jedisct1/rust-minisign-verify), by the author of minisign.
 */
class MinisignTest {

    private val publicKey = "RWQf6LRCGA9i53mlYecO4IzT51TGPpvWucNSCh1CBM0QTaLn73Y7GFO3"

    private lateinit var file: File
    private lateinit var signatureFile: File

    @BeforeTest
    fun createFiles(@TempDir directory: File) {
        file = directory.resolve("test")
        file.writeText("test")

        signatureFile = directory.resolve("test.minisig")
        signatureFile.writeText(
            """
            untrusted comment: signature from minisign secret key
            RUQf6LRCGA9i559r3g7V1qNyJDApGip8MfqcadIgT9CuhV3EMhHoN1mGTkUidF/z7SrlQgXdy8ofjb7bNJJylDOocrCo8KLzZwo=
            trusted comment: timestamp:1556193335${'\t'}file:test
            y/rUw2y8/hOUYjZU71eHp/Wo1KZ40fGy2VJEDl34XMJM+TX48Ss/17u3IvIfbVR1FkZZSNCisQbuQY+bHwhEBg==
            """.trimIndent()
        )
    }

    @Test
    fun signedFileGivesTheTrustedComment() {
        val comment = file.verifySignature(signatureFile, publicKey)

        assertEquals("timestamp:1556193335\tfile:test", comment)
    }

    @Test
    fun changedFileIsRefused() {
        file.writeText("Test")

        assertFails { file.verifySignature(signatureFile, publicKey) }
    }

    @Test
    fun changedCommentIsRefused() {
        signatureFile.writeText(signatureFile.readText().replace("file:test", "file:other"))

        assertFails { file.verifySignature(signatureFile, publicKey) }
    }

    @Test
    fun otherKeyIsRefused() {
        val otherKey = "RWSGOq2NVecA2UPNdBUZykf1CCb147pkmdtYxgb3Ti+JO/wCYvhbAb/U"

        assertFails { file.verifySignature(signatureFile, otherKey) }
    }
}
