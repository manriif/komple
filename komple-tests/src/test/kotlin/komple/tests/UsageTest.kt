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
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Runs a build that uses every part of Komple with the names of the release 0.0.10.
 *
 * Such a build must work with any later release. Do not change its scripts to make a test pass,
 * unless the migration guide tells the users to do the same.
 */
abstract class UsageTest(
    private val gradleVersion: String?,
    private val kotlinVersion: String,
    private val gradleProperty: String = ""
) {

    private lateinit var project: TestProject
    private val server = TestServer()

    @BeforeTest
    fun createProject(@TempDir directory: File) {
        val archive = zipOf("demo-1.0", demoFiles())
        server.files["demo-1.0.zip"] = archive

        project = TestProject(directory, gradleVersion, kotlinVersion)
        project.copy("usage")
        project.writeSettings("library", "kotlin-library")

        project.write(
            "gradle.properties",
            """
            org.gradle.jvmargs=-Xmx2g
            $gradleProperty
            demo.server=${server.url}
            demo.checksum=${archive.sha256()}
            """
        )
    }

    @AfterTest
    fun closeServer() {
        server.close()
    }

    @Test
    fun tasksKeepTheirNames() {
        val output = project.build("tasks", "--all").output

        val tasks = output.lines()
            .map { it.substringBefore(" - ") }
            .toSet()

        // Without an installation of its own, a tool installs with its last task
        val expectedTasks = listOf(
            "androidNdkDownload", "androidNdkExtract", "androidNdkIntegrity",
            "cmakeDownload", "cmakeExtract", "cmakeIntegrity",
            "demoDownload", "demoExtract", "demoInstall", "demoIntegrity",
            "emscriptenDownload", "emscriptenExtract", "emscriptenInstall", "emscriptenIntegrity",
            "jextractDownload", "jextractExtract", "jextractIntegrity",
            "zigDownload", "zigExtract",
            "library:sampleGenerateSharedLibraryLinuxX64",
            "library:samplePrinterPrint",
            "kotlin-library:sampleGenerateCInteropDefLinuxX64",
            "kotlin-library:sampleGenerateStaticLibraryAndroidArm64",
            "kotlin-library:sampleGenerateStaticLibraryLinuxX64",
            "kotlin-library:sampleGenerateStaticLibraryMingwX64"
        )

        assertEquals(emptyList(), expectedTasks - tasks)
        assertContains(output, "Komple tools tasks")
        assertContains(output, "Komple projects tasks")
    }

    @Test
    fun customToolInstallsInItsFolders() {
        val result = project.build("demoInstall")

        assertEquals(TaskOutcome.SUCCESS, result.task(":demoInstall")?.outcome)
        assertTrue(project.file(".komple/downloads/demo/demo-1.0.zip").isFile)
        assertTrue(project.file(".komple/extracts/demo/include/demo.h").isFile)
        assertTrue(project.file(".komple/installs/demo/installed.txt").isFile)

        val secondResult = project.build("demoInstall")

        assertEquals(TaskOutcome.UP_TO_DATE, secondResult.task(":demoInstall")?.outcome)
        assertEquals(listOf("demo-1.0.zip"), server.requests)
    }

    @Test
    fun taskWithATrackerKeepsWorking() {
        project.build(":library:tracked")

        assertEquals("sample", project.file("library/build/tracked.txt").readText())
        assertTrue(project.file(".komple/checksums/demo-library-tracked/inputs").isFile)
        assertTrue(project.file(".komple/checksums/demo-library-tracked/outputs").isFile)
        assertTrue(project.file(".komple/.gitignore").isFile)
    }

    @Test
    @EnabledOnOs(OS.MAC)
    fun sharedLibraryAnswers() {
        project.build(":library:collectLibraries", "-x", "sampleGenerateSharedLibraryLinuxX64")

        val library = project.file("library/build/collected/native")
            .resolve("$MacosHostName/libsample.dylib")

        assertContains(project.execute("nm", "-gU", library.path), "_demo_answer")
    }

    @Test
    @EnabledOnOs(OS.MAC)
    fun definitionFileKeepsItsContent() {
        project.build(
            ":kotlin-library:collectDefinitions", "-x", "sampleGenerateCInteropDefLinuxX64"
        )

        val libraries = project
            .file("kotlin-library/build/generated/komple/projects/sample/libraries")

        val definition = project.file("kotlin-library/build/collected/sample-macos_arm64.def")

        assertEquals(
            """
            language = C
            package = sample
            headers = demo.h
            staticLibraries = libsample.a
            libraryPaths = ${libraries.canonicalPath}/static/macos_aarch64
            headerFilter = demo.h
            compilerOpts = -g0 -DNDEBUG -Wall -O2 -DDEMO_OFFSET=2 -DIS_UNIX=1
            linkerOpts = -lpthread
            excludedFunctions = demo_excluded
            noStringConversion = demo_text
            """.trimIndent(),
            definition.readText()
        )
    }
}

/**
 * Runs the build with the oldest supported versions of Gradle and of the Kotlin plugin.
 */
class OldestUsageTest : UsageTest(OldestGradle, OldestKotlin)

/**
 * Runs the build with the versions of Gradle and of the Kotlin plugin that build Komple.
 */
class CurrentUsageTest : UsageTest(null, CurrentKotlin)

/**
 * Runs the build with Isolated Projects, which fails it as soon as a project reaches into another
 * one.
 */
class IsolatedUsageTest : UsageTest(null, CurrentKotlin, "org.gradle.isolated-projects=true")
