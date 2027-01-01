package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import com.rotaros.rui.components.Heading
import com.rotaros.rui.components.HeadingScale
import eu.wynq.arkascendedservermanager.ui.theme.Spacing

/** The page's own title; a section of the same name is not named twice. */
val LocalPageTitle = compositionLocalOf { "" }

/** The title of a group of options, set apart by the room above it. */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    if (title.equals(LocalPageTitle.current, ignoreCase = true)) return
    Heading(
        title,
        modifier.fillMaxWidth().padding(top = Spacing.large, bottom = Spacing.extraSmall),
        HeadingScale.Sm,
    )
}
