package eu.wynq.arkascendedservermanager.ui.helpers

import java.util.Locale
import kotlin.math.roundToInt

private const val BYTES_PER_GIGABYTE = 1024.0 * 1024.0 * 1024.0

internal fun formatGigabytes(bytes: Long): String = "%.1f GB".format(Locale.ROOT, bytes / BYTES_PER_GIGABYTE)

internal fun formatPercent(percent: Double): String = "${percent.roundToInt()}%"
