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
@file:Suppress("unused")

package komple.platform

import java.io.Serializable

/**
 * An operating system. A library can be compiled for each of them, and those that Komple runs on
 * are [Host] too.
 */
public sealed interface OperatingSystem : Serializable {

    /**
     * The name that Komple uses, like `windows`.
     */
    public val name: String

    /**
     * The other name of the system. Only Windows has one, `mingw`, as Kotlin calls it.
     */
    public val altName: String
        get() = name

    /**
     * How the system names the files of its libraries.
     */
    public val library: Library

    /**
     * A system that Komple runs on.
     */
    public sealed interface Host : OperatingSystem

    ///////////////////////////////////////////////////////////////////////////
    // Darwin
    ///////////////////////////////////////////////////////////////////////////

    /**
     * A system of Apple.
     */
    public sealed class Darwin : OperatingSystem {

        final override val library: Library
            get() = Library.Darwin
    }

    /**
     * macOS.
     */
    public data object MacOS : Darwin(), Host {

        override val name: String
            get() = "macos"

        private fun readResolve(): Any = MacOS
    }

    /**
     * iOS. `OperatingSystem.IOS` alone is the one of the devices.
     */
    public sealed class IOS : Darwin() {

        /**
         * iOS in the simulator of Xcode, which needs libraries of its own.
         */
        public data object Simulator : IOS() {

            override val name: String
                get() = "ios-simulator"

            private fun readResolve(): Any = Simulator
        }

        /**
         * iOS on the devices.
         */
        public companion object Default : IOS() {

            override val name: String
                get() = "ios"

            private fun readResolve(): Any = Default

            override fun toString(): String = "IOS"
        }
    }

    /**
     * tvOS. `OperatingSystem.TvOS` alone is the one of the devices.
     */
    public sealed class TvOS : Darwin() {

        /**
         * tvOS in the simulator of Xcode, which needs libraries of its own.
         */
        public data object Simulator : TvOS() {

            override val name: String
                get() = "tvos-simulator"

            private fun readResolve(): Any = Simulator
        }

        /**
         * tvOS on the devices.
         */
        public companion object Default : TvOS() {

            override val name: String
                get() = "tvos"

            private fun readResolve(): Any = Default

            override fun toString(): String = "TvOS"

        }
    }

    /**
     * watchOS. `OperatingSystem.WatchOS` alone is the one of the watches whose pointers have 32
     * bits.
     */
    public sealed class WatchOS : Darwin() {

        /**
         * watchOS on the watches whose pointers have 64 bits.
         */
        public data object Device : WatchOS() {

            override val name: String
                get() = "watchos-device"

            private fun readResolve(): Any = Device
        }

        /**
         * watchOS in the simulator of Xcode, which needs libraries of its own.
         */
        public data object Simulator : WatchOS() {

            override val name: String
                get() = "watchos-simulator"

            private fun readResolve(): Any = Simulator
        }

        /**
         * watchOS on the watches whose pointers have 32 bits.
         */
        public companion object Default : WatchOS() {

            override val name: String
                get() = "watchos"

            private fun readResolve(): Any = Default

            override fun toString(): String = "WatchOS"
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Linux
    ///////////////////////////////////////////////////////////////////////////

    /**
     * A system that names its libraries as Linux does.
     */
    public sealed class LinuxLike : OperatingSystem {

        final override val library: Library
            get() = Library.Linux
    }

    /**
     * Android.
     */
    public data object Android : LinuxLike() {

        override val name: String
            get() = "android"

        private fun readResolve(): Any = Android
    }

    /**
     * Linux.
     */
    public data object Linux : LinuxLike(), Host {

        override val name: String
            get() = "linux"

        private fun readResolve(): Any = Linux
    }

    ///////////////////////////////////////////////////////////////////////////
    // Windows
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Windows.
     */
    public data object Windows : Host {

        override val name: String
            get() = "windows"

        override val altName: String
            get() = "mingw"

        override val library: Library
            get() = Library.MinGw

        private fun readResolve(): Any = Windows
    }
}