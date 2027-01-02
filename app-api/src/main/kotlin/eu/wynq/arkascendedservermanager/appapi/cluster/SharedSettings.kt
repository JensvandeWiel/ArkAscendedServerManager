package eu.wynq.arkascendedservermanager.appapi.cluster

import eu.wynq.arkascendedservermanager.appapi.model.Server
import kotlinx.serialization.Serializable

/**
 * The settings a cluster's members share: [keys] says which, and [template] holds their values. A member whose value
 * differs overrides it.
 */
@Serializable
data class SharedSettings(
    val keys: Set<String>,
    val template: Server,
)
