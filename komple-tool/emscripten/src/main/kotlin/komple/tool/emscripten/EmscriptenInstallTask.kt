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
package komple.tool.emscripten

import komple.exec.Command
import komple.platform.OperatingSystem
import komple.task.clearAndGetAsFile
import komple.task.install.CommandInstallTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.work.DisableCachingByDefault
import java.io.File

/**
 * Task responsible for installing Emscripten.
 */
@DisableCachingByDefault(because = "Emscripten is too large, the tracker approach is preferred")
internal abstract class EmscriptenInstallTask : CommandInstallTask() {

    @get:Internal
    abstract val operatingSystem: Property<OperatingSystem.Host>

    @get:Input
    abstract val emscriptenVersion: Property<String>

    /**
     * The folder where Emscripten keeps its libraries, with one folder per version. It is no
     * output, since every compilation can add to it.
     */
    @get:Internal
    abstract val cacheDirectory: DirectoryProperty

    /**
     * Returns the command that compiles the Python files of the SDK.
     *
     * Python does it otherwise on their first use, which changes the installation. Emscripten
     * starts it with `-E`, so no variable prevents that. A failure only costs time later.
     *
     * On Windows, it also compiles those of the Python that comes with the SDK. They are already
     * compiled, but emsdk unpacks them with a new date, so Python takes them for outdated
     * (emsdk 6.0.3).
     */
    private fun compilePythonCommand(): String = when (operatingSystem.get()) {
        MacOS, Linux -> $$"(source ./emsdk_env.sh && \"${EMSDK_PYTHON:-python3}\" " +
            "-m compileall -qq upstream/emscripten || true)"

        Windows -> "for /d %d in (python\\*) do \"%d\\python.exe\" " +
            "-m compileall -qq \"%d\\Lib\" upstream\\emscripten & exit 0"
    }

    override fun buildCommand(outputDirectory: File): Command {
        val version = emscriptenVersion.get()
        val shippedCache = outputDirectory.resolve("upstream/emscripten/cache")

        // A single version is installed at a time, so the cache of another one is of no use
        val cache = fileOperations.clearAndGetAsFile(cacheDirectory).resolve(version)

        val (emsdk, move) = when (operatingSystem.get()) {
            MacOS, Linux -> "./emsdk" to "mv"
            Windows -> "emsdk.bat" to "move"
        }

        return Command(emsdk, "install", version) {
            then(emsdk, "activate", version)

            // The libraries that come with the SDK, which Emscripten builds in an empty cache
            then(move, shippedCache, cache)
            then(compilePythonCommand())
        }
    }
}
