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

import kotlin.reflect.KClass

/**
 * The receiver of `configureExtension`, where a tool creates its options.
 */
public interface ExtensionConfigurationScope<Extension : KompleToolExtension> {

    /**
     * Creates the options of the tool, of type [type], and returns them. Their block has the name
     * of the tool, like `komple { ninja { } }`.
     *
     * @param args the arguments of the constructor of [type], which Gradle calls
     * @param configure sets the default values
     */
    public fun createExtension(
        type: KClass<Extension>,
        vararg args: Any,
        configure: (ExtensionScope<Extension>.() -> Unit)? = null
    ): Extension
}

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

/**
 * Creates the options of the tool, of type [Extension], and returns them. Their block has the name
 * of the tool, like `komple { ninja { } }`.
 *
 * ```kotlin
 * createExtension {
 *     extension.version.convention("1.12.1")
 * }
 * ```
 *
 * @param args the arguments of the constructor of [Extension], which Gradle calls
 * @param configure sets the default values
 */
public inline fun <reified Extension : KompleToolExtension>
        ExtensionConfigurationScope<Extension>.createExtension(
    vararg args: Any,
    noinline configure: (ExtensionScope<Extension>.() -> Unit)? = null
): Extension = createExtension(
    type = Extension::class,
    args = args,
    configure = configure
)