import komple.exec.addEnvironments
import komple.platform.Platform
import komple.project.c.COptimization
import komple.project.c.CProject

plugins {
    alias(kompleLibs.plugins.komple)
    alias(kompleLibs.plugins.tool.androidNdk)
    alias(kompleLibs.plugins.tool.appleXcode)
    alias(kompleLibs.plugins.tool.cmake)
    alias(kompleLibs.plugins.tool.emscripten)
    alias(kompleLibs.plugins.tool.gnuSed)
    alias(kompleLibs.plugins.tool.jextract)
    alias(kompleLibs.plugins.tool.wabt)
    alias(kompleLibs.plugins.tool.zig)

    id("demo-tool")
    id("printer-tool")
    id("org.jetbrains.kotlin.multiplatform") apply false
}

komple {
    androidNdk {
        version = version.get()

        checksums {
            linux = linux.get()
            macos = macos.get()
            windows = windows.get()
        }

        compilationParams {
            minSdk = "24"
        }
    }

    appleXcode {
        compilationParams {
            versionMinMacos = "13.0"
            versionMinIos = "16.0"
            versionMinTvos = "16.0"
            versionMinWatchos = "9.0"
        }
    }

    cmake {
        version = version.get()

        checksums {
            linuxAarch64 = linuxAarch64.get()
            linuxX64 = linuxX64.get()
            macos = macos.get()
            windowsAarch64 = windowsAarch64.get()
            windowsX64 = windowsX64.get()
        }
    }

    emscripten {
        version = version.get()
        checksum = checksum.get()
        emscriptenVersion = emscriptenVersion.get()
    }

    gnuSed {
        version = version.get()

        checksums {
            linuxAarch64 = linuxAarch64.get()
            linuxX64 = linuxX64.get()
            macosAarch64 = macosAarch64.get()
            macosX64 = macosX64.get()
        }
    }

    jextract {
        version = version.get()
        jdkVersion = JavaVersion.VERSION_22

        checksums {
            linuxAarch64 = linuxAarch64.get()
            linuxX64 = linuxX64.get()
            macosAarch64 = macosAarch64.get()
            macosX64 = macosX64.get()
            windowsX64 = windowsX64.get()
        }
    }

    wabt {
        version = version.get()
        checksum = checksum.get()
    }

    zig {
        version = version.get()
        publicKey = publicKey.get()

        compilationParams {
            linuxGlibcVersionMin = "2.17"
            windowsVersionMin = "win10"
        }
    }

    demo {
        version = "1.0"
    }

    tools {
        wabt dependsOn cmake
        printer dependsOn demo

        if (host.operatingSystem.name != "macos") {
            gnuSed.disableInstallationTasks()
        }
    }

    execEnvironments {
        register("wasm") {
            addEnvironments(tools.emscripten, tools.gnuSed, tools.wabt)
        }
    }

    projects {
        register<CProject>("sample") {
            packageName = "sample"
            libraryName = "sample"
            headerFile = tools.demo.installDirectory.map { it.file("include/demo.h") }
            headerFilters.from(headerFile)
            sourceFiles.from(tools.demo.installDirectory.map { it.file("src/demo.c") })
            includeDirectories.from(tools.demo.installDirectory.map { it.dir("include") })

            definitions = mapOf("DEMO_OFFSET" to "2")
            optimization = COptimization.Level2
            compilerOptions.addAll("-g0", "-DNDEBUG")

            optimization(Platform.androidArm64, COptimization.Size)

            Platform.run {
                listOf(linuxX64, macosArm64, macosX64).forEach { platform ->
                    definition(platform) {
                        put("IS_UNIX", "1")
                    }

                    compilerOptions(platform) {
                        add("-Wall")
                    }

                    linkerOptions(platform) {
                        add("-lpthread")
                    }
                }
            }
        }
    }
}
