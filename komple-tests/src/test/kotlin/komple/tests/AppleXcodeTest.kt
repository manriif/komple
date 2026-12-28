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
package komple.tests

import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.condition.EnabledOnOs
import org.junit.jupiter.api.condition.OS
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/**
 * Compiles C and C++ projects with Xcode, in a folder with a space in its name.
 */
@EnabledOnOs(OS.MAC)
class AppleXcodeTest {

    private lateinit var project: TestProject

    private val staticLibrary: String
        get() = "library/build/collected/$MacosHostName/libdemo.a"

    private val sharedLibrary: String
        get() = "library/build/collected/$MacosHostName/libdemo.dylib"

    @BeforeTest
    fun createProject(@TempDir directory: File) {
        project = TestProject(directory.resolve("my project"))
    }

    private fun writeBuild(
        configuration: String,
        type: String = "CProject"
    ) = project.writeNativeBuild(
        tool = "appleXcode",
        type = type,
        komple = """appleXcode { compilationParams { versionMinMacos = "13.0" } }""",
        project = configuration,
        library = collectLibrariesScript(MacosHostTarget)
    )

    /**
     * Compiles the C program [source] with [library] and returns what it prints.
     */
    private fun runProgram(source: String, vararg library: String): String {
        project.execute("clang", source, "-Inative", *library, "-o", "program")
        return project.execute(project.file("program").path)
    }

    private val linkShared = arrayOf(
        "-L", "library/build/collected/$MacosHostName",
        "-ldemo",
        "-Wl,-rpath,library/build/collected/$MacosHostName"
    )

    ///////////////////////////////////////////////////////////////////////////
    // Libraries
    ///////////////////////////////////////////////////////////////////////////

    @Test
    fun cLibrariesRunFromC() {
        project.copy("native", "native")

        writeBuild(
            """
            headerFile = file("native/demo.h")
            sourceFiles.from(file("native/counter.c"))
            includeDirectories.from(file("native"))
            """
        )

        project.build(":library:collectLibraries")

        assertEquals("42", runProgram("native/count.c", staticLibrary))
        project.file(staticLibrary).delete()
        assertEquals("42", runProgram("native/count.c", *linkShared))
    }

    @Test
    fun cppLibrariesRunFromC() {
        project.copy("native", "native")

        writeBuild(
            type = "CppProject",
            configuration = """
                headerFile = file("native/demo.h")
                sourceFiles.from(file("native/counter.c"))
                cppSourceFiles.from(file("native/greeter.cpp"))
                includeDirectories.from(file("native"))
                optimization = COptimization.Level2
                cppStandard = CppStandard.Cpp20
            """
        )

        project.build(":library:collectLibraries")

        // The static library leaves the C++ standard library to the final link
        assertEquals("Hello Komple 6", runProgram("native/main.c", staticLibrary, "-lc++"))
        project.file(staticLibrary).delete()
        assertEquals("Hello Komple 6", runProgram("native/main.c", *linkShared))
    }

    @Test
    fun sharedLibraryRunsOnTheMinimumVersion() {
        project.copy("native", "native")

        writeBuild(
            """
            headerFile = file("native/demo.h")
            sourceFiles.from(file("native/counter.c"))
            """
        )

        project.build(":library:collectLibraries")

        assertContains(project.execute("vtool", "-show-build", sharedLibrary), "minos 13.0")
        assertContains(project.execute("otool", "-D", sharedLibrary), "@rpath/libdemo.dylib")
    }

    @Test
    fun staticLibraryIsTheSameAtEachCompilation() {
        project.copy("native", "native")

        writeBuild(
            """
            headerFile = file("native/demo.h")
            sourceFiles.from(file("native/counter.c"))
            """
        )

        project.build(":library:collectLibraries")

        val firstLibrary = project.file(staticLibrary).readBytes()

        // An archive holds the times in seconds, and both builds can run in the same one
        Thread.sleep(1_000)

        project.file("library/build").deleteRecursively()
        project.build(":library:collectLibraries")

        assertContentEquals(firstLibrary, project.file(staticLibrary).readBytes())
    }

    ///////////////////////////////////////////////////////////////////////////
    // Sources and options
    ///////////////////////////////////////////////////////////////////////////

    @Test
    fun sourcesOfTheSameNameAreAllInTheLibrary() {
        project.write("src/one/util.c", "int one(void) { return 1; }")
        project.write("src/two/util.c", "int two(void) { return 2; }")
        project.write("src/demo.h", "")

        writeBuild(
            """
            headerFile = file("src/demo.h")
            sourceFiles.from(file("src/one/util.c"), file("src/two/util.c"))
            """
        )

        project.build(":library:collectLibraries")

        val symbols = project.execute("nm", staticLibrary)

        assertContains(symbols, "T _one")
        assertContains(symbols, "T _two")
    }

    @Test
    fun deletedSourceFailsTheBuild() {
        project.write("src/one.c", "int one(void) { return 1; }")
        project.write("src/two.c", "int two(void) { return 2; }")
        project.write("src/demo.h", "")

        writeBuild(
            """
            headerFile = file("src/demo.h")
            sourceFiles.from(file("src/one.c"), file("src/two.c"))
            """
        )

        project.build(":library:collectLibraries")
        project.file("src/two.c").delete()

        assertContains(project.buildAndFail(":library:collectLibraries").output, "src/two.c")
    }

    @Test
    fun sharedLibraryTakesTheLinkerOptions() {
        project.write("src/demo.h", "const char* version(void);")

        project.write(
            "src/demo.c",
            """
            #include <zlib.h>

            const char* version(void) { return zlibVersion(); }
            """
        )

        writeBuild(
            """
            headerFile = file("src/demo.h")
            sourceFiles.from(file("src/demo.c"))
            linkerOptions.add("-lz")
            """
        )

        project.build(":library:collectLibraries")

        assertContains(project.execute("otool", "-L", sharedLibrary), "libz")
    }

    @Test
    fun definitionsKeepTheirQuotesAndSpaces() {
        project.write("native/demo.h", "const char* text(void);")
        project.write("native/demo.c", "const char* text(void) { return DEMO_TEXT; }")

        project.write(
            "native/print.c",
            """
            #include <stdio.h>
            #include "demo.h"

            int main(void) { puts(text()); }
            """
        )

        writeBuild(
            """
            headerFile = file("native/demo.h")
            sourceFiles.from(file("native/demo.c"))
            definitions.put("DEMO_TEXT", "\"It's  Komple\"")
            """
        )

        project.build(":library:collectLibraries")

        assertEquals("It's  Komple", runProgram("native/print.c", staticLibrary))
    }

    @Test
    fun similarDefinitionsCompileAgain() {
        project.write("src/demo.h", "int answer(void);")
        project.write("src/demo.c", "int answer(void) { return 1; }")

        // Written one after the other, both give the same text
        listOf(""""A1" to "1"""", """"A" to "11"""").forEach { definition ->
            writeBuild(
                """
                headerFile = file("src/demo.h")
                sourceFiles.from(file("src/demo.c"))
                definitions = mapOf($definition)
                """
            )

            val result = project.build(":library:collectLibraries")
            val targetName = MacosHostTarget.replaceFirstChar(Char::uppercaseChar)
            val task = result.task(":library:demoGenerateStaticLibrary$targetName")

            assertEquals(TaskOutcome.SUCCESS, task?.outcome)
            assertFalse("Reusing previously compiled libraries" in result.output)
        }
    }
}
