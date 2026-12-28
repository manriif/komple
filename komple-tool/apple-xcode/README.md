# Komple Tool Apple Xcode

Compiles C and C++ projects for the platforms of Apple, with the Xcode of the machine. This tool
installs nothing. Xcode must have the SDK of each platform that a project compiles for.

It runs on macOS. It compiles static libraries for macOS, iOS, tvOS and watchOS, and shared
libraries for macOS.

## Options

```kotlin
// build.gradle.kts of the root project
plugins {
    alias(kompleLibs.plugins.komple)
    alias(kompleLibs.plugins.tool.appleXcode)
}

komple {
    appleXcode {
        compilationParams {
            versionMinMacos = "13.0"
            versionMinIos = "16.0"
        }
    }
}
```

| Option                                | What it is                                                 |
|---------------------------------------|------------------------------------------------------------|
| `compilationParams.versionMinMacos`   | The oldest version of macOS that the libraries run on.     |
| `compilationParams.versionMinIos`     | The oldest version of iOS.                                 |
| `compilationParams.versionMinTvos`    | The oldest version of tvOS.                                |
| `compilationParams.versionMinWatchos` | The oldest version of watchOS.                             |

The defaults are in
[`komple.properties`](../../komple-gradle-plugin/src/main/resources/komple.properties). A module can
set its own parameters for a project.

```kotlin
// build.gradle.kts of a module
komple.projects.sqlite.apple.versionMinMacos = "14.0"
```
