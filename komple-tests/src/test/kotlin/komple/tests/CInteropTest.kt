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
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

/**
 * Binds C and C++ projects to Kotlin/Native, in a folder with a space in its name.
 */
@EnabledOnOs(OS.MAC)
class CInteropTest {

    private val targetName = MacosHostTarget.replaceFirstChar(Char::uppercaseChar)

    /**
     * Writes a build whose headers and sources are in different folders.
     */
    private fun createProject(
        directory: File,
        configuration: String = """packageName = "demo"""",
        type: String = "CProject",
        libraryType: String = "Static",
        usesBuildCache: Boolean = false
    ): TestProject {
        val project = TestProject(
            directory = directory.resolve("my project"),
            usesBuildCache = usesBuildCache
        )

        project.write("include/demo.h", "int answer(void);")
        project.write("src/demo.c", "int answer(void) { return 42; }")

        project.writeNativeBuild(
            tool = "appleXcode",
            type = type,
            project = """
                headerFile = file("include/demo.h")
                sourceFiles.from(file("src/demo.c"))
                includeDirectories.from(file("include"))
                $configuration
            """,
            library = """
                import komple.gradle.kmp.GenerateCInteropDefTask
                import komple.project.c.CLibraryType

                plugins {
                    id("org.jetbrains.kotlin.multiplatform")
                    alias(kompleLibs.plugins.komple)
                }

                kotlin {
                    komple.projects.demo.createLibrary(
                        CLibraryType.$libraryType,
                        $MacosHostTarget { binaries.executable() }
                    )
                }

                tasks.register<Copy>("collectDefinitions") {
                    from(tasks.withType<GenerateCInteropDefTask>())
                    into(layout.buildDirectory.dir("collected"))
                }
            """
        )

        return project
    }

    /**
     * Generates the definition file of `this` build and returns its values, by name.
     */
    private fun TestProject.generateDefinition(): Map<String, String> {
        build(":library:collectDefinitions")

        return file("library/build/collected")
            .walk()
            .single { it.extension == "def" }
            .readLines()
            .associate { it.substringBefore(" = ") to it.substringAfter(" = ") }
    }

    /**
     * Returns what a program of `this` build prints, when it prints [value].
     */
    private fun TestProject.runProgram(value: String = "demo.answer()"): String {
        write(
            "library/src/${MacosHostTarget}Main/kotlin/Main.kt",
            """
            import kotlinx.cinterop.ExperimentalForeignApi
            import kotlinx.cinterop.toKString

            @OptIn(ExperimentalForeignApi::class)
            fun main() = print($value)
            """
        )

        build(":library:linkDebugExecutable$targetName")

        val program = "library/build/bin/$MacosHostTarget/debugExecutable/library.kexe"
        val sharedLibraries = "library/build/generated/komple/projects/demo/libraries/shared"

        return execute(
            "env",
            "DYLD_LIBRARY_PATH=${file(sharedLibraries).resolve(MacosHostName)}",
            file(program).path
        )
    }

    @Test
    fun programCallsAStaticLibrary(@TempDir directory: File) {
        assertEquals("42", createProject(directory).runProgram())
    }

    @Test
    fun programCallsASharedLibrary(@TempDir directory: File) {
        assertEquals("42", createProject(directory, libraryType = "Shared").runProgram())
    }

    /**
     * The header is below an include directory, and reads a definition with quotes and a space.
     */
    @Test
    fun bindingsReadTheHeaderAsTheSourcesDo(@TempDir directory: File) {
        val project = createProject(
            directory = directory,
            configuration = """
                packageName = "demo"
                headerFile = file("include/api/name.h")
                headerFilters.from(file("include/demo.h"))
                definitions.put("NAME", "\"my demo\"")
            """
        )

        project.write(
            "include/api/name.h",
            """
            #include <demo.h>
            static const char* name(void) { return NAME; }
            """
        )

        val output = project.runProgram("demo.name()?.toKString() + ' ' + demo.answer()")

        assertEquals("my demo 42", output)
    }

    @Test
    fun newLibraryReachesTheInterop(@TempDir directory: File) {
        val project = createProject(directory)
        val task = ":library:cinteropDemo$targetName"

        assertEquals(TaskOutcome.SUCCESS, project.build(task).task(task)?.outcome)
        assertEquals(TaskOutcome.UP_TO_DATE, project.build(task).task(task)?.outcome)

        project.write("src/demo.c", "int answer(void) { return 43; }")

        assertEquals(TaskOutcome.SUCCESS, project.build(task).task(task)?.outcome)
    }

    @Test
    fun definitionFileNamesTheLibraryOfItsOwnFolder(@TempDir directory: File) {
        listOf("one", "two").forEach { name ->
            val project = createProject(directory.resolve(name), usesBuildCache = true)
            val definition = project.generateDefinition()

            assertContains(
                definition.getValue("libraryPaths"),
                "${directory.resolve(name).canonicalPath}/my project/library/build/"
            )
        }
    }

    @Test
    fun definitionFileHoldsTheFolderOfASeparateHeader(@TempDir directory: File) {
        val project = createProject(
            directory = directory,
            configuration = """
                packageName = "demo"
                headerFile = file("api/name.h")
            """
        )

        project.write("api/name.h", "int answer(void);")

        val definition = project.generateDefinition()

        assertEquals("name.h", definition["headers"])
        assertEquals("\"-I${project.file("api").canonicalPath}\"", definition["compilerOpts"])
    }

    @Test
    fun definitionFileHasNoCppStandard(@TempDir directory: File) {
        val project = createProject(
            directory = directory,
            type = "CppProject",
            configuration = """
                packageName = "demo"
                optimization = COptimization.Level2
                cppStandard = CppStandard.Cpp20
            """
        )

        assertEquals("-O2", project.generateDefinition()["compilerOpts"])
    }

    @Test
    fun missingPackageNameFailsTheGeneration(@TempDir directory: File) {
        val project = createProject(directory, configuration = "")

        project.build(":library:demoGenerateStaticLibrary$targetName")

        val failure = project.buildAndFail(":library:collectDefinitions")

        assertContains(failure.output, "property 'packageName'")
    }
}
