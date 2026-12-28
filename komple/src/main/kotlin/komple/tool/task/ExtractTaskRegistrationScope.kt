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
import komple.task.extract.CommandExtractTask
import komple.task.extract.DefaultCommandExtractTask
import komple.task.extract.DefaultDmgExtractTask
import komple.task.extract.DmgContentExtractor
import komple.task.extract.DmgExtractTask
import komple.task.extract.ExtractCommandProvider
import komple.task.extract.ExtractTask
import komple.task.extract.UnarchiveExtractTask
import komple.task.extract.UntarGzipExtractTask
import komple.task.extract.UntarXzExtractTask
import komple.task.extract.UnzipExtractTask
import komple.tool.extension.KompleToolExtension
import org.gradle.api.Task
import org.gradle.api.tasks.TaskProvider
import org.gradle.kotlin.dsl.assign
import kotlin.reflect.KClass

/**
 * The receiver of `registerExtractTask`, where a tool registers its extraction. The functions
 * [unzip], [untarGzip], [untarXz], [dmg], [command] and [extract] are simpler than [register].
 */
public interface ExtractTaskRegistrationScope<Extension : KompleToolExtension> :
    TaskRegistrationScope<Extension, ExtractTaskContext> {

    /**
     * Registers the extraction as a task of type [klass], and returns it.
     *
     * @param cacheable `true` to put the files into the build cache of Gradle. Otherwise, the
     * `@CacheableTask` of [klass] decides.
     * @param configure configures the task when the build needs it. With the
     * [inputDirectory][ExtractTaskContext.inputDirectory] of the context as an input, the task
     * waits for the step before. It must declare the
     * [outputDirectory][ExtractTaskContext.outputDirectory] as its only output, since the next step
     * finds its files there.
     */
    public override fun <T : Task> register(
        klass: KClass<T>,
        cacheable: Boolean,
        configure: T.(context: ExtractTaskContext) -> Unit
    ): TaskProvider<T>

    /**
     * Says that the tool has nothing to extract. The installation then works on the downloaded
     * files.
     */
    override fun skip(): TaskProvider<*>
}

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

/**
 * Registers the extraction as a task of type [T], and returns it. [extract] is simpler for a task
 * that extends [ExtractTask].
 *
 * @param cacheable `true` to put the files into the build cache of Gradle. Otherwise, the
 * `@CacheableTask` of [T] decides.
 * @param configure configures the task when the build needs it. With the
 * [inputDirectory][ExtractTaskContext.inputDirectory] of the context as an input, the task waits
 * for the step before. It must declare the [outputDirectory][ExtractTaskContext.outputDirectory] as
 * its only output, since the next step finds its files there.
 */
public inline fun <reified T : Task> ExtractTaskRegistrationScope<*>.register(
    cacheable: Boolean = false,
    noinline configure: T.(context: ExtractTaskContext) -> Unit
): TaskProvider<T> = register(
    klass = T::class,
    cacheable = cacheable,
    configure = configure
)

/**
 * Registers the extraction as a task of type [T], and returns it. Its environment, its tracker and
 * its folders are set before [configure] runs, and the tracker is on.
 *
 * @param cacheable `true` to put the files into the build cache of Gradle. Otherwise, the
 * `@CacheableTask` of [T] decides.
 */
public inline fun <reified T : ExtractTask> ExtractTaskRegistrationScope<*>.extract(
    cacheable: Boolean = false,
    noinline configure: (T.(context: ExtractTaskContext) -> Unit)? = null
): TaskProvider<T> = outputTool(cacheable) { context ->
    this.inputDirectory = context.inputDirectory
    context.tracker.enableTracking()
    configure?.invoke(this, context)
}

/**
 * Registers the extraction of an archive as a task of type [T], and returns it. Its environment,
 * its tracker and its folders are set before [configure] runs, and the tracker is on.
 *
 * @param enclosedContent whether the content of the archive is in a single folder, which must go.
 * The file `demo-1.0/bin/demo` then becomes `bin/demo`.
 * @param cacheable `true` to put the files into the build cache of Gradle. Otherwise, the
 * `@CacheableTask` of [T] decides.
 */
public inline fun <reified T : UnarchiveExtractTask> ExtractTaskRegistrationScope<*>.unarchive(
    enclosedContent: Boolean,
    cacheable: Boolean = false,
    noinline configure: (T.(context: ExtractTaskContext) -> Unit)? = null
): TaskProvider<T> = extract<T>(cacheable) { context ->
    this.enclosedContent = enclosedContent
    configure?.invoke(this, context)
}

