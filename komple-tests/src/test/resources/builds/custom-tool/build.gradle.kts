import komple.project.c.CProject

plugins {
    alias(kompleLibs.plugins.komple)
    id("demo-tool")
    id("foreign-tool")
    id("printer-tool")
}

komple {
    demo {
        version = providers.gradleProperty("demo.version").orElse("1.0")
    }

    tools {
        printer dependsOn demo
    }

    projects {
        register<CProject>("sample") {
            headerFile = tools.demo.installDirectory.map { it.file("include/demo.h") }
            sourceFiles.from(tools.demo.installDirectory.map { it.file("src/demo.c") })
        }
    }
}
