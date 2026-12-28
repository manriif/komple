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

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFalse

/**
 * Compiles a C++ project for Linux and Windows with Zig, from any system, in a folder with a space
 * in its name.
 */
class ZigTest {

    @Test
    fun crossCompiledLibrariesExportTheirFunctions() {
        val project = TestProject(LastingBuildsDirectory.resolve("zig build"))

        // The tracker of Komple keeps the libraries of the last run otherwise
        project.file("library/build").deleteRecursively()
        project.copy("native", "native")

        project.writeNativeBuild(
            tool = "zig",
            type = "CppProject",
            project = """
                headerFile = file("native/demo.h")
                sourceFiles.from(file("native/counter.c"))
                cppSourceFiles.from(file("native/greeter.cpp"))
                includeDirectories.from(file("native"))
                cppStandard = CppStandard.Cpp20
            """,
            library = collectLibrariesScript("linuxX64", "mingwX64")
        )

        project.build(":library:collectLibraries")

        listOf("libdemo.a", "libdemo.so").forEach { name ->
            val library = project.readLibrary("linux_x86_64/$name")

            assertContains(library, "demo_count")
            assertContains(library, "demo_greet")

            // Without an optimization level, Zig would add a sanitizer that nothing links
            assertFalse("__ubsan_handle" in library)

            // Zig puts its own C++ standard library into a shared library
            assertFalse("libc++.so" in library)
            assertFalse("libstdc++.so" in library)
        }

        listOf("libdemo.a", "demo.dll").forEach { name ->
            val library = project.readLibrary("windows_x86_64/$name")

            assertContains(library, "demo_count")
            assertContains(library, "demo_greet")

            // The path of a temporary file of Zig, which holds the name of the user
            assertFalse("-counter.obj" in library)
        }
    }

    /**
     * Returns the content of the library at [path] as a text, to look for its names on any system.
     */
    private fun TestProject.readLibrary(path: String): String =
        file("library/build/collected/$path").readBytes().toString(Charsets.ISO_8859_1)
}
