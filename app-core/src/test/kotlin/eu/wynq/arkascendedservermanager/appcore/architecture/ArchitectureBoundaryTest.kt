package eu.wynq.arkascendedservermanager.appcore.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.verify.assertTrue
import java.nio.file.Path
import kotlin.test.Test

class ArchitectureBoundaryTest {
    private fun projectRoot(): Path {
        val cwd = Path.of("").toAbsolutePath().normalize()
        return if (cwd.resolve("settings.gradle.kts").toFile().isFile) cwd else cwd.parent
    }

    private fun moduleMainPath(module: String): String =
        projectRoot().resolve(module).resolve("src/main/kotlin").toString()

    private fun assertNoForbiddenImports(
        module: String,
        forbiddenPrefixes: List<String>,
    ) {
        Konsist
            .scopeFromExternalDirectory(moduleMainPath(module))
            .imports
            .assertTrue(additionalMessage = "Module :$module must not import forbidden packages") { import ->
                forbiddenPrefixes.none { prefix -> import.name.startsWith(prefix) }
            }
    }

    @Test
    fun `core stays free of UI, app-core, and verification dependencies`() {
        assertNoForbiddenImports(
            module = "core",
            forbiddenPrefixes =
                listOf(
                    "androidx.compose.",
                    "org.jetbrains.compose.",
                    "java.awt.",
                    "eu.wynq.arkascendedservermanager.ui.",
                    "eu.wynq.arkascendedservermanager.appcore.",
                    "eu.wynq.arkascendedservermanager.verification.",
                ),
        )
    }

    @Test
    fun `app-api stays pure and framework-free`() {
        assertNoForbiddenImports(
            module = "app-api",
            forbiddenPrefixes =
                listOf(
                    "androidx.compose.",
                    "org.jetbrains.compose.",
                    "org.jetbrains.exposed.",
                    "java.awt.",
                    "eu.wynq.arkascendedservermanager.core.",
                    "eu.wynq.arkascendedservermanager.appcore.",
                    "eu.wynq.arkascendedservermanager.ui.",
                    "eu.wynq.arkascendedservermanager.verification.",
                ),
        )
    }

    @Test
    fun `app-core stays headless without Compose, Exposed, AWT, or UI`() {
        assertNoForbiddenImports(
            module = "app-core",
            forbiddenPrefixes =
                listOf(
                    "androidx.compose.",
                    "org.jetbrains.compose.",
                    "org.jetbrains.exposed.",
                    "java.awt.",
                    "eu.wynq.arkascendedservermanager.ui.",
                    "eu.wynq.arkascendedservermanager.verification.",
                ),
        )
    }

    @Test
    fun `ui does not access repositories, infra managers, Exposed, inisaur, or verification directly`() {
        assertNoForbiddenImports(
            module = "ui",
            forbiddenPrefixes =
                listOf(
                    "org.jetbrains.exposed.",
                    "serialization.IniSerializer",
                    "eu.wynq.arkascendedservermanager.core.db.repositories.",
                    "eu.wynq.arkascendedservermanager.core.managers.InstallManager",
                    "eu.wynq.arkascendedservermanager.core.managers.AsaApiInstallManager",
                    "eu.wynq.arkascendedservermanager.core.managers.PowerManager",
                    "eu.wynq.arkascendedservermanager.core.support.watchFileContent",
                    "eu.wynq.arkascendedservermanager.core.support.SteamCMDHelper",
                    "eu.wynq.arkascendedservermanager.verification.",
                ),
        )
    }

    @Test
    fun `ui reaches server management only through app-api`() {
        assertNoForbiddenImports(
            module = "ui",
            forbiddenPrefixes = listOf("eu.wynq.arkascendedservermanager.core."),
        )
    }

    @Test
    fun `only the ui composition root imports app-core`() {
        val compositionRoot = listOf("/ui/Main.kt", "/ui/startup/StartupCoordinator.kt")
        Konsist
            .scopeFromExternalDirectory(moduleMainPath("ui"))
            .files
            .filterNot { file -> compositionRoot.any { file.path.replace('\\', '/').endsWith(it) } }
            .assertTrue(additionalMessage = "Depend on an :app-api interface instead") { file ->
                file.imports.none { it.name.startsWith("eu.wynq.arkascendedservermanager.appcore.") }
            }
    }

    @Test
    fun `all production kotlin files use the root package prefix`() {
        listOf("core", "app-api", "app-core", "verification", "ui").forEach { module ->
            Konsist
                .scopeFromExternalDirectory(moduleMainPath(module))
                .files
                .assertTrue(
                    additionalMessage = "All files in :$module must declare eu.wynq.arkascendedservermanager.* package",
                ) { file ->
                    file.packagee?.name?.startsWith("eu.wynq.arkascendedservermanager.") == true
                }
        }
    }
}
