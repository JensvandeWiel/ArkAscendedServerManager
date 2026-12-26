package eu.wynq.arkascendedservermanager.verification

import eu.wynq.arkascendedservermanager.appapi.server.Administration
import eu.wynq.arkascendedservermanager.appapi.server.Options
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LaunchArgumentVerifierTest {
    private fun commandLine(
        settings: Settings,
        activeMods: List<Int> = emptyList(),
    ): String {
        val args = settings.toStartupScriptArguments().toMutableList()
        args += "-mods=${activeMods.joinToString(",")}"
        val redacted = args.joinToString(" ").replace("super-secret-admin", "***")
        return "C:\\Ark\\ShooterGame\\Binaries\\Win64\\AsaApiLoader.exe $redacted"
    }

    @Test
    fun `verifies all annotated launch arguments and masks secrets`() {
        val settings =
            Settings(
                administration =
                    Administration(
                        adminPassword = "super-secret-admin",
                        activeEvent = "Easter",
                        slots = 80,
                        mods = emptyList(),
                    ),
                options =
                    Options(
                        serverGameLog = true,
                        noWildBabies = true,
                        passiveMods = listOf("111", "222"),
                    ),
            )
        val checks =
            LaunchArgumentVerifier.verify(
                settings = settings,
                commandLine = commandLine(settings, activeMods = listOf(111, 222)),
                activeMods = listOf(111, 222),
            )
        assertTrue(checks.isNotEmpty())
        assertTrue(checks.all { it.passed }, checks.filterNot { it.passed }.joinToString { it.message ?: it.option })

        val password = checks.single { it.option == "ServerAdminPassword" }
        assertEquals("***", password.expected)
        assertEquals("***", password.actual)
        assertFalse(ProbeVerificationReport(checks).render().contains("super-secret-admin"))
        assertTrue(checks.any { it.option == "ActiveMods" && it.passed })
        assertTrue(checks.any { it.option == "Easter" || it.option == "ActiveEvent" })
    }

    @Test
    fun `reports mismatched and missing launch arguments`() {
        val settings =
            Settings(
                administration = Administration(activeEvent = "Easter"),
                options = Options(serverGameLog = true, forceAllowCaveFlyers = true),
            )
        val line =
            commandLine(settings)
                .replace("ActiveEvent=Easter", "ActiveEvent=Halloween")
                .replace(" -ForceAllowCaveFlyers", "")
        val checks = LaunchArgumentVerifier.verify(settings, line, activeMods = listOf(123))
        val failedOptions = checks.filterNot { it.passed }.map { it.option }.toSet()
        assertTrue("ActiveEvent" in failedOptions, failedOptions.toString())
        assertTrue("ForceAllowCaveFlyers" in failedOptions, failedOptions.toString())
        assertTrue("ActiveMods" in failedOptions, failedOptions.toString())
    }
}
