import komple.KompleRootExtension
import komple.exec.path
import komple.exec.variable
import komple.platform.Host
import komple.registerTool
import komple.task.clearAndGetAsFile
import komple.task.hasChanged
import komple.task.install.InstallTask
import komple.task.integrity.DigestAlgorithm
import komple.tool.KompleToolPlugin
import komple.tool.configurator.DefaultKompleToolConfigurator
import komple.tool.extension.ExtensionConfigurationScope
import komple.tool.extension.HasChecksumSupport
import komple.tool.extension.HasVersionSupport
import komple.tool.extension.KompleToolExtension
import komple.tool.extension.createExtension
import komple.tool.task.DownloadTaskRegistrationScope
import komple.tool.task.ExtractTaskRegistrationScope
import komple.tool.task.InstallTaskRegistrationScope
import komple.tool.task.IntegrityTaskRegistrationScope
import komple.tool.task.checksum
import komple.tool.task.dmg
import komple.tool.task.install
import komple.tool.task.unzip
import komple.tool.task.untarGzip
import komple.tool.task.untarXz
import komple.tool.task.url
import org.gradle.api.Project
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.TaskProvider
import javax.inject.Inject

/**
 * Registers a tool that brings the sources of a C library, like the ones of a user.
 */
class DemoPlugin : KompleToolPlugin() {

    override fun configure(
        project: Project,
        komple: KompleRootExtension
    ) {
        komple.registerTool<DemoConfigurator>("Demo")
    }
}

interface DemoExtension : KompleToolExtension, HasVersionSupport, HasChecksumSupport {

    /**
     * Address of the folder that holds the archive.
     */
    val server: Property<String>
}

abstract class DemoConfigurator @Inject constructor(name: String) :
    DefaultKompleToolConfigurator<DemoExtension>(name) {

    override fun supportHost(host: Host): Boolean = true

    override fun ExtensionConfigurationScope<DemoExtension>.configureExtension(): DemoExtension =
        createExtension {
            extension.version.convention("1.0")
            extension.server.convention(project.providers.gradleProperty("demo.server"))
            extension.checksum.convention(project.providers.gradleProperty("demo.checksum"))
        }

    override fun DownloadTaskRegistrationScope<DemoExtension>.registerDownloadTask(): TaskProvider<*> {
        val type = providers.gradleProperty("demo.type").getOrElse("zip")

        return url(extension.server.zip(extension.version) { server, version ->
            "$server/demo-$version.$type"
        })
    }

    override fun IntegrityTaskRegistrationScope<DemoExtension>.registerIntegrityTask(): TaskProvider<*> =
        checksum(extension.checksum, DigestAlgorithm.SHA_256)

    override fun ExtractTaskRegistrationScope<DemoExtension>.registerExtractTask(): TaskProvider<*> =
        when (providers.gradleProperty("demo.type").getOrElse("zip")) {
            "tar.gz" -> untarGzip(true)
            "tar.xz" -> untarXz(true)

            "dmg" -> dmg({ mountPoint, outputDirectory ->
                copy {
                    from(mountPoint)
                    into(outputDirectory)
                }
            })

            else -> unzip(true)
        }

    override fun InstallTaskRegistrationScope<DemoExtension>.registerInstallTask(): TaskProvider<*> =
        install<DemoInstallTask>()

    override fun komple.exec.ShellEnvironmentBuilderScope<DemoExtension>.configureEnvironment() {
        path(installDirectory.map { it.dir("bin") })
        variable("DEMO_HOME", installDirectory)
    }
}

@CacheableTask
abstract class DemoInstallTask : InstallTask() {

    @TaskAction
    fun install() {
        if (!tracker.get().hasChanged()) {
            didWork = false
            return logger.lifecycle("Reusing the demo tool")
        }

        val directory = fileOperations.clearAndGetAsFile(outputDirectory)

        fileOperations.copy {
            from(inputDirectory)
            into(directory)
        }

        directory.resolve("installed.txt").writeText("installed")
    }
}
