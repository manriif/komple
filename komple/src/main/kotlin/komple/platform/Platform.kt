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
 * What a library is compiled for: a system and an architecture. Most of them have a name here, like
 * `Platform.linuxX64`, close to the one of the target of Kotlin.
 *
 * @property operatingSystem the system that the library runs on
 * @property architecture the architecture of its processor
 */
public data class Platform(
    val operatingSystem: OperatingSystem,
    val architecture: Architecture,
) : Serializable {

    /**
     * The name of the platform, like `linux_x86_64`. The folder of its libraries has it.
     */
    val name: String
        get() = "${operatingSystem.name}_${architecture.name}"

    /**
     * The other name of the platform, like `linux_x64`. The tasks that compile its libraries take
     * theirs from it.
     */
    public val altName: String
        get() = "${operatingSystem.altName}_${architecture.altName}"

    /**
     * The platforms that have a name.
     */
    public companion object {

        /**
         * Android on ARM with 32 bits.
         */
        public val androidArm32: Platform =
            Platform(OperatingSystem.Android, Architecture.Arm32)

        /**
         * Android on ARM with 64 bits.
         */
        public val androidArm64: Platform =
            Platform(OperatingSystem.Android, Architecture.Arm64)

        /**
         * Android on x86 with 64 bits.
         */
        public val androidX64: Platform =
            Platform(OperatingSystem.Android, Architecture.X64)

        /**
         * Android on x86 with 32 bits.
         */
        public val androidX86: Platform =
            Platform(OperatingSystem.Android, Architecture.X86)

        /**
         * iOS on the devices.
         */
        public val iosArm64: Platform =
            Platform(OperatingSystem.IOS.Default, Architecture.Arm64)

        /**
         * The iOS simulator of a Mac with Apple silicon.
         */
        public val iosSimulatorArm64: Platform =
            Platform(OperatingSystem.IOS.Simulator, Architecture.Arm64)

        /**
         * The iOS simulator of a Mac with an Intel processor.
         */
        public val iosX64: Platform =
            Platform(OperatingSystem.IOS.Simulator, Architecture.X64)

        /**
         * Linux on ARM with 64 bits.
         */
        public val linuxArm64: Platform =
            Platform(OperatingSystem.Linux, Architecture.Arm64)

        /**
         * Linux on x86 with 64 bits.
         */
        public val linuxX64: Platform =
            Platform(OperatingSystem.Linux, Architecture.X64)

        /**
         * macOS on Apple silicon.
         */
        public val macosArm64: Platform =
            Platform(OperatingSystem.MacOS, Architecture.Arm64)

        /**
         * macOS on an Intel processor.
         */
        public val macosX64: Platform =
            Platform(OperatingSystem.MacOS, Architecture.X64)

        /**
         * Windows on ARM with 64 bits.
         */
        public val mingwArm64: Platform =
            Platform(OperatingSystem.Windows, Architecture.Arm64)

        /**
         * Windows on x86 with 64 bits.
         */
        public val mingwX64: Platform =
            Platform(OperatingSystem.Windows, Architecture.X64)

        /**
         * tvOS on the devices.
         */
        public val tvosArm64: Platform =
            Platform(OperatingSystem.TvOS.Default, Architecture.Arm64)

        /**
         * The tvOS simulator of a Mac with Apple silicon.
         */
        public val tvosSimulatorArm64: Platform =
            Platform(OperatingSystem.TvOS.Simulator, Architecture.Arm64)

        /**
         * The tvOS simulator of a Mac with an Intel processor.
         */
        public val tvosX64: Platform =
            Platform(OperatingSystem.TvOS.Simulator, Architecture.X64)

        /**
         * watchOS on the watches with a processor of 32 bits (`armv7k`).
         */
        public val watchosArm32: Platform =
            Platform(OperatingSystem.WatchOS.Default, Architecture.Arm32)

        /**
         * watchOS on the watches with a processor of 64 bits and pointers of 32 bits (`arm64_32`).
         */
        public val watchosArm64: Platform =
            Platform(OperatingSystem.WatchOS.Default, Architecture.Arm64)

        /**
         * watchOS on the watches with pointers of 64 bits (`arm64`).
         */
        public val watchosDeviceArm64: Platform =
            Platform(OperatingSystem.WatchOS.Device, Architecture.Arm64)

        /**
         * The watchOS simulator of a Mac with Apple silicon.
         */
        public val watchosSimulatorArm64: Platform =
            Platform(OperatingSystem.WatchOS.Simulator, Architecture.Arm64)

        /**
         * The watchOS simulator of a Mac with an Intel processor.
         */
        public val watchosX64: Platform =
            Platform(OperatingSystem.WatchOS.Simulator, Architecture.X64)
    }
}