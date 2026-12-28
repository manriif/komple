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

import komple.task.download.DownloadTask
import komple.task.download.UrlDownloadTask
import komple.task.enableTracking
import komple.tool.extension.KompleToolExtension
import org.gradle.api.Task
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.TaskProvider
import org.gradle.kotlin.dsl.assign
import kotlin.reflect.KClass

/**
 * The receiver of `registerDownloadTask`, where a tool registers its download. The functions [url]
 * and [download] are simpler than [register].
 */
public interface DownloadTaskRegistrationScope<Extension : KompleToolExtension> :
    TaskRegistrationScope<Extension, DownloadTaskContext> {

    /**
     * Registers the download as a task of type [klass], and returns it.
     *
     * @param cacheable `true` to put the files into the build cache of Gradle. Otherwise, the
     * `@CacheableTask` of [klass] decides.
     * @param configure configures the task when the build needs it. The task must declare the
     * [outputDirectory][DownloadTaskContext.outputDirectory] of the context as its only output,
     * since the next step finds its files there.
     */
    public override fun <T : Task> register(
        klass: KClass<T>,
        cacheable: Boolean,
        configure: T.(context: DownloadTaskContext) -> Unit
    ): TaskProvider<T>

    /**
     * Says that the tool downloads nothing, like one that is already on the machine. The next step
     * finds an empty folder.
     */
    override fun skip(): TaskProvider<*>
}

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

/**
 * Registers the download as a task of type [T], and returns it. [download] is simpler for a task
 * that extends [DownloadTask].
 *
 * @param cacheable `true` to put the files into the build cache of Gradle. Otherwise, the
 * `@CacheableTask` of [T] decides.
 * @param configure configures the task when the build needs it. The task must declare the
 * [outputDirectory][DownloadTaskContext.outputDirectory] of the context as its only output, since
 * the next step finds its files there.
 */
public inline fun <reified T : Task> DownloadTaskRegistrationScope<*>.register(
    cacheable: Boolean = false,
    noinline configure: T.(context: DownloadTaskContext) -> Unit
): TaskProvider<T> = register(
    klass = T::class,
    cacheable = cacheable,
    configure = configure
)

/**
 * Registers the download as a task of type [T], and returns it. Its environment, its tracker and
 * its folder are set before [configure] runs, and the tracker is on.
 *
 * ```kotlin
 * download<PartsDownloadTask> {
 *     urls.add(extension.version.map { "https://example.com/demo-$it.zip" })
 * }
 * ```
 *
 * @param cacheable `true` to put the files into the build cache of Gradle. Otherwise, the
 * `@CacheableTask` of [T] decides.
 */
public inline fun <reified T : DownloadTask> DownloadTaskRegistrationScope<*>.download(
    cacheable: Boolean = false,
    noinline configure: (T.(context: DownloadTaskContext) -> Unit)? = null
): TaskProvider<T> = outputTool(cacheable) { context ->
    context.tracker.enableTracking()
    configure?.invoke(this, context)
}

/**
 * Registers the download of a single file, and returns its task.
 *
 * ```kotlin
 * url(extension.version.map { version ->
 *     "https://example.com/demo-$version.zip"
 * })
 * ```
 *
 * The file also goes into the build cache of Gradle, when the build uses it.
 * [noCache][komple.task.noCache] keeps a large one out of it.
 *
 * @param fileName the name of the file. By default, it is what follows the last `/` of [url].
 * @param configure configures the task when the build needs it
 */
public fun DownloadTaskRegistrationScope<*>.url(
    url: Provider<String>,
    fileName: Provider<String> = url.map { it.substringAfterLast('/') },
    configure: (UrlDownloadTask.(context: DownloadTaskContext) -> Unit)? = null
): TaskProvider<UrlDownloadTask> = download { context ->
    this.url = url
    this.fileName = fileName
    configure?.invoke(this, context)
}

/**
 * Registers the download of a single file whose address is already known, and returns its task. A
 * version that a script can set needs a provider instead.
 *
 * The file also goes into the build cache of Gradle, when the build uses it.
 * [noCache][komple.task.noCache] keeps a large one out of it.
 *
 * @param fileName the name of the file. By default, it is what follows the last `/` of [url].
 * @param configure configures the task when the build needs it
 */
public fun DownloadTaskRegistrationScope<*>.url(
    url: String,
    fileName: String = url.substringAfterLast('/'),
    configure: (UrlDownloadTask.(context: DownloadTaskContext) -> Unit)? = null
): TaskProvider<UrlDownloadTask> = url(
    url = providers.provider { url },
    fileName = providers.provider { fileName },
    configure = configure
)