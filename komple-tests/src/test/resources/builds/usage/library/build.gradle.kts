import komple.exec.createCommandExecutor
import komple.exec.executeWithOutput
import komple.gradle.task.track
import komple.platform.Platform
import komple.project.c.CLibraryType
import komple.task.TaskStateTracker
import komple.task.enableTracking
import komple.task.hasChanged

plugins {
    alias(kompleLibs.plugins.komple)
}

val libraries = Platform.run { listOf(linuxX64, macosArm64, macosX64) }
    .filter { komple.projects.sample.hasCompiler(it) }
    .map { komple.projects.sample.createLibrary(CLibraryType.Shared, it) }

tasks.register<Copy>("collectLibraries") {
    libraries.forEach { library ->
        dependsOn(library.compileTaskProvider)

        from(library.libraryFile) {
            into(library.compilation.platform.map { "native/${it.name}" })
        }
    }

    into(layout.buildDirectory.dir("collected"))
}

val javaBindings = komple.projects.sample.jextract.bindingGenerators.register("java") {
    options {
        headerClassName = "Demo"
        includeFunctions.add("demo_answer")
        includeConstants.add("DEMO_CONSTANT")
        includeStructs.addAll(emptyList())
    }
}

tasks.register<Copy>("collectBindings") {
    dependsOn(javaBindings.map { it.generateTaskProvider })
    from(javaBindings.flatMap { it.generateDirectory })
    into(layout.buildDirectory.dir("bindings"))
}

abstract class TrackedTask : DefaultTask() {

    @get:Internal
    abstract val tracker: Property<TaskStateTracker>

    @get:Input
    abstract val value: Property<String>

    @get:OutputFile
    abstract val outputFile: RegularFileProperty

    @TaskAction
    fun write() {
        if (tracker.get().hasChanged()) {
            outputFile.get().asFile.writeText(value.get())
        } else {
            logger.lifecycle("Nothing changed")
        }
    }
}

tasks.register<TrackedTask>("tracked") {
    track { tracker ->
        this.tracker = tracker
        tracker.enableTracking()

        value = komple.projects.sample.kProject.packageName
        outputFile = layout.buildDirectory.file("tracked.txt")
    }
}

interface Services {

    @get:Inject
    val execOperations: ExecOperations
}

tasks.register("runInWasm") {
    val requiredTools = komple.tools.run { listOf(cmake, emscripten, gnuSed, wabt) }
    val environment = komple.execEnvironments.wasm
    val services = objects.newInstance<Services>()

    dependsOn(requiredTools.map { it.installTaskProvider })

    doLast {
        val executor = environment.createCommandExecutor(services.execOperations)
        executor.executeWithOutput("emcc", "--version")
    }
}
