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
package komple.exec

import org.gradle.api.file.FileSystemLocation
import org.gradle.api.provider.Provider

/**
 * Fills the environment of a tool. Each function adds to what the earlier calls gave.
 *
 * A provider without a value makes the tasks that use the tool fail.
 */
public interface ShellEnvironmentBuilder {

    /**
     * Adds a command that runs before those that use the tool, in the same shell. The first one
     * added runs first.
     *
     * ```kotlin
     * command(installDirectory.map { Command("source", it.file("environment.sh")) })
     * ```
     */
    public fun command(commandProvider: Provider<Command>)

    /**
     * Adds a folder to the `PATH`. The last one added comes first.
     */
    public fun path(pathProvider: Provider<String>)

    /**
     * Sets the environment variable [name] to the value of [valueProvider].
     */
    public fun variable(
        name: String,
        valueProvider: Provider<String>
    )
}

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

/**
 * Adds a folder to the `PATH`. The last one added comes first.
 *
 * ```kotlin
 * path(installDirectory.map { it.dir("bin") })
 * ```
 */
public fun ShellEnvironmentBuilder.path(pathProvider: Provider<out FileSystemLocation>) {
    path(pathProvider.map { it.asFile.absolutePath })
}

/**
 * Sets the environment variable [name] to the absolute path of a folder or of a file.
 *
 * ```kotlin
 * variable("ANDROID_NDK_HOME", installDirectory)
 * ```
 */
public fun ShellEnvironmentBuilder.variable(
    name: String,
    valueProvider: Provider<out FileSystemLocation>
) {
    variable(
        name = name,
        valueProvider = valueProvider.map { it.asFile.absolutePath }
    )
}