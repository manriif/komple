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
import org.gradle.api.tasks.testing.logging.TestExceptionFormat

plugins {
    alias(konventionsLibs.plugins.jvm)
    alias(libs.plugins.conventions.tested) apply false // Gives `toolNames` and `testRepository`
}

dependencies {
    testImplementation(gradleTestKit())
}

private val publishedModules = listOf(":komple", ":komple-catalog", ":komple-gradle-plugin") +
        toolNames.map { ":komple-tool:komple-tool-$it" }

tasks {
    withType<Test>().configureEach {
        dependsOn(publishedModules.map { "$it:publishAllPublicationsToTestRepository" })

        // A publication renews the signatures and the metadata of the repository, not these files
        val publishedFiles = fileTree(testRepository) {
            include("**/*.jar", "**/*.module", "**/*.pom", "**/*.toml")
            exclude("**/*-javadoc.jar", "**/*-sources.jar")
        }

        inputs.files(publishedFiles)
            .withPropertyName("publishedFiles")
            .withPathSensitivity(PathSensitivity.RELATIVE)

        // The tests write this path into a script, where the `\` of Windows starts an escape
        systemProperty("komple.repository", testRepository.invariantSeparatorsPath)
        systemProperty("komple.version", libs.versions.komple.get())
        systemProperty("oldest.gradle", libs.versions.oldest.gradle.get())
        systemProperty("oldest.kotlin", libs.versions.oldest.kotlin.get())
        systemProperty("current.kotlin", libs.versions.kotlin.get())

        // The report stays on the runner of GitHub, so its log holds the output of a failed build
        testLogging.exceptionFormat = TestExceptionFormat.FULL

        // Each fork runs one build at a time. A runner of GitHub only has the memory for one fork.
        maxParallelForks = (Runtime.getRuntime().availableProcessors() / 4).coerceIn(1, 4)
    }

    test {
        useJUnitPlatform { excludeTags("installation") }
    }

    register<Test>("installationTest") {
        description = "Installs the tools that take the most time and disk space, then runs them."
        group = LifecycleBasePlugin.VERIFICATION_GROUP

        testClassesDirs = sourceSets.test.get().output.classesDirs
        classpath = sourceSets.test.get().runtimeClasspath

        useJUnitPlatform { includeTags("installation") }

        // Each tool installs in a build of its own
        systemProperty("junit.jupiter.execution.parallel.enabled", true)
        systemProperty("junit.jupiter.execution.parallel.mode.default", "concurrent")
    }
}
