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
package komple.gradle.task

import komple.gradle.ignoreInGit
import komple.gradle.kompleChecksumsDirectory
import komple.gradle.kompleDirectory
import komple.gradle.util.dashCased
import komple.task.TaskStateTracker
import komple.task.disableTracking
import org.gradle.api.Project
import org.gradle.api.Task
import org.gradle.api.file.Directory
import org.gradle.api.tasks.TaskContainer
import org.gradle.api.tasks.TaskProvider
import org.gradle.kotlin.dsl.assign
import kotlin.reflect.KClass

/**
 * Returns the directory of the checksums of the task [taskName]. The names of the projects are in
 * its own, since two projects can have a task of the same name.
 */
private fun Project.checksumFile(taskName: String): Directory {
    var taskUniqueName = taskName
    var parentProject: Project? = this

    while (parentProject != null) {
        taskUniqueName = "${parentProject.name}-$taskUniqueName"
        parentProject = parentProject.parent
    }

    return kompleChecksumsDirectory.dir(taskUniqueName.lowercase())
}

/**
 * Gives this task a [TaskStateTracker], which tells it whether its inputs or its files changed
 * since its last run. The task gets it in [configure], with the rest of its configuration.
 *
 * ```kotlin
 * tasks.register<FetchModelTask>("fetchModel") {
 *     track { tracker ->
 *         tracker.enableTracking()
 *
 *         this.tracker = tracker
 *         url = "https://example.com/model.bin"
 *         model = layout.buildDirectory.file("model.bin")
 *     }
 * }
 * ```
 *
 * The tracker is off until `enableTracking` turns it on. It records the state of the task when a
 * run succeeds. An action that comes after `track`, like a `doLast`, is not part of this state.
 */
public fun <T : Task> T.track(configure: T.(tracker: TaskStateTracker) -> Unit) {
    val kompleDirectory = project.kompleDirectory
    val checksumDirectory = project.checksumFile(name.dashCased())
    val tracker = DefaultTaskStateTracker(checksumDirectory, logger, project.objects)

    tracker.disableTracking()
    configure(this, tracker)

    tracker.inputs = inputs
    tracker.outputFiles = outputs.files

    // A change of the code gives the task a new key in the build cache, where the files of the old
    // code would then pass for those of the new one
    outputs.doNotCacheIf("Komple keeps the files of the last run") { tracker.canKeepOutputs() }

    // Unlike an action, it also runs when the files of the task come from the build cache
    onlyIf {
        kompleDirectory.ignoreInGit()
        true
    }

    doLast {
        tracker.updateChecksums()
    }
}

/**
 * Registers a task that has a tracker, whose outputs go into the build cache when it is
 * [cacheable].
 */
internal fun <T : Task> TaskContainer.registerKompleTask(
    name: String,
    type: KClass<T>,
    cacheable: Boolean,
    configure: T.(context: TaskStateTracker) -> Unit,
): TaskProvider<T> = register(name, type.java) {
    if (cacheable) {
        outputs.cacheIf { true }
    }

    track(configure)
}