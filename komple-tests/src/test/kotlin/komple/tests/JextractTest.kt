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

import org.junit.jupiter.api.condition.DisabledOnOs
import org.junit.jupiter.api.condition.OS
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFalse

/**
 * Generates Java bindings with jextract, in a folder with a space in its name.
 */
@DisabledOnOs(value = [OS.WINDOWS], architectures = ["aarch64"])
class JextractTest {

    @Test
    fun bindingsFollowTheHeaderAndItsDefinitions() {
        val project = TestProject(LastingBuildsDirectory.resolve("jextract build"))

        project.file("library/build").deleteRecursively()

        project.write(
            "native/demo.h",
            """
            int demo_answer(void);
            int demo_ignored(void);

            #ifdef DEMO_NAME
            #define DEMO_LABEL DEMO_NAME
            #endif
            """
        )

        project.writeNativeBuild(
            tool = "jextract",
            type = "CProject",
            project = """
                packageName = "demo.bindings"
                headerFile = file("native/demo.h")
                includeDirectories.from(file("native"))
                definitions.put("DEMO_NAME", "\"Komple 1\"")
            """,
            library = """
                plugins {
                    alias(kompleLibs.plugins.komple)
                }

                val bindings = komple.projects.demo.jextract.bindingGenerators.register("java") {
                    options {
                        includeFunctions.add("demo_answer")
                        includeConstants.add("DEMO_LABEL")
                    }
                }

                tasks.register<Copy>("collectBindings") {
                    from(bindings.flatMap { it.generateDirectory })
                    into(layout.buildDirectory.dir("collected"))
                }
            """
        )

        project.build(":library:collectBindings")

        // Without a name for the class, jextract takes the one of the header
        val bindings = project.file("library/build/collected/demo/bindings/demo_h.java").readText()

        assertContains(bindings, "demo_answer")
        assertContains(bindings, "Komple 1")
        assertFalse("demo_ignored" in bindings)
    }
}
