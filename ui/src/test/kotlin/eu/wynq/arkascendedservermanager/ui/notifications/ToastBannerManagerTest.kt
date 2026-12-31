package eu.wynq.arkascendedservermanager.ui.notifications

import com.rotaros.rui.components.Tone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ToastBannerManagerTest {
    @Test
    fun `a message without a title is the toast's title`() {
        val toast = ToastBannerManager.show(ToastBannerType.SUCCESS, "saved")

        assertEquals("saved", toast.title)
        assertNull(toast.description)
        assertEquals(Tone.Success, toast.tone)
        assertEquals(3000L, toast.millis)
        ToastBannerManager.toaster.dismiss(toast)
    }

    @Test
    fun `a titled message without a timeout stays`() {
        val toast = ToastBannerManager.show(ToastBannerType.ERROR, "details", title = "Failed", timeoutMillis = null)

        assertEquals("Failed", toast.title)
        assertEquals("details", toast.description)
        assertEquals(Tone.Error, toast.tone)
        assertEquals(0L, toast.millis)
        ToastBannerManager.toaster.dismiss(toast)
    }
}
