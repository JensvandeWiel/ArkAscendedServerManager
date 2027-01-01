package eu.wynq.arkascendedservermanager.ui.features.onboarding

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class OnboardingTest {
    private var remembered = 0

    @Test
    fun `finishing is remembered`() {
        val onboarding = Onboarding(show = true) { remembered++ }

        onboarding.finish()

        assertFalse(onboarding.visible.value)
        assertEquals(1, remembered)
    }

    @Test
    fun `closing it early brings it back next start`() {
        val onboarding = Onboarding(show = true) { remembered++ }

        onboarding.postpone()

        assertFalse(onboarding.visible.value)
        assertEquals(0, remembered)
    }
}
