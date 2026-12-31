package eu.wynq.arkascendedservermanager.ui.features.root

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.StringResource

enum class PageSection {
    TOP,
    BOTTOM,
}

data class Page<T : RootComponent.Child>(
    val title: StringResource,
    val config: RootComponent.Config,
    val icon: ImageVector,
    val section: PageSection,
    val content: @Composable (child: T) -> Unit,
) {
    @Composable
    fun render(child: RootComponent.Child) {
        @Suppress("UNCHECKED_CAST")
        content(child as T)
    }
}
