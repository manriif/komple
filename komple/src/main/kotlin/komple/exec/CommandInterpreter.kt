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
 * The shell that runs the commands. [Bash], [Cmd], [Pwsh] and [Zsh] are ready to use, and the
 * `komple { }` block of the root project chooses the one of the build.
 *
 * A build brings another shell with a function that gives the process to start. It declares this
 * shell in `buildSrc` or in an included build, since the worker that compiles a library does not
 * see what a script declares.
 *
 * ```kotlin
 * val Dash = CommandInterpreter { parts ->
 *     object : CommandLine {
 *
 *         override val args: Array<String> = arrayOf("dash", "-c", parts.joinToString(" "))
 *
 *         override fun toString(): String = args.contentToString()
 *     }
 * }
 * ```
 */
public fun interface CommandInterpreter : Serializable {

    /**
     * Returns the process that runs a command. [args] are its parts, with the quotes of [quote]
     * already there. Joined by spaces, they are the text of the command.
     */
    public fun createCommandLine(args: Array<String>): CommandLine

    /**
     * Returns [argument] as the shell reads it in one piece, like a path with a space.
     *
     * By default, it adds the quotes of the Unix shells when [argument] needs some.
     */
    public fun quote(argument: String): String = argument.unixQuoted()

    /**
     * Returns [command] as the shell runs it in one piece inside of a chain. What it sets, like a
     * variable, stays there for the rest of the chain.
     *
     * By default, it adds the braces of the Unix shells.
     */
    public fun group(command: String): String = "{ $command; }"
}

///////////////////////////////////////////////////////////////////////////
// Interpreters
///////////////////////////////////////////////////////////////////////////

/**
 * Runs the commands with `bash -c`. It is the default on macOS and Linux.
 */
public val Bash: CommandInterpreter = CommandInterpreter { args ->
    DefaultCommandLine(arrayOf("bash", "-c", args.joinToString(" ")))
}

/**
 * Runs the commands with `cmd /S /C`, the command prompt of Windows. It is the default there.
 */
public val Cmd: CommandInterpreter = object : CommandInterpreter {

    // Without `/S`, `cmd` can drop the first and the last quotes of a text that starts with a path
    override fun createCommandLine(args: Array<String>): CommandLine =
        DefaultCommandLine(arrayOf("cmd", "/S", "/C", "\"${args.joinToString(" ")}\""))

    override fun quote(argument: String): String = argument.cmdQuoted()

    override fun group(command: String): String = "($command)"
}

/**
 * Runs the commands with `pwsh -Command`, which is PowerShell 7. It must be on the machine, since
 * the PowerShell that comes with Windows is an older one, called `powershell`.
 *
 * An executable that is given as a path only runs at the start of a chain.
 */
public val Pwsh: CommandInterpreter = object : CommandInterpreter {

    override fun createCommandLine(args: Array<String>): CommandLine {
        val command = args.joinToString(" ")

        // PowerShell takes a quoted text for a value, unless the call operator precedes it
        val script = if (command.startsWith('\'')) "& $command" else command

        return DefaultCommandLine(arrayOf("pwsh", "-Command", script))
    }

    override fun quote(argument: String): String = argument.powerShellQuoted()

    override fun group(command: String): String = "($command)"
}

/**
 * Runs the commands with `zsh -c`.
 */
public val Zsh: CommandInterpreter = CommandInterpreter { args ->
    DefaultCommandLine(arrayOf("zsh", "-c", args.joinToString(" ")))
}

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

/**
 * Returns the process that runs the command made of [args] in this shell, without any environment.
 *
 * ```kotlin
 * // execOperations is the service of Gradle
 * execOperations.exec { command(Bash("ls", "-l", folder)) }
 * ```
 */
public operator fun CommandInterpreter.invoke(vararg args: Any): CommandLine {
    return Command(*args).interpret(this)
}

/**
 * Returns the process that runs, in this shell, the chain that starts with the command made of
 * [args] and that [block] goes on with.
 *
 * ```kotlin
 * val names = execOperations.execOutput(Bash("cat", file) { pipe("sort") })
 * ```
 */
public inline operator fun CommandInterpreter.invoke(
    vararg args: Any,
    block: CommandBuilder.() -> Unit
): CommandLine {
    return Command(*args, build = block).interpret(this)
}