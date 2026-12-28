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
import java.io.File
import java.io.Serializable

private val UnixPlainText = Regex("""[\w@%+:,./-][\w@%+=:,./-]*""")
private val CmdPlainText = Regex("""[\w@+:./\\-]+""")

/**
 * Argument of a command.
 */
internal sealed interface Argument : Serializable {

    /**
     * [text] that the interpreter reads as a part of the command, like `&&` or several options.
     */
    data class Raw(val text: String) : Argument

    /**
     * [text] that the executable receives as a single argument.
     */
    data class Literal(val text: String) : Argument

    /**
     * Chain made of [arguments], which stays in one piece inside another one.
     */
    data class Group(val arguments: List<Argument>) : Argument
}

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

/**
 * Returns `this` as an [Argument]. A path is an [Argument.Literal], since it can hold spaces.
 */
internal fun Any.toArgument(): Argument = when (this) {
    is Argument -> this
    is File -> Argument.Literal(path)
    is FileSystemLocation -> Argument.Literal(asFile.path)
    else -> Argument.Raw(toString())
}

/**
 * Returns the text of `this` [Argument] for [interpreter].
 */
internal fun Argument.interpret(interpreter: CommandInterpreter): String = when (this) {
    is Raw -> text
    is Literal -> interpreter.quote(text)
    is Group -> interpreter.group(arguments.joinToString(" ") { it.interpret(interpreter) })
}

///////////////////////////////////////////////////////////////////////////
// Quotes
///////////////////////////////////////////////////////////////////////////

/**
 * Returns `this` text for a Unix shell, in single quotes when it needs some.
 */
internal fun String.unixQuoted(): String =
    if (matches(UnixPlainText)) this else "'${replace("'", "'\\''")}'"

/**
 * Returns `this` text for the command interpreter of Windows, in double quotes when it needs some.
 */
internal fun String.cmdQuoted(): String =
    if (matches(CmdPlainText)) this else "\"${replace("\"", "\\\"")}\""

/**
 * Returns `this` text for PowerShell, in single quotes.
 */
internal fun String.powerShellQuoted(): String = "'${replace("'", "''")}'"
