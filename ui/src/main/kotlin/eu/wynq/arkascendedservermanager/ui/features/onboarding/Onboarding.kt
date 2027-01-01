package eu.wynq.arkascendedservermanager.ui.features.onboarding

import com.arkivanov.decompose.value.MutableValue
import com.arkivanov.decompose.value.Value

/** Whether the onboarding window is up. [onFinished] remembers that it need not come back. */
class Onboarding(
    show: Boolean = false,
    private val onFinished: () -> Unit = {},
) {
    private val _visible = MutableValue(show)
    val visible: Value<Boolean> get() = _visible

    fun finish() {
        onFinished()
        _visible.value = false
    }

    /** Closed without finishing, so it returns at the next start. */
    fun postpone() {
        _visible.value = false
    }
}
