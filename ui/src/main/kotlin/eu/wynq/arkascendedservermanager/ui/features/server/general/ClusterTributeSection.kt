package eu.wynq.arkascendedservermanager.ui.features.server.general

import androidx.compose.runtime.Composable
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.server_details_group_cluster_tribute_options
import arkascendedservermanager.ui.generated.resources.server_details_max_tribute_dino_uploads_hint
import arkascendedservermanager.ui.generated.resources.server_details_max_tribute_dino_uploads_label
import arkascendedservermanager.ui.generated.resources.server_details_max_tribute_item_uploads_hint
import arkascendedservermanager.ui.generated.resources.server_details_max_tribute_item_uploads_label
import arkascendedservermanager.ui.generated.resources.server_details_minimum_dino_reupload_interval_hint
import arkascendedservermanager.ui.generated.resources.server_details_minimum_dino_reupload_interval_label
import arkascendedservermanager.ui.generated.resources.server_details_no_transfer_from_filtering_hint
import arkascendedservermanager.ui.generated.resources.server_details_no_transfer_from_filtering_label
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import eu.wynq.arkascendedservermanager.appapi.ini.ServerSettings
import eu.wynq.arkascendedservermanager.appapi.server.defaultValueInt
import eu.wynq.arkascendedservermanager.ui.components.FormCheckboxField
import eu.wynq.arkascendedservermanager.ui.components.FormOptionalSliderField
import eu.wynq.arkascendedservermanager.ui.components.FormSliderField
import eu.wynq.arkascendedservermanager.ui.components.SectionHeader
import eu.wynq.arkascendedservermanager.ui.components.Validated
import eu.wynq.arkascendedservermanager.ui.features.server.ServerComponent
import org.jetbrains.compose.resources.stringResource

@Composable
fun ClusterTributeSection(component: ServerComponent) {
    val model = component.model.subscribeAsState().value
    val clusterTributeOptionsGroupLabel = stringResource(Res.string.server_details_group_cluster_tribute_options)
    val noTransferFromFilteringLabel = stringResource(Res.string.server_details_no_transfer_from_filtering_label)
    val noTransferFromFilteringHint = stringResource(Res.string.server_details_no_transfer_from_filtering_hint)
    val maxTributeDinoUploadsLabel = stringResource(Res.string.server_details_max_tribute_dino_uploads_label)
    val maxTributeDinoUploadsHint = stringResource(Res.string.server_details_max_tribute_dino_uploads_hint)
    val maxTributeItemUploadsLabel = stringResource(Res.string.server_details_max_tribute_item_uploads_label)
    val maxTributeItemUploadsHint = stringResource(Res.string.server_details_max_tribute_item_uploads_hint)
    val minimumDinoReuploadIntervalLabel =
        stringResource(Res.string.server_details_minimum_dino_reupload_interval_label)
    val minimumDinoReuploadIntervalHint =
        stringResource(Res.string.server_details_minimum_dino_reupload_interval_hint)

    model.server?.run {
        SectionHeader(clusterTributeOptionsGroupLabel)
        FormCheckboxField(
            settings.options.noTransferFromFiltering,
            onCheckedChange = { newValue ->
                component.updateServerOptions {
                    it.copy(noTransferFromFiltering = newValue)
                }
            },
            label = noTransferFromFilteringLabel,
            hint = noTransferFromFilteringHint,
        )
        Validated(ServerSettings::maxTributeDinos) { error ->
            FormSliderField(
                gameUserSettings.serverSettings.maxTributeDinos,
                onValueChange = { newValue ->
                    component.updateServerGameUserSettings {
                        it.copy(serverSettings = it.serverSettings.copy(maxTributeDinos = newValue))
                    }
                },
                label = maxTributeDinoUploadsLabel,
                valueRange = 20..100,
                hint = maxTributeDinoUploadsHint,
                allowOutsideRange = true,
                showManualInput = true,
                error = error,
            )
        }
        Validated(ServerSettings::maxTributeItems) { error ->
            FormSliderField(
                gameUserSettings.serverSettings.maxTributeItems,
                onValueChange = { newValue ->
                    component.updateServerGameUserSettings {
                        it.copy(serverSettings = it.serverSettings.copy(maxTributeItems = newValue))
                    }
                },
                label = maxTributeItemUploadsLabel,
                valueRange = 50..100,
                hint = maxTributeItemUploadsHint,
                allowOutsideRange = true,
                showManualInput = true,
                error = error,
            )
        }
        Validated(ServerSettings::minimumDinoReuploadInterval) { error ->
            FormOptionalSliderField(
                value = gameUserSettings.serverSettings.minimumDinoReuploadInterval,
                onValueChange = { newValue ->
                    component.updateServerGameUserSettings {
                        it.copy(serverSettings = it.serverSettings.copy(minimumDinoReuploadInterval = newValue))
                    }
                },
                defaultValue =
                    checkNotNull(ServerSettings::minimumDinoReuploadInterval.defaultValueInt) {
                        "Missing default for minimumDinoReuploadInterval"
                    },
                label = minimumDinoReuploadIntervalLabel,
                hint = minimumDinoReuploadIntervalHint,
                valueRange = 0..86_400,
                allowOutsideRange = true,
                showManualInput = true,
                error = error,
            )
        }
    }
}
