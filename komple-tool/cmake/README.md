# Komple Tool CMake

Installs [CMake](https://cmake.org/) and puts `cmake` on the `PATH`. It runs on macOS, Linux and
Windows, on Arm64 and X64.

## Options

```kotlin
// build.gradle.kts of the root project
plugins {
    alias(kompleLibs.plugins.komple)
    alias(kompleLibs.plugins.tool.cmake)
}
```

| Option                                                                                | What it is                                   |
|---------------------------------------------------------------------------------------|----------------------------------------------|
| `version`                                                                             | The version of CMake.                        |
| `checksums.linuxAarch64`, `linuxX64`, `macos`, `windowsAarch64` and `windowsX64`      | The SHA-256 of the archive for each system.  |

The defaults are in
[`komple.properties`](../../komple-gradle-plugin/src/main/resources/komple.properties).
