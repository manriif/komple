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
package komple.tool.zig.compile

import komple.kompleProperty
import org.gradle.api.Project
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Optional

/**
 * What Zig compiles for.
 */
public interface ZigCompilationParams {

    /**
     * The oldest version of glibc that the libraries run with on Linux, like `2.28`. With an empty
     * text, Zig chooses.
     */
    @get:Input
    @get:Optional
    public val linuxGlibcVersionMin: Property<String>

    /**
     * The oldest version of Windows that the libraries run on, as Zig calls it, like `win10`. With
     * an empty text, Zig chooses.
     */
    @get:Input
    @get:Optional
    public val windowsVersionMin: Property<String>
}

/**
 * Configures convention values for [ZigCompilationParams].
 */
internal fun ZigCompilationParams.configureConventions(project: Project) {
    linuxGlibcVersionMin.convention(project.kompleProperty("zig.version.linux.glibc"))
    windowsVersionMin.convention(project.kompleProperty("zig.version.windows"))
}

/**
 * Configures convention values for [ZigCompilationParams].
 */
internal fun ZigCompilationParams.configureConventions(parent: ZigCompilationParams) {
    linuxGlibcVersionMin.convention(parent.linuxGlibcVersionMin)
    windowsVersionMin.convention(parent.windowsVersionMin)
}
