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
 * Adds commands to a chain. It is the receiver of the block of `Command(…) { }`.
 *
 * Each function writes an operator of the shell, then a command. Only [append] writes no operator.
 *
 * ```kotlin
 * // cat names.txt | sort && echo done || echo failed
 * Command("cat", "names.txt") {
 *     pipe("sort")
 *     then("echo", "done")
 *     otherwise("echo", "failed")
 * }
 * ```
 *
 * `bash` and `zsh` run the chain from left to right, while `cmd` takes `&&` before `||`. A pipe
 * only reads the command right before it, not the whole chain, and hides its failure.
 *
 * [Command] tells how the shell reads the arguments.
 */
public interface CommandBuilder {

    /**
     * Adds [args] to the last command, without any operator.
     */
    @IgnorableReturnValue
    public fun append(vararg args: Any): CommandBuilder

    /**
     * Adds [args] to the last command, without any operator.
     */
    @IgnorableReturnValue
    public fun append(args: Iterable<Any>): CommandBuilder

    /**
     * Adds the arguments of [command] to the last command, without any operator. After `env A=1`,
     * the command `make` gives `env A=1 make`.
     */
    @IgnorableReturnValue
    public fun append(command: Command): CommandBuilder

    /**
     * Adds `|`, then the command made of [args], which reads the output of the command before it.
     *
     * A failure of the command before it does not stop the chain, since the shell only keeps the
     * result of the last command of a pipe.
     */
    @IgnorableReturnValue
    public fun pipe(vararg args: Any): CommandBuilder

    /**
     * Adds `|`, then the command made of [args], which reads the output of the command before it.
     *
     * A failure of the command before it does not stop the chain, since the shell only keeps the
     * result of the last command of a pipe.
     */
    @IgnorableReturnValue
    public fun pipe(args: Iterable<Any>): CommandBuilder

    /**
     * Adds `|`, then [command], which reads the output of the command before it. A chain stays in
     * one piece.
     *
     * A failure of the command before it does not stop the chain, since the shell only keeps the
     * result of the last command of a pipe.
     */
    @IgnorableReturnValue
    public fun pipe(command: Command): CommandBuilder

    /**
     * Adds `2>&1 |`, then the command made of [args], which reads the output and the errors of the
     * command before it.
     *
     * A failure of the command before it does not stop the chain, since the shell only keeps the
     * result of the last command of a pipe.
     */
    @IgnorableReturnValue
    public fun pipeAll(vararg args: Any): CommandBuilder

    /**
     * Adds `2>&1 |`, then the command made of [args], which reads the output and the errors of the
     * command before it.
     *
     * A failure of the command before it does not stop the chain, since the shell only keeps the
     * result of the last command of a pipe.
     */
    @IgnorableReturnValue
    public fun pipeAll(args: Iterable<Any>): CommandBuilder

    /**
     * Adds `2>&1 |`, then [command], which reads the output and the errors of the command before
     * it. A chain stays in one piece.
     *
     * A failure of the command before it does not stop the chain, since the shell only keeps the
     * result of the last command of a pipe.
     */
    @IgnorableReturnValue
    public fun pipeAll(command: Command): CommandBuilder

    /**
     * Adds `&&`, then the command made of [args], which only runs when what comes before succeeds.
     */
    @IgnorableReturnValue
    public fun then(vararg args: Any): CommandBuilder

    /**
     * Adds `&&`, then the command made of [args], which only runs when what comes before succeeds.
     */
    @IgnorableReturnValue
    public fun then(args: Iterable<Any>): CommandBuilder

    /**
     * Adds `&&`, then [command], which only runs when what comes before succeeds. A chain stays in
     * one piece.
     */
    @IgnorableReturnValue
    public fun then(command: Command): CommandBuilder

    /**
     * Adds `||`, then the command made of [args], which only runs when what comes before fails.
     */
    @IgnorableReturnValue
    public fun otherwise(vararg args: Any): CommandBuilder

    /**
     * Adds `||`, then the command made of [args], which only runs when what comes before fails.
     */
    @IgnorableReturnValue
    public fun otherwise(args: Iterable<Any>): CommandBuilder

    /**
     * Adds `||`, then [command], which only runs when what comes before fails. A chain stays in one
     * piece.
     */
    @IgnorableReturnValue
    public fun otherwise(command: Command): CommandBuilder

    /**
     * Returns the chain. What the builder adds afterwards does not change it.
     */
    public fun build(): Command
}

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

/**
 * Returns a builder that starts with the command made of [args], with the executable first. It
 * serves where the block of `Command(…) { }` does not fit.
 *
 * @throws IllegalStateException if [args] is empty
 */
public fun CommandBuilder(vararg args: Any): CommandBuilder {
    check(args.isNotEmpty()) {
        "At least one argument is expected for a command"
    }

    return ShellCommandBuilder(args.asIterable())
}