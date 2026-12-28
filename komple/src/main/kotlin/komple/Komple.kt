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
package komple

import org.gradle.api.Project
import org.gradle.api.resources.MissingResourceException
import org.gradle.kotlin.dsl.extra
import java.util.Properties

private const val PROPERTIES_FILE = "komple.properties"
private const val PROPERTIES_PREFIX = "komple"

/**
 * The group of the artifacts of Komple.
 */
public const val KOMPLE_GROUP: String = "io.github.manriif.komple"

/**
 * The identifier of the Gradle plugin of Komple.
 */
public const val KOMPLE_PLUGIN_ID: String = KOMPLE_GROUP

/**
 * The name of the extension that the plugin adds to a project, for the `komple { }` block of its
 * script. The one of the root project is a [KompleRootExtension].
 */
public const val KOMPLE_EXTENSION_NAME: String = "komple"

///////////////////////////////////////////////////////////////////////////
// Properties
///////////////////////////////////////////////////////////////////////////

/**
 * Gives this project the default versions and checksums of the built-in tools, which [loader] finds
 * in the file `komple.properties`. They become extra properties, with `komple.` in front of their
 * names.
 *
 * A property that the project already has keeps its value.
 */
@KompleInternalApi
public fun Project.loadKompleProperties(loader: ClassLoader) {
    val stream = loader.getResourceAsStream(PROPERTIES_FILE)
        ?: throw MissingResourceException("File $PROPERTIES_FILE is missing")

    val properties = Properties()
    stream.use(properties::load)

    properties.forEach { (key, value) ->
        val propertyName = "$PROPERTIES_PREFIX.$key"

        if (!extra.has(propertyName)) {
            extra.set(propertyName, value?.toString())
        }
    }
}

/**
 * Returns the value of [name] in `komple.properties`, like the one of `cmake.version`. A project
 * that sets it itself, like in `gradle.properties`, has its own value.
 *
 * @throws NullPointerException if there is no such property
 * @throws ClassCastException if the project gave it a value that is not a [String]
 */
@KompleInternalApi
public fun Project.kompleProperty(name: String): String {
    val propertyName = "$PROPERTIES_PREFIX.$name"

    if (!project.extra.has(propertyName)) {
        throw NullPointerException("Property $propertyName does not exist")
    }

    val value = project.extra.get(propertyName)
        ?: throw NullPointerException("Value of property $propertyName is null")

    if (value !is String) {
        throw ClassCastException(
            "Value of property $propertyName is not a String " +
                    "(${value::class})"
        )
    }

    return value
}