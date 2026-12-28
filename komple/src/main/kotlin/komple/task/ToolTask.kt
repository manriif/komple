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
package komple.task

import komple.exec.KompleExecTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileSystemOperations
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.OutputDirectory
import org.gradle.work.DisableCachingByDefault
import javax.inject.Inject

/**
 * The base of the tasks that install a tool. Extend the class of a step instead, like
 * [DownloadTask][komple.task.download.DownloadTask] or
 * [InstallTask][komple.task.install.InstallTask].
 *
 * Its environment holds the tools that this one depends on.
 */
@DisableCachingByDefault(because = "Abstract super-class, not to be instantiated directly")
public abstract class ToolTask : KompleExecTask()

/**
 * The base of the steps that write files: the download, the extraction and the installation.
 */
@DisableCachingByDefault(because = "Abstract super-class, not to be instantiated directly")
public abstract class OutputToolTask : ToolTask() {

    /**
     * Copies and deletes files.
     */
    @get:Inject
    protected abstract val fileOperations: FileSystemOperations

    /**
     * Tells whether the step has something to do. The functions of a step, like `install`, set it.
     * Behind `register` or `tool`, the task sets it from the context.
     */
    @get:Internal
    public abstract val tracker: Property<TaskStateTracker>

    /**
     * The folder to write to, where the next step finds its files. The functions of a step, like
     * `install`, set it. Behind `register` or `tool`, the task sets it from the context.
     */
    @get:OutputDirectory
    public abstract val outputDirectory: DirectoryProperty
}

