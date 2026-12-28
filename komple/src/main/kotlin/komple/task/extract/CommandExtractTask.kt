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

import komple.exec.Command
import komple.task.clearAndGetAsFile
import komple.task.hasChanged
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault
import java.io.File

/**
 * The base of a task that extracts a tool with a command. An [ExtractCommandProvider] is enough
 * when the command only needs the two folders.
 */
@DisableCachingByDefault(because = "Abstract super-class, not to be instantiated directly")
public abstract class CommandExtractTask : ExtractTask() {

    /**
     * Returns the command that extracts the files of [inputDirectory] into [outputDirectory], which
     * is empty. It runs in [inputDirectory].
     */
    protected abstract fun buildCommand(
        inputDirectory: File,
        outputDirectory: File
    ): Command

    @TaskAction
    internal fun extract() {
        val tracker = tracker.get()

        if (!tracker.hasChanged()) {
            didWork = false
            return logger.lifecycle("Skipping extract command execution")
        }

        val inputDirectory = inputDirectory.get().asFile
        val outputDirectory = fileOperations.clearAndGetAsFile(outputDirectory)

        newCommandExecutor().execute(
            command = buildCommand(inputDirectory, outputDirectory),
            workingDirectory = inputDirectory
        )
    }
}