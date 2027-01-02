package eu.wynq.arkascendedservermanager.appapi.ini

/** True when something cannot be uploaded to or downloaded from this server. */
val ServerSettings.blocksTransfers: Boolean
    get() =
        noTributeDownloads ||
            preventDownloadDinos ||
            preventDownloadItems ||
            preventDownloadSurvivors ||
            preventUploadDinos ||
            preventUploadItems ||
            preventUploadSurvivors

fun ServerSettings.allowingTransfers(): ServerSettings =
    copy(
        noTributeDownloads = false,
        preventDownloadDinos = false,
        preventDownloadItems = false,
        preventDownloadSurvivors = false,
        preventUploadDinos = false,
        preventUploadItems = false,
        preventUploadSurvivors = false,
    )
