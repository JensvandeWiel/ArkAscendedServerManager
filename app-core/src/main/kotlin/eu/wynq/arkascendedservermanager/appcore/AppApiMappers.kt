@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.ClusterSummaryDto
import eu.wynq.arkascendedservermanager.appapi.SettingsDto
import eu.wynq.arkascendedservermanager.appapi.model.Cluster
import eu.wynq.arkascendedservermanager.core.db.models.Settings
import kotlin.uuid.ExperimentalUuidApi

fun Cluster.toSummaryDto(): ClusterSummaryDto =
    ClusterSummaryDto(
        id = id.toString(),
        name = name,
        serverIds = servers.map { it.id.toString() },
        gameId = gameId,
        folder = folder,
        directory = directory,
    )

fun Settings.toDto(): SettingsDto =
    SettingsDto(
        dataPath = dataPath,
        steamcmdPath = steamcmdPath,
    )

fun SettingsDto.toDomain(): Settings =
    Settings(
        dataPath = dataPath,
        steamcmdPath = steamcmdPath,
    )
