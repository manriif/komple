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
package komple.tests

import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.util.Base64
import java.util.HexFormat
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Returns the files of the demo tool, whose library answers 40 plus `DEMO_OFFSET`.
 */
internal fun demoFiles(): Map<String, String> = mapOf(
    "bin/demo" to "#!/bin/sh\necho demo\n",
    "include/demo.h" to """
        #ifndef DEMO_H
        #define DEMO_H

        #define DEMO_CONSTANT 7

        int demo_answer(void);
        int demo_excluded(void);
        const char* demo_text(const char* text);

        #endif
    """.trimIndent(),
    "src/demo.c" to """
        #include "demo.h"

        int demo_answer(void) { return 40 + DEMO_OFFSET; }
        int demo_excluded(void) { return 0; }
        const char* demo_text(const char* text) { return text; }
    """.trimIndent()
)

/**
 * Returns a zip archive that holds [files], by path, in the folder [root].
 */
internal fun zipOf(root: String, files: Map<String, String>): ByteArray {
    val output = ByteArrayOutputStream()

    ZipOutputStream(output).use { zip ->
        files.forEach { [path, content] ->
            zip.putNextEntry(ZipEntry("$root/$path"))
            zip.write(content.encodeToByteArray())
        }
    }

    return output.toByteArray()
}

/**
 * Archive that Python wrote in the `.tar.gz` format. It holds `demo-1.0/bin/demo`, behind an entry
 * called `././@PaxHeader` that gives the time of this file.
 */
internal val PythonArchive: ByteArray = Base64.getDecoder().decode(
    "H4sIAAAAAAAC/9PT19N3CEis8EhNTEktYqAJMIAAXLSBgaEpgg0SNzQwMjRkUKhgoAMoLS5JLAJazzAygaGxQm5JZm6q" +
            "raGeKRfDKBhpICU1N1/XUM9APykzTx/EoVH+NzMxwZ3/DUzQ87+puRmDgsFo/qc5KMnPzxnNBaNgFIyCUTDy" +
            "AAC37JzMAAwAAA=="
)

/**
 * Returns the SHA-256 checksum of `this` content.
 */
internal fun ByteArray.sha256(): String =
    HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(this))
