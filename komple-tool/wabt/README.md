# Komple Tool WABT

Builds the [WebAssembly Binary Toolkit](https://github.com/WebAssembly/wabt) from its sources and
puts its tools on the `PATH`, like `wat2wasm` and `wasm2wat`. It runs on macOS and Linux, and needs
`make` and a C++ compiler.

## Options

WABT is built with CMake, which the root project adds as a dependency.

```kotlin
// build.gradle.kts of the root project
plugins {
    alias(kompleLibs.plugins.komple)
    alias(kompleLibs.plugins.tool.cmake)
    alias(kompleLibs.plugins.tool.wabt)
}

komple {
    tools {
        wabt dependsOn cmake
    }
}
```

| Option     | What it is                                     |
|------------|------------------------------------------------|
| `version`  | The version of WABT.                           |
| `checksum` | The SHA-256 of the archive of its sources.     |

The defaults are in
[`komple.properties`](../../komple-gradle-plugin/src/main/resources/komple.properties).
