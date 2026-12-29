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
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.condition.DisabledOnOs
import org.junit.jupiter.api.condition.EnabledOnOs
import org.junit.jupiter.api.condition.OS
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.readSymbolicLink
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * Installs a tool that a user could write, from a local server.
 */
class CustomToolTest {

    private lateinit var project: TestProject
    private val server = TestServer()

    @BeforeTest
    fun createProject(@TempDir directory: File) {
        project = TestProject(directory)
        project.copy("custom-tool")
        project.writeSettings("library")
    }

    @AfterTest
    fun closeServer() {
        server.close()
    }

    /**
     * Writes the properties that lead the demo tool to an archive of [type] with [checksum].
     */
    private fun useArchive(
        checksum: String,
        version: String = "1.0",
        type: String = "zip"
    ) {
        project.write(
            "gradle.properties",
            """
            demo.server=${server.url}
            demo.checksum=$checksum
            demo.version=$version
            demo.type=$type
            org.gradle.warning.mode=fail
            """
        )
    }

    private fun BuildResult.outcomeOf(task: String): TaskOutcome? = task(":$task")?.outcome

    ///////////////////////////////////////////////////////////////////////////
    // Download
    ///////////////////////////////////////////////////////////////////////////

    @Test
    fun failedDownloadFailsTheBuild() {
        val archive = zipOf("demo-1.0", demoFiles())
        useArchive(archive.sha256())

        val failure = project.buildAndFail("demoInstall")

        assertEquals(TaskOutcome.FAILED, failure.outcomeOf("demoDownload"))
        assertContains(failure.output, "${server.url}/demo-1.0.zip")
        assertContains(failure.output, "404")

        server.files["demo-1.0.zip"] = archive

        assertEquals(TaskOutcome.SUCCESS, project.build("demoInstall").outcomeOf("demoInstall"))
    }

    @Test
    fun wrongChecksumFailsTheBuild() {
        val archive = zipOf("demo-1.0", demoFiles())
        server.files["demo-1.0.zip"] = archive
        useArchive("0123456789abcdef")

        val failure = project.buildAndFail("demoInstall")

        assertEquals(TaskOutcome.FAILED, failure.outcomeOf("demoIntegrity"))
        assertContains(failure.output, "demo-1.0.zip")
        assertContains(failure.output, archive.sha256())
    }

