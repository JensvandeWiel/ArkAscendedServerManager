package eu.wynq.arkascendedservermanager.ui.features.root

import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import org.koin.core.context.stopKoin
import kotlin.test.Test
import kotlin.test.assertIs

class RootComponentTest {
    @Test
    fun `the first page is made before any service exists`() {
        stopKoin()

        val root = RootComponent(DefaultComponentContext(LifecycleRegistry()))

        assertIs<RootComponent.Child.Servers>(root.stack.value.active.instance)
    }
}
