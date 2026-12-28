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
package komple.tool.extension

import komple.KompleInternalApi
import komple.kompleProperty
import org.gradle.api.Project
import org.gradle.kotlin.dsl.extra
import kotlin.reflect.KProperty1

/**
 * The receiver of the blocks where a tool gives its options their first values.
 */
public interface ExtensionScope<Extension : Any> {

    /**
     * The project that has the options. It is the root one for those of a tool, and a module for
     * those that a tool adds to a native project.
     */
    public val project: Project

    /**
     * The options to fill.
     */
    public val extension: Extension

    /**
     * Gives the object of [property] a block of its own in the scripts, and returns this object.
     *
     * ```kotlin
     * // Lets a script write `ninja { checksums { } }`
     * add(NinjaExtension::checksums) {
     *     extension.linux.convention("6f98805688d19672bd699fbbfa2c2cf0fc054ac3")
     * }
     * ```
     *
     * @param configure sets the first values of this object
     */
    @IgnorableReturnValue
    public fun <Child : Any> add(
        property: KProperty1<Extension, Child>,
        configure: (ExtensionScope<Child>.() -> Unit)? = null
    ): Child
}

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

/**
 * Returns the value of [name] in `komple.properties`, like the one of `cmake.version`. The project
 * holds it in its [extra] properties.
 *
 * @throws NullPointerException if there is no such property
 * @throws ClassCastException if the project gave it a value that is not a [String]
 */
@KompleInternalApi
public fun ExtensionScope<*>.kompleProperty(name: String): String {
    return project.kompleProperty(name)
}