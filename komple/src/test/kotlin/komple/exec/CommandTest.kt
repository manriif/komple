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

import java.io.File
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class CommandTest {

    private val archive = File("it's here.zip")

    /**
     * Returns the text that the interpreter gets for `this` command.
     */
    private fun Command.textFor(interpreter: CommandInterpreter): String =
        interpret(interpreter).args.last()

    /**
     * Returns what `this` command prints in the default shell of the machine.
     */
    private fun Command.run(): String {
        val shell = if (File.separatorChar == '\\') Cmd else Bash

        return ProcessBuilder(*interpret(shell).args)
            .start()
            .inputStream
            .bufferedReader()
            .use { it.readText().trim() }
    }

    @Test
    fun interpretersReceiveTheCommandAsOneText() {
        val command = Command("make", "-j4") {
            then("make", "install")
            otherwise("echo", "failed")
        }

        val text = "make -j4 && make install || echo failed"

        assertContentEquals(arrayOf("bash", "-c", text), command.interpret(Bash).args)
        assertContentEquals(arrayOf("zsh", "-c", text), command.interpret(Zsh).args)
        assertContentEquals(arrayOf("cmd", "/S", "/C", "\"$text\""), command.interpret(Cmd).args)
        assertContentEquals(arrayOf("pwsh", "-Command", text), command.interpret(Pwsh).args)
    }

    @Test
    fun textIsShellCode() {
        val command = Command("find . -exec touch {} +", "2>/dev/null")

        assertEquals("find . -exec touch {} + 2>/dev/null", command.textFor(Bash))
        assertEquals("\"find . -exec touch {} + 2>/dev/null\"", command.textFor(Cmd))
    }

    @Test
    fun pipeAllReadsTheErrors() {
        val command = Command("cd", "missing-folder") { pipeAll("sort") }
        assertNotEquals("", command.run())
    }

    @Test
    fun chainStaysInOnePiece() {
        val chain = Command("echo", "failed") { then("exit", "1") }
        val command = Command("make") { otherwise(chain) }

        assertEquals("make || { echo failed && exit 1; }", command.textFor(Bash))
        assertEquals("\"make || (echo failed && exit 1)\"", command.textFor(Cmd))
        assertEquals("make && echo failed && exit 1", Command("make") { then(chain) }.textFor(Bash))
    }

    @Test
    fun failureStopsTheWholeChainBehindIt() {
        val chain = Command("cd", "missing-folder") { otherwise("echo", "not reached") }
        val command = Command("cd", "missing-folder") { then(chain) }

        assertEquals("", command.run())
    }

    @Test
    fun fileIsASingleArgument() {
        val command = Command("unzip", archive)

        assertEquals("""unzip 'it'\''s here.zip'""", command.textFor(Bash))
        assertEquals("unzip 'it''s here.zip'", command.textFor(Pwsh))
    }

    @Test
    fun windowsReadsDoubleQuotes() {
        assertEquals(""""C:\my files\a.zip"""", Cmd.quote("""C:\my files\a.zip"""))
        assertEquals("""C:\files\a.zip""", Cmd.quote("""C:\files\a.zip"""))
        assertEquals(""""-DNAME=\"a b\""""", Cmd.quote("""-DNAME="a b""""))
    }

    @Test
    fun ordinaryPathHasNoQuotes() {
        assertEquals("/usr/local/lib-1.0", Bash.quote("/usr/local/lib-1.0"))
    }

    @Test
    fun powerShellCallsAQuotedExecutable() {
        val command = Command(File("my clang"), "-c")
        assertEquals("& 'my clang' -c", command.textFor(Pwsh))
    }

    @Test
    fun fileStaysASingleArgumentInAnotherCommand() {
        val command = Command("cd", File("my files")).toBuilder()
            .then(Command("unzip", archive))
            .build()

        assertEquals("""cd 'my files' && unzip 'it'\''s here.zip'""", command.textFor(Bash))
    }
}
