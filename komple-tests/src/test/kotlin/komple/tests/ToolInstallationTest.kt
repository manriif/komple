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

import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.condition.DisabledOnOs
import org.junit.jupiter.api.condition.OS
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Installs the tools that the other tests leave out, since they take minutes and gigabytes.
 */
@Tag("installation")
class ToolInstallationTest {

    /**
     * Runs [command] in an environment with [tool], and returns what it prints.
     *
     * @param folder the folder of the build, which keeps the tool from one run to the next.
     * @param komple the rest of the `komple` block.
     */
    private fun run(
        tool: String,
        command: String,
        folder: String = "$tool build",
        komple: String = "",
        otherTool: String = tool
    ): String {
        val project = TestProject(LastingBuildsDirectory.resolve(folder))

        val toolPlugins = setOf(tool, otherTool)
            .joinToString("\n") { "alias(kompleLibs.plugins.tool.$it)" }

        project.writeSettings("library")

        project.write(
            "build.gradle.kts",
            """
            import komple.exec.addEnvironments

            plugins {
                alias(kompleLibs.plugins.komple)
                $toolPlugins
            }

            komple {
                $komple

                execEnvironments {
                    register("tested") {
                        addEnvironments(tools.$tool)
                    }
                }
            }
            """
        )

        project.write(
            "library/build.gradle.kts",
            """
            import komple.exec.KompleExecTask
            import komple.exec.executeWithOutput

            plugins {
                alias(kompleLibs.plugins.komple)
            }

            @DisableCachingByDefault
            abstract class RunTask : KompleExecTask() {

                @get:OutputFile
                abstract val output: RegularFileProperty

                @TaskAction
                fun run() {
                    val text = newCommandExecutor().executeWithOutput("$command")
                    output.get().asFile.writeText(text)
                }
            }

            tasks.register<RunTask>("run") {
                execEnvironment = komple.execEnvironments.tested
                output = layout.buildDirectory.file("output.txt")
                outputs.upToDateWhen { false }
            }
            """
        )

        // The environment brings the installation of the tool
        project.build(":library:run")

        return project.file("library/build/output.txt").readText()
    }

    @Test
    fun cmakeRuns() {
        assertContains(run("cmake", "cmake --version"), "cmake version")
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    fun wabtRuns() {
        // Its build refuses a path with a space
        val output = run(
            tool = "wabt",
            command = "wat2wasm --version",
            folder = "wabt",
            otherTool = "cmake",
            komple = "tools { wabt dependsOn cmake }"
        )

        assertTrue(output.startsWith("1."), output)
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    fun gnuSedRuns() {
        assertContains(run("gnuSed", "sed --version"), "GNU sed")
    }

    /**
     * Returns the files of [directory], with the time of their last change.
     */
    private fun filesOf(directory: File): Map<File, Long> = directory.walk()
        .filter(File::isFile)
        .associateWith(File::lastModified)

    @Test
    fun emscriptenCompiles() {
        assertContains(run("emscripten", "emcc --version"), "emcc")

        val project = LastingBuildsDirectory.resolve("emscripten build")
        val files = filesOf(project.resolve(".komple/installs/emscripten"))

        project.resolve("library/demo.c").writeText("int main(void) { return 0; }")
        val output = run("emscripten", "emcc demo.c -o demo.js 2>&1")

        // The libraries of the SDK are there, and a compilation changes nothing in its folder
        assertFalse("generating system library" in output, output)

        val newFiles = filesOf(project.resolve(".komple/installs/emscripten"))
        assertEquals(emptySet(), newFiles.entries - files.entries)
    }

    @Test
    @DisabledOnOs(value = [OS.LINUX, OS.WINDOWS], architectures = ["aarch64"])
    fun androidNdkCompiles() {
        val project = TestProject(LastingBuildsDirectory.resolve("androidNdk build"))

        // The tracker of Komple keeps the libraries of the last run otherwise
        project.file("library/build").deleteRecursively()
        project.copy("native", "native")

        project.writeNativeBuild(
            tool = "androidNdk",
            type = "CppProject",
            project = """
                headerFile = file("native/demo.h")
                sourceFiles.from(file("native/counter.c"))
                cppSourceFiles.from(file("native/greeter.cpp"))
                cppStandard = CppStandard.Cpp20
            """,
            library = """
                import komple.platform.Platform
                import komple.project.c.CLibraryType

                plugins {
                    alias(kompleLibs.plugins.komple)
                }

                val libraries = Platform.run {
                    listOf(androidArm32, androidArm64, androidX64, androidX86)
                }.map { komple.projects.demo.createLibrary(CLibraryType.Static, it) }

                tasks.register<Copy>("collectLibraries") {
                    libraries.forEach { library ->
                        from(library.libraryFile) {
                            into(library.compilation.platform.map { it.name })
                        }
                    }

                    into(layout.buildDirectory.dir("collected"))
                }
            """
        )

        project.build(":library:collectLibraries")

        val libraries = project.file("library/build/collected").walk().filter(File::isFile).toList()

        assertEquals(4, libraries.size)

        libraries.forEach { library ->
            val content = library.readBytes().toString(Charsets.ISO_8859_1)

            assertContains(content, "demo_count")
            assertContains(content, "demo_greet")
        }
    }
}
