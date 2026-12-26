package eu.wynq.arkascendedservermanager.appapi

data class ValidationResult(
    val isValid: Boolean,
    val reason: String? = null,
)
