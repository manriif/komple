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

import org.gradle.api.provider.Property

/**
 * The SHA-256 checksums of the archives of jextract. A build uses the one of its own system.
 */
public interface JextractChecksums {

    /**
     * The one of the archive for Linux on Arm64.
     */
    public val linuxAarch64: Property<String>

    /**
     * The one of the archive for Linux on X64.
     */
    public val linuxX64: Property<String>

    /**
     * The one of the archive for macOS on Arm64.
     */
    public val macosAarch64: Property<String>

    /**
     * The one of the archive for macOS on X64.
     */
    public val macosX64: Property<String>

    /**
     * The one of the archive for Windows on X64.
     */
    public val windowsX64: Property<String>
}