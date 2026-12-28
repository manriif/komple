# Komple Tool Emscripten

Installs the [Emscripten SDK](https://emscripten.org/), which compiles C and C++ to WebAssembly. It
runs on macOS, Linux and Windows. Python 3 must be on the machine. From 6.0.4 on, the SDK needs at
least Python 3.10, and the one of macOS is 3.9.

## Options

```kotlin
// build.gradle.kts of the root project
plugins {
    alias(kompleLibs.plugins.komple)
    alias(kompleLibs.plugins.tool.emscripten)
}
```

| Option              | What it is                                                                         |
|---------------------|------------------------------------------------------------------------------------|
| `version`           | The version of emsdk, the installer of Emscripten.                                 |
| `checksum`          | The SHA-256 of the archive of emsdk.                                               |
| `emscriptenVersion` | The version of Emscripten that emsdk installs.                                     |

The defaults are in
[`komple.properties`](../../komple-gradle-plugin/src/main/resources/komple.properties).

## Environment

Each command runs after the `emsdk_env` script of the SDK, so it finds `emcc`, `em++` and the rest
of the tools.

`EM_CACHE` is the folder of the version in `.komple/caches/emscripten`. It starts with the system
libraries that come with the SDK. Emscripten builds the others there on their first use, like all
those for 64 bits. The installation of another version clears it.
