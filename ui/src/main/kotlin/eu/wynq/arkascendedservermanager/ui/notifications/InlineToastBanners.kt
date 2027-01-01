package eu.wynq.arkascendedservermanager.ui.notifications

import com.rotaros.rui.components.Toast
import com.rotaros.rui.components.ToasterState
import com.rotaros.rui.components.Tone

enum class ToastBannerType(
    val tone: Tone,
) {
    INFO(Tone.Info),
    SUCCESS(Tone.Success),
    WARNING(Tone.Warning),
    ERROR(Tone.Error),
}

private const val DEFAULT_TIMEOUT_MILLIS = 3_000L

/** The app's messages, shown by the `Toaster` of the main window. */
object ToastBannerManager {
    val toaster = ToasterState()

    /** A null [timeoutMillis] keeps the message until it is closed. */
    fun show(
        type: ToastBannerType,
        text: String,
        title: String? = null,
        timeoutMillis: Long? = DEFAULT_TIMEOUT_MILLIS,
    ): Toast =
        toaster.show(
            title = title ?: text,
            description = text.takeIf { title != null },
            tone = type.tone,
            millis = timeoutMillis ?: 0L,
        )
}
