package eu.wynq.arkascendedservermanager.appapi.jobs

import eu.wynq.arkascendedservermanager.appapi.model.Server

/** One backup of a server's world. */
data class Backup(
    /** Where it is, below the backup folder. */
    val id: String,
    val takenAtMillis: Long,
    val bytes: Long,
    /** Never removed by the number of backups to keep. */
    val kept: Boolean = false,
    /** Taken on its own before another backup was restored. */
    val beforeRestore: Boolean = false,
    /** Holds several servers, as earlier versions wrote them: it can only be restored. */
    val shared: Boolean = false,
)

interface Backups {
    /** Newest first. Reads the disk. */
    fun list(server: Server): List<Backup>

    fun keep(
        backup: Backup,
        kept: Boolean,
    )

    fun delete(backup: Backup)
}
