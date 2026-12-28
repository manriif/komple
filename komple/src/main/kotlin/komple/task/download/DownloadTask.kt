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
package komple.task.download

import komple.task.OutputToolTask
import org.gradle.api.GradleException
import org.gradle.work.DisableCachingByDefault
import java.io.File
import java.io.IOException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.StandardOpenOption.CREATE
import java.nio.file.StandardOpenOption.TRUNCATE_EXISTING
import java.nio.file.StandardOpenOption.WRITE
import java.time.Duration

/**
 * The base of a task that downloads a tool. A [UrlDownloadTask] is enough for a single file. Extend
 * this class for the other cases, and register it with [download][komple.tool.task.download].
 *
 * ```kotlin
 * @CacheableTask
 * abstract class PartsDownloadTask : DownloadTask() {
 *
 *     @get:Input
 *     abstract val urls: ListProperty<String>
 *
 *     @TaskAction
 *     fun download() {
 *         if (!tracker.get().hasChanged()) {
 *             didWork = false
 *             return
 *         }
 *
 *         val directory = fileOperations.clearAndGetAsFile(outputDirectory)
 *         val client = newHttpClient()
 *
 *         urls.get().forEach { url ->
 *             client.downloadFile(directory.resolve(url.substringAfterLast('/')), url)
 *         }
 *     }
 * }
 * ```
 */
@DisableCachingByDefault(because = "Abstract super-class, not to be instantiated directly")
public abstract class DownloadTask : OutputToolTask() {

    /**
     * Returns a client that follows the redirects, unless they go from HTTPS to HTTP. It gives up
     * when a server takes more than 30 seconds to accept the connection.
     */
    protected fun newHttpClient(): HttpClient = HttpClient.newBuilder()
        .followRedirects(HttpClient.Redirect.NORMAL)
        .connectTimeout(Duration.ofSeconds(30))
        .build()

    /**
     * Downloads [url] into [file], whose folder must exist. It replaces a file that is already
     * there.
     *
     * @throws GradleException if the connection fails, or if the server answers with a status that
     * is not 200
     */
    protected fun HttpClient.downloadFile(
        file: File,
        url: String
    ) {
        val request = HttpRequest
            .newBuilder(URI.create(url))
            .build()

        // By default, the end of a longer file that is already there stays
        val handler = HttpResponse.BodyHandlers
            .ofFile(file.toPath(), CREATE, WRITE, TRUNCATE_EXISTING)

        val response = try {
            send(request, handler)
        } catch (exception: IOException) {
            throw GradleException("Failed to download $url", exception)
        }

        if (response.statusCode() != 200) {
            throw GradleException(
                "Failed to download $url, the server answered with status ${response.statusCode()}"
            )
        }
    }
}