/**
 * Registers the extraction of a `.tar.gz` archive, the only downloaded file, and returns its task.
 *
 * The files also go into the build cache of Gradle, when the build uses it.
 * [noCache][komple.task.noCache] keeps large ones out of it.
 *
 * @param enclosedContent whether the content of the archive is in a single folder, which must go.
 * The file `demo-1.0/bin/demo` then becomes `bin/demo`.
 * @param configure configures the task when the build needs it
 */
public fun ExtractTaskRegistrationScope<*>.untarGzip(
    enclosedContent: Boolean = false,
    configure: (UntarGzipExtractTask.(context: ExtractTaskContext) -> Unit)? = null
): TaskProvider<UntarGzipExtractTask> = unarchive(
    enclosedContent = enclosedContent,
    configure = configure
)

/**
 * Registers the extraction of a `.tar.xz` archive, the only downloaded file, and returns its task.
 *
 * The files also go into the build cache of Gradle, when the build uses it.
 * [noCache][komple.task.noCache] keeps large ones out of it.
 *
 * @param enclosedContent whether the content of the archive is in a single folder, which must go.
 * The file `demo-1.0/bin/demo` then becomes `bin/demo`.
 * @param configure configures the task when the build needs it
 */
public fun ExtractTaskRegistrationScope<*>.untarXz(
    enclosedContent: Boolean = false,
    configure: (UntarXzExtractTask.(context: ExtractTaskContext) -> Unit)? = null
): TaskProvider<UntarXzExtractTask> = unarchive(
    enclosedContent = enclosedContent,
    configure = configure
)

/**
 * Registers the extraction of a `.zip` archive, the only downloaded file, and returns its task.
 *
 * The files also go into the build cache of Gradle, when the build uses it.
 * [noCache][komple.task.noCache] keeps large ones out of it.
 *
 * @param enclosedContent whether the content of the archive is in a single folder, which must go.
 * The file `demo-1.0/bin/demo` then becomes `bin/demo`.
 * @param configure configures the task when the build needs it
 */
public fun ExtractTaskRegistrationScope<*>.unzip(
    enclosedContent: Boolean = false,
    configure: (UnzipExtractTask.(context: ExtractTaskContext) -> Unit)? = null
): TaskProvider<UnzipExtractTask> = unarchive(
    enclosedContent = enclosedContent,
    configure = configure
)

/**
 * Registers the extraction of a disk image as a task of type [T], and returns it. Its environment,
 * its tracker and its folders are set before [configure] runs, and the tracker is on.
 *
 * @param cacheable `true` to put the files into the build cache of Gradle. Otherwise, the
 * `@CacheableTask` of [T] decides.
 */
public inline fun <reified T : DmgExtractTask> ExtractTaskRegistrationScope<*>.dmg(
    cacheable: Boolean = false,
    noinline configure: (T.(context: ExtractTaskContext) -> Unit)? = null
): TaskProvider<T> = extract<T>(cacheable, configure)

/**
 * Registers the extraction of a disk image, the only downloaded file, and returns its task. The
 * [extractor] copies the files out of the open image. It only works on macOS.
 *
 * ```kotlin
 * dmg({ mountPoint, outputDirectory ->
 *     copy {
 *         from(mountPoint.resolve("Demo.app"))
 *         into(outputDirectory)
 *     }
 * })
 * ```
 *
 * @param configure configures the task when the build needs it
 */
public fun ExtractTaskRegistrationScope<*>.dmg(
    extractor: DmgContentExtractor,
    configure: (DefaultDmgExtractTask.(context: ExtractTaskContext) -> Unit)? = null
): TaskProvider<DefaultDmgExtractTask> = dmg { context ->
    this.extractor = extractor
    configure?.invoke(this, context)
}

/**
 * Registers an extraction that runs a command as a task of type [T], and returns it. Its
 * environment, its tracker and its folders are set before [configure] runs, and the tracker is on.
 *
 * @param cacheable `true` to put the files into the build cache of Gradle. Otherwise, the
 * `@CacheableTask` of [T] decides.
 */
public inline fun <reified T : CommandExtractTask> ExtractTaskRegistrationScope<*>.command(
    cacheable: Boolean = false,
    noinline configure: (T.(context: ExtractTaskContext) -> Unit)? = null
): TaskProvider<T> = extract<T>(cacheable, configure)

/**
 * Registers an extraction that runs the command of [provider], and returns its task. The command
 * finds the tools that this one depends on.
 *
 * ```kotlin
 * command { inputDirectory, outputDirectory ->
 *     Command("7z", "x", inputDirectory.singleFile, "-o$outputDirectory")
 * }
 * ```
 *
 * Another command does not extract the tool again, since the command is not an input of the task.
 * The clean task of the tool makes it run.
 */
public fun ExtractTaskRegistrationScope<*>.command(
    provider: ExtractCommandProvider
): TaskProvider<DefaultCommandExtractTask> = command(false) {
    this.provider = provider
}