package eu.wynq.arkascendedservermanager.appapi

import kotlinx.coroutines.flow.SharedFlow

interface DomainEvents {
    val events: SharedFlow<DomainEvent>
}
