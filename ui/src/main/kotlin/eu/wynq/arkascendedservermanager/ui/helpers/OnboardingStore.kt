package eu.wynq.arkascendedservermanager.ui.helpers

import io.github.oshai.kotlinlogging.KotlinLogging
import java.util.prefs.BackingStoreException
import java.util.prefs.Preferences

/** Whether this user has been through the window about the new look and the license. */
object OnboardingStore {
    private const val NODE = "eu/wynq/arkascendedservermanager"
    private const val KEY = "onboardingNewLookSeen"
    private val logger = KotlinLogging.logger {}

    private val preferences: Preferences by lazy { Preferences.userRoot().node(NODE) }

    fun seen(): Boolean = runCatching { preferences.getBoolean(KEY, false) }.getOrDefault(false)

    fun markSeen() {
        try {
            preferences.putBoolean(KEY, true)
            preferences.flush()
        } catch (e: BackingStoreException) {
            // The window comes back at the next start, which is all that is lost.
            logger.warn(e) { "Could not remember the onboarding" }
        }
    }
}
