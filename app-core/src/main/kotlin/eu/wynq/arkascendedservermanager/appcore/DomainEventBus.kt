package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.DomainEvent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Process-wide (or test-scoped) broadcast channel for typed domain events.
 * UI layers subscribe to translate events into localized toasts/banners;
 * a future daemon can forward the same stream over WebSockets/SSE.
 */
class DomainEventBus {
    private val _events = MutableSharedFlow<DomainEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<DomainEvent> = _events.asSharedFlow()

    fun emit(event: DomainEvent) {
        _events.tryEmit(event)
    }
}
