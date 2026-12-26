package eu.wynq.arkascendedservermanager.appapi

import java.nio.file.InvalidPathException
import java.nio.file.Paths

const val MAX_DEFAULT_PATH_LENGTH = 255

fun validatePath(
    path: String,
    maxLength: Int = MAX_DEFAULT_PATH_LENGTH,
): ValidationResult {
    val reason = pathProblem(path, maxLength)
    return ValidationResult(isValid = reason == null, reason = reason)
}

fun isValidPath(
    path: String,
    maxLength: Int = MAX_DEFAULT_PATH_LENGTH,
): Boolean = validatePath(path, maxLength).isValid

private fun pathProblem(
    path: String,
    maxLength: Int,
): String? =
    when {
        path.isBlank() -> "Data path cannot be blank"
        path.length > maxLength -> "Data path cannot exceed $maxLength characters"
        else ->
            try {
                if (Paths.get(path).isAbsolute) null else "Data path must be absolute"
            } catch (_: InvalidPathException) {
                "Data path is not a valid file system path"
            }
    }
