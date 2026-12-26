@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.ClusterSummaryDto
import eu.wynq.arkascendedservermanager.appapi.PowerStateDto
import eu.wynq.arkascendedservermanager.appapi.ServerSummaryDto
import eu.wynq.arkascendedservermanager.appapi.SettingsDto
import eu.wynq.arkascendedservermanager.core.db.models.Cluster
import eu.wynq.arkascendedservermanager.core.db.models.Server
import eu.wynq.arkascendedservermanager.core.db.models.Settings
import eu.wynq.arkascendedservermanager.core.managers.PowerState
import kotlin.uuid.ExperimentalUuidApi

fun PowerState.toDto(): PowerStateDto =
    when (this) {
        PowerState.Running -> PowerStateDto.RUNNING
        PowerState.Starting -> PowerStateDto.STARTING
        PowerState.Stopped -> PowerStateDto.STOPPED
        PowerState.Unknown -> PowerStateDto.UNKNOWN
        PowerState.Stopping -> PowerStateDto.STOPPING
        PowerState.Crashed -> PowerStateDto.CRASHED
    }

fun PowerStateDto.toDomain(): PowerState =
    when (this) {
        PowerStateDto.RUNNING -> PowerState.Running
        PowerStateDto.STARTING -> PowerState.Starting
        PowerStateDto.STOPPED -> PowerState.Stopped
        PowerStateDto.UNKNOWN -> PowerState.Unknown
        PowerStateDto.STOPPING -> PowerState.Stopping
        PowerStateDto.CRASHED -> PowerState.Crashed
    }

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
