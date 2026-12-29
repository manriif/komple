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
package komple.gradle.project.c

import komple.gradle.project.cpp.DefaultCppProject
import org.gradle.api.file.FileCollection
import org.gradle.api.provider.HasConfigurableValue
import org.gradle.api.provider.Provider
import org.gradle.kotlin.dsl.assign
import org.gradle.kotlin.dsl.newInstance
import org.gradle.testfixtures.ProjectBuilder
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotSame

class DefaultCProjectTest {

    private val objects = ProjectBuilder.builder().build().objects
    private val cProject = objects.newInstance<DefaultCProject>("demo")

    @Test
    fun definitionsOfAPlatformAddUp() {
        cProject.definitions.put("ONE", "1")
        cProject.definition(linuxX64) { put("TWO", "2") }
        cProject.definition(linuxX64) { put("THREE", "3") }
        cProject.definition(linuxArm64) { put("FOUR", "4") }

        assertEquals(
            listOf("-DONE=1", "-DTWO=2", "-DTHREE=3"),
            cProject.definitions(linuxX64).get()
        )
    }

    @Test
    fun optionsOfAPlatformAddUp() {
        cProject.compilerOptions.add("-g0")
        cProject.compilerOptions(linuxX64) { add("-Wall") }
        cProject.compilerOptions(linuxX64) { add("-Wextra") }
        cProject.compilerOptions(linuxArm64) { add("-Werror") }

        cProject.linkerOptions(linuxX64) { add("-lm") }
        cProject.linkerOptions(linuxX64) { add("-ldl") }

        assertEquals(listOf("-g0", "-Wall", "-Wextra"), cProject.compilerOptions(linuxX64).get())
        assertEquals(listOf("-lm", "-ldl"), cProject.linkerOptions(linuxX64).get())
    }

    @Test
    fun laterCallCanRemoveAnOption() {
        cProject.compilerOptions(linuxX64) { addAll(listOf("-Wall", "-Werror")) }
        cProject.compilerOptions(linuxX64) { remove("-Werror") }

        assertEquals(listOf("-Wall"), cProject.compilerOptions(linuxX64).get())
    }

    @Test
    fun copyFollowsEveryProperty() {
        val project = objects.newInstance<DefaultCppProject>("demo")
        val copy = project.copy(objects)

        // The copy also sees what comes after it
        project.apply {
            packageName = "demo"
            libraryName = "demo"
            headerFile = File("demo.h")
            headerFilters.from("filter.h")
            sourceFiles.from("demo.c")
            includeDirectories.from("include")
            definitions.put("DEMO", "1")
            compilerOptions.add("-g0")
            linkerOptions.add("-lm")
            optimization = Level2
            cppSourceFiles.from("demo.cpp")
            cppStandard = Cpp20

            definition(linuxX64) { put("LINUX", "1") }
            compilerOptions(linuxX64) { add("-Wall") }
            linkerOptions(linuxX64) { add("-ldl") }
            optimization(linuxX64, Size)
        }

        // Reads the properties from the class, so that a new one cannot be forgotten
        val getters = DefaultCppProject::class.java.methods.filter { method ->
            method.parameterCount == 0 &&
                    HasConfigurableValue::class.java.isAssignableFrom(method.returnType)
        }

        assertEquals(16, getters.size)

        getters.forEach { getter ->
            val value = getter(project)
            val copiedValue = getter(copy)

            assertNotSame(value, copiedValue, getter.name)

            if (value is FileCollection) {
                assertFalse(value.isEmpty, getter.name)
                assertEquals(value.files, (copiedValue as FileCollection).files, getter.name)
            } else {
                assertEquals(
                    (value as Provider<*>).get(),
                    (copiedValue as Provider<*>).get(),
                    getter.name
                )
            }
        }
    }

    @Test
    fun changeOfACopyStaysInTheCopy() {
        val copy = cProject.copy(objects)
        copy.definitions.put("DEMO", "1")

        assertEquals(emptyMap(), cProject.definitions.get())
    }
}
