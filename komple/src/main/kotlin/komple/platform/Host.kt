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
package komple.platform

import java.io.Serializable

/**
 * The machine that runs the build. The `komple { }` block of the root project gives it as `host`,
 * and so do the scopes where a tool registers its tasks.
 *
 * ```kotlin
 * val (operatingSystem, architecture) = host
 * ```
 */
public interface Host : Serializable {

    /**
     * The system of the machine.
     */
    public val operatingSystem: OperatingSystem.Host

    /**
     * The architecture of the JDK that runs Gradle. It is the one of the machine, unless the system
     * emulates the JDK, like an x64 one on Apple silicon.
     */
    public val architecture: Architecture.Host

    /**
     * Returns [operatingSystem], as the first part of the host.
     */
    public operator fun component1(): OperatingSystem.Host {
        return operatingSystem
    }

    /**
     * Returns [architecture], as the second part of the host.
     */
    public operator fun component2(): Architecture.Host {
        return architecture
    }
}