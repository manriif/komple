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

import komple.task.clearAndGetAsFile
import komple.task.hasChanged
import komple.task.singleFile
import org.gradle.api.file.FileSystemOperations
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault
import java.io.File
import kotlin.io.path.createTempDirectory

/**
 * The base of a task that extracts a tool from a disk image, the single `.dmg` file of its input. A
 * [DmgContentExtractor] is enough when the copy only needs the two folders.
 *
 * The task opens the image, calls [extractContent] and closes the image. It only works on macOS.
 */
@DisableCachingByDefault(because = "Abstract super-class, not to be instantiated directly")
public abstract class DmgExtractTask : ExtractTask() {

    /**
     * Copies what the tool needs from [mountPoint], the folder of the open image, into
     * [outputDirectory], which is empty.
     */
    protected abstract fun FileSystemOperations.extractContent(
        mountPoint: File,
        outputDirectory: File
    )

    @TaskAction
    internal fun extract() {
        val tracker = tracker.get()

        if (!tracker.hasChanged()) {
            didWork = false
            return logger.lifecycle("Skipping DMG extraction")
        }

        val dmgFile = inputDirectory.get().asFile.singleFile
        val outputDirectory = fileOperations.clearAndGetAsFile(outputDirectory)
        val mountPoint = createTempDirectory("komple-dmg").toFile()

        execOperations.exec {
            commandLine(
                "hdiutil", "attach", dmgFile,
                "-mountpoint", mountPoint,
                "-nobrowse", "-readonly", "-quiet"
            )
        }

        try {
            fileOperations.extractContent(mountPoint, outputDirectory)
        } finally {
            // The volume is read-only, so nothing is lost when another process still looks at it
            execOperations.exec {
                commandLine("hdiutil", "detach", mountPoint, "-force", "-quiet")
            }

            mountPoint.delete()
        }
    }
}
