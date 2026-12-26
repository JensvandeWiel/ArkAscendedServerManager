package eu.wynq.arkascendedservermanager.core.managers

import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import eu.wynq.arkascendedservermanager.core.managers.AsaApiInstallManager
import eu.wynq.arkascendedservermanager.core.support.Constants
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
class AsaApiVersionTest {
    private lateinit var root: Path

    @BeforeTest
    fun setUp() {
        root = Files.createTempDirectory("aasm-asa-api-version")
    }

    @AfterTest
    fun tearDown() {
        root.toFile().deleteRecursively()
    }

    private fun server() =
        Server(
            id = Uuid.parse("123e4567-e89b-12d3-a456-426614174000"),
            profileName = "API Test Server",
            installationLocation = root.toAbsolutePath().toString(),
            settings = Settings(),
            gameUserSettings = GameUserSettings(),
            game = Game(),
        )

    @Test
    fun `display formats tags with leading zero minor versions`() {
        assertEquals("2.03.0", AsaApiInstallManager.displayAsaApiVersion("2.03"))
        assertEquals("2.03.0", AsaApiInstallManager.displayAsaApiVersion("v2.03"))
        assertEquals("2.09.9", AsaApiInstallManager.displayAsaApiVersion("2.09.9"))
        assertEquals("2.11.0", AsaApiInstallManager.displayAsaApiVersion("2.11"))
        assertEquals("1.2.3", AsaApiInstallManager.displayAsaApiVersion("1.2.3"))
    }

    @Test
    fun `display keeps prerelease and build metadata`() {
        assertEquals("2.03.1-rc1+build.5", AsaApiInstallManager.displayAsaApiVersion("2.03.1-rc1+build.5"))
        assertEquals("2.11.0-beta", AsaApiInstallManager.displayAsaApiVersion("v2.11-beta"))
    }

    @Test
    fun `display falls back for unparseable tags`() {
        assertEquals("not-a-version", AsaApiInstallManager.displayAsaApiVersion("not-a-version"))
        assertEquals("weird", AsaApiInstallManager.displayAsaApiVersion("vweird"))
    }

    @Test
    fun `reads installed api version from the version file`() {
        val server = server()
        assertFalse(AsaApiInstallManager.isInstalled(server))
        assertNull(AsaApiInstallManager.getApiVersion(server))
        assertNull(AsaApiInstallManager.getApiVersionAsString(server))

        val versionFile = root.resolve(Constants.ASA_API_VERSION_PATH)
        Files.createDirectories(versionFile.parent)
        Files.writeString(versionFile, "2.03")

        assertTrue(AsaApiInstallManager.isInstalled(server))
        assertEquals("2.03.0", AsaApiInstallManager.getApiVersionAsString(server))
        assertEquals(
            "2.03.0",
            AsaApiInstallManager.getApiVersion(server)?.let {
                AsaApiInstallManager.displayAsaApiVersion(it)
            },
        )
    }
}
