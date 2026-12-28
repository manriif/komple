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
package komple.task.integrity

import komple.task.singleFile
import org.gradle.api.GradleException
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.TaskAction
import java.io.OutputStream
import java.security.DigestInputStream
import java.security.MessageDigest
import java.util.HexFormat

/**
 * Checks that the downloaded file, the only one of its input, has the expected checksum. The task
 * fails otherwise, and tells the checksum of the file. A tool registers it with
 * [checksum][komple.tool.task.checksum].
 */
@CacheableTask
public abstract class ChecksumIntegrityTask : IntegrityTask() {

    /**
     * The expected checksum, in hexadecimal, in lower case or in upper case.
     */
    @get:Input
    public abstract val checksum: Property<String>

    /**
     * The algorithm that gives the [checksum].
     */
    @get:Input
    public abstract val algorithm: Property<DigestAlgorithm>

    @TaskAction
    internal fun integrity() {
        val inputFile = inputDirectory.get().asFile.singleFile
        val algorithm = algorithm.get().toMessageDigestConstant()
        val messageDigest = MessageDigest.getInstance(algorithm)
        val expectedChecksum = checksum.get()

        DigestInputStream(inputFile.inputStream(), messageDigest).use { stream ->
            stream.transferTo(OutputStream.nullOutputStream())
        }

        val actualChecksum = HexFormat.of().formatHex(messageDigest.digest())

        if (!actualChecksum.equals(expectedChecksum, ignoreCase = true)) {
            throw GradleException(
                "The $algorithm checksum of $inputFile is $actualChecksum, but $expectedChecksum " +
                        "was expected. If the expected checksum is right, delete the file and run " +
                        "its download with --rerun."
            )
        }
    }
}
