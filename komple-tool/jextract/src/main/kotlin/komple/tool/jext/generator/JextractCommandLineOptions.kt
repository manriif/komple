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
package komple.tool.jext.generator

import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Optional

/**
 * What the classes of a [JextractBindingGenerator] hold. These are options of the
 * [command line of jextract](https://github.com/openjdk/jextract/blob/master/doc/GUIDE.md#command-line-option-reference).
 *
 * Each list names what to include. When all of them are empty, the classes hold everything that the
 * header declares, even through the headers that it includes.
 */
public interface JextractCommandLineOptions {

    /**
     * The name of the class that holds the functions. By default, it comes from the name of the
     * header, like `sqlite3_h`.
     */
    @get:Input
    @get:Optional
    public val headerClassName: Property<String>

    /**
     * The names of the functions to include.
     */
    @get:Input
    public val includeFunctions: ListProperty<String>

    /**
     * The names of the macros and of the enum constants to include.
     */
    @get:Input
    public val includeConstants: ListProperty<String>

    /**
     * The names of the structs to include.
     */
    @get:Input
    public val includeStructs: ListProperty<String>

    /**
     * The names of the unions to include.
     */
    @get:Input
    public val includeUnions: ListProperty<String>

    /**
     * The names of the typedefs to include.
     */
    @get:Input
    public val includeTypedefs: ListProperty<String>

    /**
     * The names of the global variables to include.
     */
    @get:Input
    public val includeVars: ListProperty<String>
}