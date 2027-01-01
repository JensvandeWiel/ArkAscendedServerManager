package eu.wynq.arkascendedservermanager.appapi

/** What a new server starts with; whatever is null gets a generated name or ARK's default. */
data class NewServer(
    val name: String? = null,
    val map: String? = null,
    val installationLocation: String? = null,
)
