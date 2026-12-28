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

import org.gradle.kotlin.dsl.newInstance
import org.gradle.testfixtures.ProjectBuilder
import kotlin.test.Test
import kotlin.test.assertEquals

class DefaultCProjectTest {

    private val cProject = ProjectBuilder.builder().build().objects
        .newInstance<DefaultCProject>("demo")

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
}
