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
package komple.tool.task

import komple.task.enableTracking
import komple.task.install.CommandInstallTask
import komple.task.install.DefaultCommandInstallTask
import komple.task.install.InstallCommandProvider
import komple.task.install.InstallTask
import komple.tool.extension.KompleToolExtension
import org.gradle.api.Task
import org.gradle.api.tasks.TaskProvider
import org.gradle.kotlin.dsl.assign
import kotlin.reflect.KClass

/**
 * The receiver of `registerInstallTask`, where a tool registers its installation. The functions
 * [command] and [install] are simpler than [register].
 */
public interface InstallTaskRegistrationScope<Extension : KompleToolExtension> :
    TaskRegistrationScope<Extension, InstallTaskContext> {

    /**
     * Registers the installation as a task of type [klass], and returns it.
     *
     * @param cacheable `true` to put the files into the build cache of Gradle. Otherwise, the
     * `@CacheableTask` of [klass] decides.
     * @param configure configures the task when the build needs it. With the
     * [inputDirectory][InstallTaskContext.inputDirectory] of the context as an input, the task
     * waits for the step before. It must declare the
     * [outputDirectory][InstallTaskContext.outputDirectory] as its only output, since the commands
     * find the tool there.
     */
    public override fun <T : Task> register(
        klass: KClass<T>,
        cacheable: Boolean,
        configure: T.(context: InstallTaskContext) -> Unit
    ): TaskProvider<T>

    /**
     * Says that the tool works as it is. Its folder is then the one of the extracted files, or the
     * one of the downloaded files for a tool without an extraction.
     */
    override fun skip(): TaskProvider<*>
}

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

/**
 * Registers the installation as a task of type [T], and returns it. [install] is simpler for a task
 * that extends [InstallTask].
 *
 * @param cacheable `true` to put the files into the build cache of Gradle. Otherwise, the
 * `@CacheableTask` of [T] decides.
 * @param configure configures the task when the build needs it. With the
 * [inputDirectory][InstallTaskContext.inputDirectory] of the context as an input, the task waits
 * for the step before. It must declare the [outputDirectory][InstallTaskContext.outputDirectory] as
 * its only output, since the commands find the tool there.
 */
public inline fun <reified T : Task> InstallTaskRegistrationScope<*>.register(
    cacheable: Boolean = false,
    noinline configure: T.(context: InstallTaskContext) -> Unit
): TaskProvider<T> = register(
    klass = T::class,
    cacheable = cacheable,
    configure = configure
)

/**
 * Registers the installation as a task of type [T], and returns it. Its environment, its tracker
 * and its folders are set before [configure] runs, and the tracker is on.
 *
 * @param cacheable `true` to put the files into the build cache of Gradle. Otherwise, the
 * `@CacheableTask` of [T] decides.
 */
public inline fun <reified T : InstallTask> InstallTaskRegistrationScope<*>.install(
    cacheable: Boolean = false,
    noinline configure: (T.(context: InstallTaskContext) -> Unit)? = null
): TaskProvider<T> = outputTool(cacheable) { context ->
    this.inputDirectory = context.inputDirectory
    context.tracker.enableTracking()
    configure?.invoke(this, context)
}

/**
 * Registers an installation that runs a command as a task of type [T], and returns it. Its
 * environment, its tracker and its folders are set before [configure] runs, and the tracker is on.
 *
 * @param cacheable `true` to put the files into the build cache of Gradle. Otherwise, the
 * `@CacheableTask` of [T] decides.
 */
public inline fun <reified T : CommandInstallTask> InstallTaskRegistrationScope<*>.command(
    cacheable: Boolean = false,
    noinline configure: (T.(context: InstallTaskContext) -> Unit)? = null
): TaskProvider<T> = install<T>(cacheable, configure)

/**
 * Registers an installation that runs the command of [provider] in a copy of the extracted files,
 * and returns its task. The command finds the tools that this one depends on.
 *
 * ```kotlin
 * command { outputDirectory ->
 *     Command("./configure", "--prefix=$outputDirectory/build") {
 *         then("make", "install")
 *     }
 * }
 * ```
 *
 * Another command does not install the tool again, since the command is not an input of the task.
 * The clean task of the tool makes it run.
 */
public fun InstallTaskRegistrationScope<*>.command(
    provider: InstallCommandProvider
): TaskProvider<DefaultCommandInstallTask> = command(false) {
    this.provider = provider
}