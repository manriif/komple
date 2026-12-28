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

/**
 * Implementation of [CommandBuilder].
 */
internal class ShellCommandBuilder(arguments: Iterable<Any>) : CommandBuilder {

    private val command = arguments.mapTo(mutableListOf(), Any::toArgument)

    ///////////////////////////////////////////////////////////////////////////
    // Insertions
    ///////////////////////////////////////////////////////////////////////////

    private fun insert(
        operator: String?,
        args: Iterable<Any>
    ): CommandBuilder = apply {
        operator?.let { command.add(Argument.Raw(it)) }
        args.mapTo(command, Any::toArgument)
    }

    private fun insert(
        operator: String?,
        args: Array<out Any>
    ): CommandBuilder = insert(operator, args.asIterable())

    /**
     * Returns `this` chain as it goes behind [operator]. The shell reads `a && b || c` as
     * `(a && b) || c`, so a chain whose operators would mix with this one becomes a group.
     */
    private fun List<Argument>.behind(operator: String?): List<Argument> {
        val mixedOperators = when (operator) {
            null -> emptyList()
            AND -> listOf(OR)
            else -> listOf(AND, OR)
        }

        return if (mixedOperators.any { Argument.Raw(it) in this }) {
            listOf(Argument.Group(this))
        } else {
            this
        }
    }

    private fun insert(
        operator: String?,
        command: Command
    ): CommandBuilder {
        val args = when (command) {
            is ShellCommand -> command.args
            else -> command.interpret(ForwardInterpreter).args.map(Any::toArgument)
        }

        return insert(operator, args.behind(operator))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Operations
    ///////////////////////////////////////////////////////////////////////////

    override fun append(vararg args: Any): CommandBuilder = insert(null, args)

    override fun append(args: Iterable<Any>): CommandBuilder = insert(null, args)

    override fun append(command: Command): CommandBuilder = insert(null, command)

    override fun pipe(vararg args: Any): CommandBuilder = insert(PIPE, args)

    override fun pipe(args: Iterable<Any>): CommandBuilder = insert(PIPE, args)

    override fun pipe(command: Command): CommandBuilder = insert(PIPE, command)

    override fun pipeAll(vararg args: Any): CommandBuilder = insert(PIPE_ALL, args)

    override fun pipeAll(args: Iterable<Any>): CommandBuilder = insert(PIPE_ALL, args)

    override fun pipeAll(command: Command): CommandBuilder = insert(PIPE_ALL, command)

    override fun then(vararg args: Any): CommandBuilder = insert(AND, args)

    override fun then(args: Iterable<Any>): CommandBuilder = insert(AND, args)

    override fun then(command: Command): CommandBuilder = insert(AND, command)

    override fun otherwise(vararg args: Any): CommandBuilder = insert(OR, args)

    override fun otherwise(args: Iterable<Any>): CommandBuilder = insert(OR, args)

    override fun otherwise(command: Command): CommandBuilder = insert(OR, command)

    ///////////////////////////////////////////////////////////////////////////
    // Command
    ///////////////////////////////////////////////////////////////////////////

    override fun build(): Command = ShellCommand(command.toList())

    /**
     * Implementation of [Command] which is serializable.
     */
    private data class ShellCommand(val args: List<Argument>) : Command {

        override fun interpret(interpreter: CommandInterpreter): CommandLine {
            val arguments = args.map { it.interpret(interpreter) }
            return interpreter.createCommandLine(arguments.toTypedArray())
        }

        override fun toBuilder(): CommandBuilder = ShellCommandBuilder(args)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Interpreter
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Interpreter not altering command.
     */
    private object ForwardInterpreter : CommandInterpreter {

        @Suppress("unused")
        private fun readResolve(): Any = ForwardInterpreter

        override fun createCommandLine(args: Array<String>): CommandLine {
            return DefaultCommandLine(args)
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    private companion object {

        const val PIPE = "|"
        const val PIPE_ALL = "2>&1 |" // The `bash` of macOS, 3.2, has no `|&`
        const val AND = "&&"
        const val OR = "||"
    }
}