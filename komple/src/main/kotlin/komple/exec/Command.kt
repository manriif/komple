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

import java.io.Serializable

/**
 * A command for the shell. It is a single one, like `make -j4`, or a chain of them, like
 * `./configure && make -j4`.
 *
 * The functions of the same name create it, and it runs once a [CommandExecutor] gets it.
 *
 * ```kotlin
 * Command("unzip", archive) {
 *     // Only runs when the archive is extracted
 *     then("make", "-j4 2>/dev/null")
 * }
 * ```
 *
 * **A text is shell code.** The shell reads it as it is, so it can hold several arguments or a
 * redirection.
 *
 * **A path is a single argument**, even with a space, when it comes as a [File][java.io.File] or as
 * a `RegularFile` or a `Directory` of Gradle. Its text alone breaks on a space.
 *
 * Any other object gives its text, so spread a list, and read a provider first.
 */
public interface Command : Serializable {

    /**
     * Returns the process that runs this command in the shell of [interpreter]. The paths get the
     * quotes of this shell.
     */
    public fun interpret(interpreter: CommandInterpreter): CommandLine

    /**
     * Returns a builder that starts with this command, to go on with the chain. This command stays
     * the same.
     */
    public fun toBuilder(): CommandBuilder
}

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

/**
 * Returns the command made of [args], with the executable first. [Command] tells how the shell
 * reads them.
 *
 * ```kotlin
 * Command("unzip", archive)       // unzip 'my files/tool.zip'
 * Command("unzip", archive.path)  // unzip my files/tool.zip
 * ```
 *
 * @throws IllegalStateException if [args] is empty
 */
public fun Command(vararg args: Any): Command =
    CommandBuilder(*args).build()

/**
 * Returns the chain that starts with the command made of [args], and that [build] goes on with.
 *
 * ```kotlin
 * Command("./configure", "--disable-nls") {
 *     then("make", "-j4")
 * }
 * ```
 *
 * @throws IllegalStateException if [args] is empty
 */
public inline fun Command(
    vararg args: Any,
    build: CommandBuilder.() -> Unit
): Command = CommandBuilder(*args).apply(build).build()