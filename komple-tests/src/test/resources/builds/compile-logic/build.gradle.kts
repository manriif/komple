plugins {
    `kotlin-dsl`
}

dependencies {
    implementation(kompleLibs.kompleGradlePlugin)
}

gradlePlugin {
    plugins {
        register("demo") {
            id = "demo-tool"
            implementationClass = "DemoPlugin"
        }

        register("foreign") {
            id = "foreign-tool"
            implementationClass = "ForeignPlugin"
        }

        register("printer") {
            id = "printer-tool"
            implementationClass = "PrinterPlugin"
        }
    }
}
