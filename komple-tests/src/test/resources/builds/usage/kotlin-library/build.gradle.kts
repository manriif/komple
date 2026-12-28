import komple.gradle.kmp.GenerateCInteropDefTask
import komple.gradle.kmp.toPlatform
import komple.project.c.CLibraryType

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    alias(kompleLibs.plugins.komple)
}

kotlin {
    listOf(androidNativeArm64(), linuxX64(), macosArm64(), mingwX64()).forEach { target ->
        checkNotNull(target.konanTarget.toPlatform())

        if (komple.projects.sample.hasCompiler(target)) {
            komple.projects.sample.createLibrary(CLibraryType.Static, target) {
                generateDefFileTaskProvider.configure {
                    dependsOn(komple.tools.demo.installTaskProvider)
                }

                excludedFunctions.add("demo_excluded")
                noStringConversion.addAll("demo_text")
                extraOpts("-Xccall-mode", "direct")
            }
        }
    }
}

tasks.register<Copy>("collectDefinitions") {
    from(
        tasks.withType<GenerateCInteropDefTask>().named { name ->
            name.endsWith("MacosArm64") || name.endsWith("LinuxX64")
        }
    )

    into(layout.buildDirectory.dir("collected"))
}
