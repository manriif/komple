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
package komple.tool.jext

import komple.tool.jext.generator.JextractBindingGenerator
import org.gradle.api.ExtensiblePolymorphicDomainObjectContainer
import org.gradle.api.NamedDomainObjectContainer
import javax.inject.Inject

/**
 * What jextract adds to a native project of a module, as `komple.projects.sqlite.jextract`.
 */
public abstract class JextractCProjectExtension @Inject internal constructor() {

    internal abstract val extensibleBindingGenerators: ExtensiblePolymorphicDomainObjectContainer<JextractBindingGenerator>

    /**
     * The generators of Java classes. Each one has its own options and its own folder.
     *
     * ```kotlin
     * val bindings = komple.projects.sqlite.jextract.bindingGenerators.register("java") {
     *     options {
     *         headerClassName = "Sqlite3"
     *         includeFunctions.addAll("sqlite3_open_v2", "sqlite3_close_v2")
     *     }
     * }
     *
     * sourceSets.main {
     *     // Generates the classes before their compilation
     *     java.srcDir(bindings.flatMap { it.generateDirectory })
     * }
     * ```
     */
    public val bindingGenerators: NamedDomainObjectContainer<JextractBindingGenerator>
        get() = extensibleBindingGenerators
}