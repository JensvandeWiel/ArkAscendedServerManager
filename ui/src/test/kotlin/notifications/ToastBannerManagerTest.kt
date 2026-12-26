package eu.wynq.arkascendedservermanager.ui.notifications

import org.jetbrains.jewel.ui.icons.AllIconsKeys
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class ToastBannerManagerTest {
    @BeforeTest
    fun setUp() {
        ToastBannerManager.dismissAll()
    }

    @AfterTest
    fun tearDown() {
        ToastBannerManager.dismissAll()
    }

    @Test
    fun `show assigns unique ids and replaces zero ids`() {
        val firstId = ToastBannerManager.show(ToastBannerType.INFO, "first")
        val secondId =
            ToastBannerManager.show(
                ToastBanner(id = 0L, type = ToastBannerType.WARNING, text = "second"),
            )

        assertTrue(firstId > 0L)
        assertTrue(secondId > 0L)
        assertNotEquals(firstId, secondId)
        val toasts = ToastBannerManager.toasts.value
        assertEquals(listOf(firstId, secondId), toasts.map { it.id })
        assertEquals(listOf("first", "second"), toasts.map { it.text })
        assertEquals(ToastBannerType.WARNING, toasts[1].type)
    }

    @Test
    fun `explicit ids are preserved and dismissal removes only one toast`() {
        val firstId = ToastBannerManager.show(ToastBannerType.SUCCESS, "first")
        val explicitId =
            ToastBannerManager.show(
                ToastBanner(id = 999L, type = ToastBannerType.ERROR, text = "explicit"),
            )
        assertEquals(999L, explicitId)

        ToastBannerManager.dismiss(firstId)
        val remaining = ToastBannerManager.toasts.value
        assertEquals(1, remaining.size)
        assertEquals(999L, remaining.single().id)

        ToastBannerManager.dismissAll()
        assertTrue(ToastBannerManager.toasts.value.isEmpty())
    }

    @Test
    fun `convenience overload fills defaults and action lists`() {
        val action = ToastLinkAction(label = "Open", tooltip = "Open settings")
        val iconAction = ToastIconAction(iconKey = AllIconsKeys.General.Close, contentDescription = "Close")
        val id =
            ToastBannerManager.show(
                type = ToastBannerType.INFO,
                text = "hello",
                title = "Title",
                linkActions = listOf(action),
                iconActions = listOf(iconAction),
            )

        val toast = ToastBannerManager.toasts.value.single()
        assertEquals(id, toast.id)
        assertEquals(ToastBannerType.INFO, toast.type)
        assertEquals("hello", toast.text)
        assertEquals("Title", toast.title)
        assertEquals(3000L, toast.timeoutMillis)
        assertEquals(listOf(action), toast.linkActions)
        assertEquals(listOf(iconAction), toast.iconActions)
        assertTrue(toast.showIcon)
    }
}
