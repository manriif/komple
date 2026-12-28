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
package komple.gradle.tool.task

import komple.gradle.kompleDirectory
import komple.gradle.kompleToolsDirectories
import komple.gradle.util.dashCased
import org.gradle.api.DefaultTask
import org.gradle.api.Project
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.Directory
import org.gradle.api.file.FileSystemOperations
import org.gradle.api.provider.ListProperty
import org.gradle.api.tasks.Delete
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.TaskProvider
import org.gradle.kotlin.dsl.assign
import org.gradle.kotlin.dsl.register
import org.gradle.work.DisableCachingByDefault
import javax.inject.Inject

/**
 * Task responsible for deleting the directories that no tool of the build uses.
 */
@DisableCachingByDefault(because = "It only deletes files")
internal abstract class CleanUnusedToolsTask : DefaultTask() {

    @get:Inject
    abstract val fileOperations: FileSystemOperations

    /**
     * Directories where each tool has a directory of its own.
     */
    @get:Internal
    abstract val toolsDirectories: ListProperty<Directory>

    /**
     * Files and directories that the tools of the build use.
     */
    @get:Internal
    abstract val usedFiles: ConfigurableFileCollection

    @TaskAction
    fun clean() {
        val usedFiles = usedFiles.files

        val unusedDirectories = toolsDirectories.get()
            .flatMap { it.asFile.listFiles().orEmpty().asList() }
            .filter { directory -> usedFiles.none { it.startsWith(directory) } }

        didWork = fileOperations.delete { delete(unusedDirectories) }.didWork
    }
}

///////////////////////////////////////////////////////////////////////////
// Registration
///////////////////////////////////////////////////////////////////////////

/**
 * Registers the task that deletes everything that Komple keeps.
 */
internal fun Project.registerCleanTask() {
    tasks.register<Delete>("kompleClean") {
        group = KOMPLE_TOOLS_TASK_GROUP
        description = "Delete all the tools, with the .komple directory."
        delete(kompleDirectory)
    }
}

/**
 * Registers the task that deletes what the tools of the build do not use.
 */
internal fun Project.registerCleanUnusedTask(): TaskProvider<CleanUnusedToolsTask> =
    tasks.register<CleanUnusedToolsTask>("kompleCleanUnused") {
        group = KOMPLE_TOOLS_TASK_GROUP
        description = "Delete what no tool of the build uses, like a tool that was removed from it."
        toolsDirectories = kompleToolsDirectories
    }

/**
 * Registers the task that deletes everything about the tool [toolName].
 */
internal fun Project.registerToolCleanTask(toolName: String) {
    tasks.register<Delete>(toolTaskName(toolName, TASK_TOOL_CLEAN_POSTFIX)) {
        group = KOMPLE_TOOLS_TASK_GROUP
        description = "Delete the $toolName tool. It is installed again when a task needs it."
        delete(kompleToolsDirectories.map { it.dir(toolName.dashCased()) })
    }
}
