package eu.wynq.arkascendedservermanager.ui.helpers

import kotlin.test.Test
import kotlin.test.assertTrue

class AppBuildInfoTest {

    @Test
    fun `build info resource exposes a non-blank version`() {
        assertTrue(AppBuildInfo.version.isNotBlank())
    }
}
