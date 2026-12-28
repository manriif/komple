import komple.KompleRootExtension
import komple.exec.Command
import komple.exec.KompleExecTask
import komple.exec.ShellEnvironmentBuilderScope
import komple.exec.executeWithOutput
import komple.platform.Host
import komple.project.ProjectConfigurationScope
import komple.project.registerExecTask
import komple.registerTool
import komple.tool.KompleToolPlugin
import komple.tool.configurator.DefaultKompleToolConfigurator
import komple.tool.extension.ExtensionConfigurationScope
import komple.tool.extension.KompleToolExtension
import komple.tool.extension.createExtension
import org.gradle.api.Project
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction
import org.gradle.kotlin.dsl.assign
import org.gradle.work.DisableCachingByDefault
import javax.inject.Inject

/**
 * Registers a tool without an installation, which prints its environment for each project.
 */
class PrinterPlugin : KompleToolPlugin() {

    override fun configure(
        project: Project,
        komple: KompleRootExtension
    ) {
        komple.registerTool<PrinterConfigurator>("Printer")
    }
}

interface PrinterExtension : KompleToolExtension

abstract class PrinterConfigurator @Inject constructor(name: String) :
    DefaultKompleToolConfigurator<PrinterExtension>(name) {

    override fun supportHost(host: Host): Boolean = true

    override fun ExtensionConfigurationScope<PrinterExtension>.configureExtension(): PrinterExtension =
        createExtension()

    override fun ShellEnvironmentBuilderScope<PrinterExtension>.configureEnvironment() {
        command(providers.provider { Command("export ORDER=first") })
        command(providers.provider { Command("export ORDER=\$ORDER-second") })
    }

    override fun ProjectConfigurationScope<PrinterExtension>.configureProject() {
        registerExecTask<PrintTask>("print") {
            outputFile = generatedDirectory().map { it.file("environment.txt") }
        }
    }
}

@DisableCachingByDefault
abstract class PrintTask : KompleExecTask() {

    @get:OutputFile
    abstract val outputFile: RegularFileProperty

    @TaskAction
    fun print() {
        val output = newCommandExecutor().executeWithOutput("echo", "\"home=\$DEMO_HOME order=\$ORDER\"")
        outputFile.get().asFile.writeText(output)
    }
}
