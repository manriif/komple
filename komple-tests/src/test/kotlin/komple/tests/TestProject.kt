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

import org.gradle.testkit.runner.BuildResult
import org.gradle.testkit.runner.GradleRunner
import java.io.File
import kotlin.test.assertEquals

internal val KompleVersion: String = System.getProperty("komple.version")
internal val OldestGradle: String = System.getProperty("oldest.gradle")
internal val OldestKotlin: String = System.getProperty("oldest.kotlin")
internal val CurrentKotlin: String = System.getProperty("current.kotlin")

private val KompleRepository: String = System.getProperty("komple.repository")

// Outside of the build folders, so that `clean` keeps the downloads of the test builds
private val TestKitDirectory = File("../.gradle/test-kit").canonicalFile

/**
 * Folder of the test builds that keep their tools from one run to the next.
 */
internal val LastingBuildsDirectory = File("../.gradle/test-builds").canonicalFile

/**
 * Gradle build in [directory], which resolves Komple as the build of a user does.
 *
 * @param gradleVersion the version that runs the build, or `null` for the one that runs the tests.
 * @param kotlinVersion the version of the Kotlin plugin that the build can apply.
 * @param usesBuildCache whether the tasks of the build use the build cache. All the test builds
 * share it, so it would hide what a task does. `compile-logic` always uses it, to compile once.
 */
internal class TestProject(
    val directory: File,
    private val gradleVersion: String? = null,
    private val kotlinVersion: String = CurrentKotlin,
    private val usesBuildCache: Boolean = false
) {

    ///////////////////////////////////////////////////////////////////////////
    // Files
    ///////////////////////////////////////////////////////////////////////////

    fun file(path: String): File = directory.resolve(path)

    fun write(
        path: String,
        content: String
    ) {
        file(path)
            .apply { parentFile.mkdirs() }
            .writeText(content.trimIndent())
    }

    /**
     * Copies the files of the folder [name] of the `builds` resources.
     */
    fun copy(name: String, target: String = "") {
        val source = checkNotNull(javaClass.getResource("/builds/$name")).toURI()
        File(source).copyRecursively(file(target), overwrite = true)
    }

    /**
     * Writes the settings of the build, which includes [projects], and brings the custom tools of
     * `compile-logic`.
     */
    fun writeSettings(vararg projects: String) {
        copy("compile-logic", "compile-logic")

        write(
            "settings.gradle.kts",
            settings(
                name = "demo",
                plugins = """
                    includeBuild("compile-logic")

                    plugins {
                        id("org.jetbrains.kotlin.multiplatform") version "$kotlinVersion"
                    }
                """,
                statements = """
                    gradle.lifecycle.beforeProject {
                        tasks.configureEach {
                            outputs.doNotCacheIf("The test looks at it") { ${!usesBuildCache} }
                        }
                    }

                    ${projects.joinToString("\n") { """include(":$it")""" }}
                """
            )
        )

        write("compile-logic/settings.gradle.kts", settings("compile-logic"))
    }

    private fun settings(
        name: String,
        plugins: String = "",
        statements: String = ""
    ): String {
        val repositories = """
            repositories {
                exclusiveContent {
                    forRepository { maven("$KompleRepository") }
                    filter { includeGroupByRegex("io\\.github\\.manriif.*") }
                }

                mavenCentral()
                gradlePluginPortal()
            }
        """

        return """
            pluginManagement {
                $plugins
                $repositories
            }

            dependencyResolutionManagement {
                $repositories

                versionCatalogs {
                    create("kompleLibs") {
                        from("io.github.manriif.komple:komple-catalog:$KompleVersion")
                    }
                }
            }

            rootProject.name = "$name"
            $statements
        """
    }

    ///////////////////////////////////////////////////////////////////////////
    // Builds
    ///////////////////////////////////////////////////////////////////////////

    private fun runner(arguments: Array<out String>): GradleRunner = GradleRunner.create()
        .withProjectDir(directory)
        .withTestKitDir(TestKitDirectory)
        .withArguments("--configuration-cache", "--build-cache", "--stacktrace", *arguments)
        .apply { gradleVersion?.let(::withGradleVersion) }

    @IgnorableReturnValue
    fun build(vararg arguments: String): BuildResult = runner(arguments).build()

    fun buildAndFail(vararg arguments: String): BuildResult = runner(arguments).buildAndFail()

    /**
     * Runs [command] in the project directory and returns its output.
     */
    @IgnorableReturnValue
    fun execute(vararg command: String): String {
        val process = ProcessBuilder(*command)
            .directory(directory)
            .redirectErrorStream(true)
            .start()

        val output = process.inputStream.bufferedReader().use { it.readText() }

        assertEquals(0, process.waitFor(), output)
        return output.trim()
    }
}
