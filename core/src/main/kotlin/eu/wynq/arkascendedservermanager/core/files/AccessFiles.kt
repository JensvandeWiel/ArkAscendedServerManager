package eu.wynq.arkascendedservermanager.core.files

import eu.wynq.arkascendedservermanager.appapi.access.AccessKind
import eu.wynq.arkascendedservermanager.core.support.Constants
import java.nio.file.Files
import java.nio.file.Path

private const val SAVED = "ShooterGame\\Saved"

/**
 * The ID lists a server reads. Each has a sidecar with what the manager last put there, so that lines someone
 * added by hand are told apart from lines the manager has since removed.
 */
object AccessFiles {
    private fun file(
        installation: Path,
        kind: AccessKind,
    ): Path =
        when (kind) {
            AccessKind.ADMIN -> installation.resolve(SAVED).resolve("AllowedCheaterAccountIDs.txt")
            AccessKind.JOIN_WHEN_FULL ->
                installation.resolve(Constants.SERVER_BINARY_PATH).resolve("PlayersJoinNoCheckList.txt")
            AccessKind.WHITELIST ->
                installation.resolve(Constants.SERVER_BINARY_PATH).resolve("PlayersExclusiveJoinList.txt")
            // ASA's local ban file is undocumented, so bans go over RCON and only the sidecar is written.
            AccessKind.BAN -> installation.resolve(SAVED).resolve("aasm-bans.txt")
        }

    private fun sidecar(file: Path): Path = file.resolveSibling("${file.fileName}.aasm")

    private fun lines(file: Path): List<String> =
        if (Files.exists(file)) {
            Files.readAllLines(file).map { it.trim() }.filter { it.isNotEmpty() }
        } else {
            emptyList()
        }

    /** What the manager last put in the list. */
    fun managed(
        installation: Path,
        kind: AccessKind,
    ): Set<String> = lines(sidecar(file(installation, kind))).toSet()

    /** Puts [ids] in the list, keeping the lines the manager did not write. */
    fun write(
        installation: Path,
        kind: AccessKind,
        ids: Set<String>,
    ) {
        val file = file(installation, kind)
        val before = managed(installation, kind)
        val present = lines(file)
        val own = present.filter { it !in before && it !in ids }
        val wanted = own + ids.sorted()
        // An empty list is only written over a file that is already there.
        val differs = wanted != present && (wanted.isNotEmpty() || Files.exists(file))
        if (kind != AccessKind.BAN && differs) {
            Files.createDirectories(file.parent)
            Files.write(file, wanted)
        }
        if (ids != before) {
            Files.createDirectories(file.parent)
            Files.write(sidecar(file), ids.sorted())
        }
    }
}
