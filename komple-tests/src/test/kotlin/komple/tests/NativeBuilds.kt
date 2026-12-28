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

/**
 * Name of the macOS host, as a Kotlin Multiplatform target and as a `Platform` of Komple.
 */
internal val MacosHostTarget = when (System.getProperty("os.arch")) {
    "aarch64" -> "macosArm64"
    else -> "macosX64"
}

/**
 * Name of the macOS host, as the folder of its libraries.
 */
internal val MacosHostName = when (MacosHostTarget) {
    "macosArm64" -> "macos_aarch64"
    else -> "macos_x86_64"
}

/**
 * Writes a build that declares the project `demo` of [type], such as `CProject`, for [tool].
 *
 * @param project the content of the block that declares the project.
 * @param library the script of the module `library`.
 * @param komple the rest of the `komple` block.
 */
internal fun TestProject.writeNativeBuild(
    tool: String,
    type: String,
    project: String,
    library: String,
    komple: String = ""
) {
    writeSettings("library")

    write(
        "build.gradle.kts",
        """
        import komple.project.c.*
        ${if (type == "CppProject") "import komple.project.cpp.*" else ""}

        plugins {
            alias(kompleLibs.plugins.komple)
            alias(kompleLibs.plugins.tool.$tool)
            id("org.jetbrains.kotlin.multiplatform") apply false
        }

        komple {
            $komple

            projects {
                register<$type>("demo") {
                    $project
                }
            }
        }
        """
    )

    write("library/build.gradle.kts", library)
}

/**
 * Returns a script whose task `collectLibraries` copies the libraries of [platforms], shared and
 * static, into `build/collected`, in a folder per platform.
 */
internal fun collectLibrariesScript(vararg platforms: String): String = """
    import komple.platform.Platform
    import komple.project.c.CLibraryType

    plugins {
        alias(kompleLibs.plugins.komple)
    }

    val libraries = listOf(${platforms.joinToString { "Platform.$it" }}).flatMap { platform ->
        CLibraryType.entries.map { komple.projects.demo.createLibrary(it, platform) }
    }

    tasks.register<Copy>("collectLibraries") {
        libraries.forEach { library ->
            from(library.libraryFile) {
                into(library.compilation.platform.map { it.name })
            }
        }

        into(layout.buildDirectory.dir("collected"))
    }
"""
