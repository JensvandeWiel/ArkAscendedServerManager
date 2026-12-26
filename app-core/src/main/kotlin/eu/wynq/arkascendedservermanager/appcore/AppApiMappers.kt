@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.ClusterSummaryDto
import eu.wynq.arkascendedservermanager.appapi.ServerSummaryDto
import eu.wynq.arkascendedservermanager.appapi.SettingsDto
import eu.wynq.arkascendedservermanager.core.db.models.Cluster
import eu.wynq.arkascendedservermanager.core.db.models.Server
import eu.wynq.arkascendedservermanager.core.db.models.Settings
import kotlin.uuid.ExperimentalUuidApi

fun Server.toSummaryDto(): ServerSummaryDto =
    ServerSummaryDto(
        id = id.toString(),
        profileName = profileName,
        installationLocation = installationLocation,
        map = settings.administration.map,
        serverPort = settings.administration.serverPort,
        queryPort = settings.administration.queryPort,
        rconPort = settings.administration.rconPort,
        slots = settings.administration.slots,
        asaApi = asaApi,
        clusterId = cluster?.id?.toString(),
        clusterName = cluster?.name,
    )

fun Cluster.toSummaryDto(): ClusterSummaryDto =
    ClusterSummaryDto(
        id = id.toString(),
        name = name,
        serverIds = servers.map { it.id.toString() },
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
