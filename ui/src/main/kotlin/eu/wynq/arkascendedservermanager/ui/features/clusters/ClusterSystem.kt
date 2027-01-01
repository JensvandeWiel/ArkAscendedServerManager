package eu.wynq.arkascendedservermanager.ui.features.clusters

import io.github.oshai.kotlinlogging.KotlinLogging
import java.awt.Desktop
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File

private val logger = KotlinLogging.logger {}

internal fun copyToClipboard(text: String) {
    runCatching { Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null) }
        .onFailure { logger.warn(it) { "Failed to copy to the clipboard" } }
}

internal fun openFolder(path: String) {
    runCatching { Desktop.getDesktop().open(File(path)) }
        .onFailure { logger.warn(it) { "Failed to open $path" } }
}