    @Test
    fun checksumIgnoresTheCase() {
        val archive = zipOf("demo-1.0", demoFiles())
        server.files["demo-1.0.zip"] = archive
        useArchive(archive.sha256().uppercase())

        assertEquals(TaskOutcome.SUCCESS, project.build("demoInstall").outcomeOf("demoInstall"))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Extraction
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Installs an archive that [command] makes from [folder], which holds a symbolic link, and
     * checks that the link is still there.
     */
    private fun checkSymbolicLinks(
        type: String,
        vararg command: String,
        folder: String = "demo-1.0"
    ) {
        val archive = project.file("demo-1.0.$type")

        demoFiles().forEach { [path, content] ->
            project.write("demo-1.0/$path", content)
        }

        check(project.file("demo-1.0/bin/demo").setExecutable(true))
        Files.createSymbolicLink(project.file("demo-1.0/bin/link").toPath(), Path.of("demo"))
        project.execute(*command, archive.path, folder)

        server.files[archive.name] = archive.readBytes()
        useArchive(archive.readBytes().sha256(), type = type)
        project.build("demoExtract")

        val link = project.file(".komple/extracts/demo/bin/link")

        assertEquals(Path.of("demo"), link.toPath().readSymbolicLink())
        assertEquals("demo", project.execute(link.path))
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    fun zipKeepsItsSymbolicLinks() = checkSymbolicLinks("zip", "zip", "-qry")

    @Test
    @DisabledOnOs(OS.WINDOWS)
    fun gzipTarKeepsItsSymbolicLinks() = checkSymbolicLinks("tar.gz", "tar", "-czf")

    @Test
    @DisabledOnOs(OS.WINDOWS)
    fun xzTarKeepsItsSymbolicLinks() = checkSymbolicLinks("tar.xz", "tar", "-cJf")

    @Test
    @DisabledOnOs(OS.WINDOWS)
    fun tarOfARelativeFolderLosesThisFolder() =
        checkSymbolicLinks("tar.gz", "tar", "-czf", folder = "./demo-1.0")

    @Test
    fun tarOfPythonOnlyLosesItsFolder() {
        server.files["demo-1.0.tar.gz"] = PythonArchive
        useArchive(PythonArchive.sha256(), type = "tar.gz")
        project.build("demoExtract")

        assertEquals("tool", project.file(".komple/extracts/demo/bin/demo").readText())
    }

    @Test
    @EnabledOnOs(OS.MAC)
    fun diskImageGivesItsFiles() {
        val image = project.file("demo-1.0.dmg")

        demoFiles().forEach { [path, content] ->
            project.write("demo-1.0/$path", content)
        }

        project.execute("hdiutil", "create", "-quiet", "-srcfolder", "demo-1.0", image.path)
        server.files[image.name] = image.readBytes()
        useArchive(image.readBytes().sha256(), type = "dmg")
        project.build("demoExtract")

        assertTrue(project.file(".komple/extracts/demo/include/demo.h").isFile)
        assertFalse(image.name in project.execute("hdiutil", "info"))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Environment
    ///////////////////////////////////////////////////////////////////////////

    @Test
    @DisabledOnOs(OS.WINDOWS)
    fun environmentHoldsTheDependenciesAndRunsTheCommandsInOrder() {
        val archive = zipOf("demo-1.0", demoFiles())
        server.files["demo-1.0.zip"] = archive
        useArchive(archive.sha256())

        project.build(":library:samplePrinterPrint")

        val home = project.file(".komple/installs/demo").canonicalPath

        val environment = project
            .file("library/build/generated/komple/projects/sample/printer/environment.txt")
            .readText()

        assertEquals("home=$home order=first-second", environment)
    }

    @Test
    fun toolCanDependOnAToolWithoutInstallation() {
        val script = project.file("build.gradle.kts")
        val source = script.readText()

        script.writeText(source.replace("printer dependsOn demo", "demo dependsOn printer"))
        installDemo()

        assertTrue(project.file(".komple/installs/demo/installed.txt").isFile)
    }

    @Test
    fun unsupportedToolOnlyFailsItsInstallation() {
        project.build("tasks", "--all")

        val failure = project.buildAndFail("foreignInstall")

        assertContains(failure.output, "Host is not supported")
    }

    ///////////////////////////////////////////////////////////////////////////
    // State
    ///////////////////////////////////////////////////////////////////////////

    @Test
    @DisabledOnOs(OS.WINDOWS)
    fun newVersionRunsTheTasksOfTheToolAgain() {
        listOf("1.0", "2.0").forEach { version ->
            val archive = zipOf("demo-$version", demoFiles())
            server.files["demo-$version.zip"] = archive
            useArchive(archive.sha256(), version)

            val result = project.build(":library:samplePrinterPrint")

            assertEquals(TaskOutcome.SUCCESS, result.outcomeOf("library:samplePrinterPrint"))
        }
    }

    @Test
    fun newBuildLogicKeepsTheInstallation() {
        val archive = zipOf("demo-1.0", demoFiles())
        server.files["demo-1.0.zip"] = archive
        useArchive(archive.sha256())
        project.build("demoInstall")

        val plugin = project.file("compile-logic/src/main/kotlin/DemoPlugin.kt")
        val source = plugin.readText()
        val newSource = source.replace("Reusing the demo tool", "Keeping the demo tool")

        assertNotEquals(source, newSource)
        plugin.writeText(newSource)

        val result = project.build("demoInstall", "--no-build-cache")

        // Gradle runs the task again for its new code. The tracker of Komple keeps the files.
        assertContains(result.output, "Keeping the demo tool")
        assertEquals(listOf("demo-1.0.zip"), server.requests)
    }

    /**
     * Gradle locks the inputs of a task just before it runs. Tasks of two modules would lock what
     * they share at the same time, and one of them would fail. The configuration cache hides it,
     * since each task gets its own copy.
     */
    @Test
    fun taskOfAModuleDoesNotLockWhatTheRootProjectShares() {
        val archive = zipOf("demo-1.0", demoFiles())
        server.files["demo-1.0.zip"] = archive
        useArchive(archive.sha256())

        project.file("build.gradle.kts").appendText(
            """

            komple.execEnvironments.register("shared") {
                shellEnvironments.add(komple.tools.demo.shellEnvironment)
            }

            tasks.register("change") {
                dependsOn(":library:read")

                val definitions = komple.projects.named<CProject>("sample").get().definitions
                val variables = komple.execEnvironments.named("shared").get().variables
                val toolVariables = komple.tools.demo.shellEnvironment.variables

                doLast {
                    definitions.put("LATE", "1")
                    variables.put("LATE", "1")
                    toolVariables.put("LATE", "1")
                }
            }
            """.trimIndent()
        )

        project.write(
            "library/build.gradle.kts",
            $$"""
            import komple.exec.KompleExecTask
            import komple.project.c.CProject

            plugins {
                alias(kompleLibs.plugins.komple)
            }

            @DisableCachingByDefault
            abstract class ReadTask : KompleExecTask() {

                @get:Nested
                abstract val nativeProject: Property<CProject>

                @TaskAction
                fun read() {
                    newCommandExecutor()
                    println("sources: ${nativeProject.get().sourceFiles.files.map { it.name }}")
                }
            }

            tasks.register<ReadTask>("read") {
                nativeProject = komple.projects.sample.kProject
                execEnvironment = komple.execEnvironments.shared
            }
            """
        )

        val result = project.build("change", "--no-configuration-cache")

        assertContains(result.output, "sources: [demo.c]")
        assertEquals(TaskOutcome.SUCCESS, result.outcomeOf("change"))
    }

    /**
     * Makes the installation of the demo tool write [text].
     */
    private fun installWith(text: String) {
        val plugin = project.file("compile-logic/src/main/kotlin/DemoPlugin.kt")
        val source = plugin.readText()

        plugin.writeText(source.replace(Regex("""writeText\(".*"\)"""), """writeText("$text")"""))
    }

    @Test
    fun cleanTaskRunsTheNewCodeOfATool() {
        val archive = zipOf("demo-1.0", demoFiles())
        server.files["demo-1.0.zip"] = archive

        project = TestProject(project.directory, usesBuildCache = true)
        project.writeSettings("library")
        useArchive(archive.sha256())

        // The build cache stays from one run of the test to the next, so each run has its own text
        val text = "installed at ${System.nanoTime()}"
        val file = project.file(".komple/installs/demo/installed.txt")

        installWith(text)
        project.build("demoInstall")

        // Gradle runs the task for its new code, and the tracker keeps the files
        installWith("$text again")
        project.build("demoInstall")
        assertEquals(text, file.readText())

        project.build("demoClean")
        project.build("demoInstall")
        assertEquals("$text again", file.readText())
    }

    ///////////////////////////////////////////////////////////////////////////
    // Cleaning
    ///////////////////////////////////////////////////////////////////////////

    private val kinds = listOf("caches", "downloads", "extracts", "installs")

    /**
     * Returns the directories of the tool [name], one for each of the [kinds].
     */
    private fun directoriesOf(name: String): Set<String> = kinds.map { "$it/$name" }.toSet()

    /**
     * Returns the directories that the tools have, like `installs/demo`.
     */
    private fun toolDirectories(): Set<String> = kinds
        .flatMap { kind -> project.file(".komple/$kind").list().orEmpty().map { "$kind/$it" } }
        .toSet()

    private fun writeTool(name: String) {
        directoriesOf(name).forEach { project.write(".komple/$it/file.txt", "") }
    }

    private fun installDemo() {
        val archive = zipOf("demo-1.0", demoFiles())
        server.files["demo-1.0.zip"] = archive
        useArchive(archive.sha256())
        project.build("demoInstall")
        project.write(".komple/caches/demo/file.txt", "")
    }

    @Test
    fun cleanTaskOfAToolOnlyDeletesThisTool() {
        installDemo()
        writeTool("other")
        project.build("demoClean")

        assertEquals(directoriesOf("other"), toolDirectories())
        assertEquals(TaskOutcome.SUCCESS, project.build("demoInstall").outcomeOf("demoInstall"))
    }

    @Test
    fun cleanUnusedKeepsWhatTheToolsOfTheBuildUse() {
        installDemo()

        // The second run reuses the configuration cache
        listOf("first", "second").forEach { name ->
            writeTool(name)

            // The printer tool has no such step
            project.write(".komple/installs/printer/file.txt", "")
            project.build("kompleCleanUnused")

            assertEquals(directoriesOf("demo"), toolDirectories())
        }
    }

    @Test
    fun cleanDeletesEverything() {
        installDemo()
        project.build("kompleClean")

        assertFalse(project.file(".komple").exists())
    }

    ///////////////////////////////////////////////////////////////////////////
    // Git
    ///////////////////////////////////////////////////////////////////////////

    @Test
    fun gitIgnoresAToolThatComesFromTheBuildCache() {
        project = TestProject(project.directory, usesBuildCache = true)
        project.writeSettings("library")
        installDemo()
        project.build("kompleClean")

        // The only task of this build runs no action
        val result = project.build("demoDownload")

        assertEquals(TaskOutcome.FROM_CACHE, result.outcomeOf("demoDownload"))
        assertEquals("*\n", project.file(".komple/.gitignore").readText())
    }

    @Test
    fun ignoreFileOfTheUserStays() {
        project.write(".komple/.gitignore", "!keep.txt")
        installDemo()

        assertEquals("!keep.txt", project.file(".komple/.gitignore").readText())
    }
}
