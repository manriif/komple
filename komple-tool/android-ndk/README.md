# Komple Tool Android NDK

Installs the [Android NDK](https://developer.android.com/ndk) and compiles C and C++ projects for
Android with it.

It runs on macOS, Linux X64 and Windows X64. It compiles static libraries for Arm32, Arm64, X64 and
X86. The installation takes about 4 GB.

## Options

```kotlin
// build.gradle.kts of the root project
plugins {
    alias(kompleLibs.plugins.komple)
    alias(kompleLibs.plugins.tool.androidNdk)
}

komple {
    androidNdk {
        compilationParams {
            minSdk = "24"
        }
    }
}
```

| Option                                       | What it is                                                         |
|----------------------------------------------|--------------------------------------------------------------------|
| `version`                                    | The version of the NDK, with its build number, like `r30.16248370`. |
| `checksums.linux`, `macos` and `windows`     | The SHA-1 of the archive for each system.                          |
| `compilationParams.minSdk`                   | The oldest version of Android that the libraries run on.           |

Google lists the checksums in the
[manifest of its SDK manager](https://dl.google.com/android/repository/repository2-3.xml). Its
download page only gives the one of a disk image for macOS, which the tool does not use.

The defaults are in
[`komple.properties`](../../komple-gradle-plugin/src/main/resources/komple.properties). A module can
set its own parameters for a project.

```kotlin
// build.gradle.kts of a module
komple.projects.sqlite.android.minSdk = "26"
```

## Environment

`ANDROID_NDK_HOME` and `ANDROID_NDK_ROOT` are the folder of the installation. The tool adds nothing
to the `PATH`.
