package eu.wynq.arkascendedservermanager.core.support

import java.nio.file.Path

object PathHelper {
    const val ROOT_DIR_NAME = ".aasm"
    const val LOG_FILE_NAME = "app.log"
    const val DB_FILE_NAME = "app.db"

    private fun homeDir(): Path = Path.of(System.getProperty("user.home"))

    fun getAppPath(): String = homeDir().resolve(ROOT_DIR_NAME).toString()

    fun getLogFilePath(): String = homeDir().resolve(ROOT_DIR_NAME).resolve(LOG_FILE_NAME).toString()

    fun getDbFilePath(): String = homeDir().resolve(ROOT_DIR_NAME).resolve(DB_FILE_NAME).toString()
}
