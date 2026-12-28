import komple.KompleRootExtension
import komple.platform.Host
import komple.registerTool
import komple.tool.KompleToolPlugin
import komple.tool.configurator.DefaultKompleToolConfigurator
import komple.tool.extension.ExtensionConfigurationScope
import komple.tool.extension.KompleToolExtension
import komple.tool.extension.createExtension
import org.gradle.api.Project
import javax.inject.Inject

/**
 * Registers a tool that no host supports.
 */
class ForeignPlugin : KompleToolPlugin() {

    override fun configure(
        project: Project,
        komple: KompleRootExtension
    ) {
        komple.registerTool<ForeignConfigurator>("Foreign")
    }
}

interface ForeignExtension : KompleToolExtension

abstract class ForeignConfigurator @Inject constructor(name: String) :
    DefaultKompleToolConfigurator<ForeignExtension>(name) {

    override fun supportHost(host: Host): Boolean = false

    override fun ExtensionConfigurationScope<ForeignExtension>.configureExtension(): ForeignExtension =
        createExtension()
}
