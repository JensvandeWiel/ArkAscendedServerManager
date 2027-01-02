package eu.wynq.arkascendedservermanager.ui.features.server.general

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.server_details_download_dinos_label
import arkascendedservermanager.ui.generated.resources.server_details_download_items_label
import arkascendedservermanager.ui.generated.resources.server_details_download_survivors_label
import arkascendedservermanager.ui.generated.resources.server_details_enable_tribute_downloads_hint
import arkascendedservermanager.ui.generated.resources.server_details_enable_tribute_downloads_label
import arkascendedservermanager.ui.generated.resources.server_details_foreign_dino_downloads_hint
import arkascendedservermanager.ui.generated.resources.server_details_foreign_dino_downloads_label
import arkascendedservermanager.ui.generated.resources.server_details_group_transfers
import arkascendedservermanager.ui.generated.resources.server_details_override_dino_upload_expiration_label
import arkascendedservermanager.ui.generated.resources.server_details_override_item_upload_expiration_label
import arkascendedservermanager.ui.generated.resources.server_details_override_survivor_upload_expiration_label
import arkascendedservermanager.ui.generated.resources.server_details_transfers_allow
import arkascendedservermanager.ui.generated.resources.server_details_transfers_dinos
import arkascendedservermanager.ui.generated.resources.server_details_transfers_download
import arkascendedservermanager.ui.generated.resources.server_details_transfers_downloads_off
import arkascendedservermanager.ui.generated.resources.server_details_transfers_expiry
import arkascendedservermanager.ui.generated.resources.server_details_transfers_expiry_default
import arkascendedservermanager.ui.generated.resources.server_details_transfers_expiry_hint
import arkascendedservermanager.ui.generated.resources.server_details_transfers_items
import arkascendedservermanager.ui.generated.resources.server_details_transfers_survivors
import arkascendedservermanager.ui.generated.resources.server_details_transfers_upload
import arkascendedservermanager.ui.generated.resources.server_details_upload_dinos_label
import arkascendedservermanager.ui.generated.resources.server_details_upload_items_label
import arkascendedservermanager.ui.generated.resources.server_details_upload_survivors_label
import arkascendedservermanager.ui.generated.resources.transfers_allow
import arkascendedservermanager.ui.generated.resources.transfers_blocked_hint
import arkascendedservermanager.ui.generated.resources.transfers_blocked_title
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.rotaros.rui.components.Alert
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Input
import com.rotaros.rui.components.Message
import com.rotaros.rui.components.Switch
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextScale
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.components.Tone
import com.rotaros.rui.theme.ControlSize
import eu.wynq.arkascendedservermanager.appapi.ini.ServerSettings
import eu.wynq.arkascendedservermanager.appapi.ini.allowingTransfers
import eu.wynq.arkascendedservermanager.appapi.ini.blocksTransfers
import eu.wynq.arkascendedservermanager.ui.components.DataTable
import eu.wynq.arkascendedservermanager.ui.components.DataTableColumn
import eu.wynq.arkascendedservermanager.ui.components.FormCheckboxField
import eu.wynq.arkascendedservermanager.ui.components.SectionHeader
import eu.wynq.arkascendedservermanager.ui.features.server.ServerComponent
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val SECONDS_PER_MINUTE = 60
private const val NAME_WEIGHT = 1.4f
private const val EXPIRY_WEIGHT = 1.8f

/** One kind of ARK data. The INI keys say what is prevented; the table shows what is allowed. */
private class Transfer(
    val name: StringResource,
    val downloadLabel: StringResource,
    val uploadLabel: StringResource,
    val expiryLabel: StringResource,
    val preventsDownload: (ServerSettings) -> Boolean,
    val setPreventsDownload: ServerSettings.(Boolean) -> ServerSettings,
    val preventsUpload: (ServerSettings) -> Boolean,
    val setPreventsUpload: ServerSettings.(Boolean) -> ServerSettings,
    val expirySeconds: (ServerSettings) -> Int?,
    val setExpirySeconds: ServerSettings.(Int?) -> ServerSettings,
)

private val transfers =
    listOf(
        Transfer(
            Res.string.server_details_transfers_survivors,
            Res.string.server_details_download_survivors_label,
            Res.string.server_details_upload_survivors_label,
            Res.string.server_details_override_survivor_upload_expiration_label,
            { it.preventDownloadSurvivors },
            { copy(preventDownloadSurvivors = it) },
            { it.preventUploadSurvivors },
            { copy(preventUploadSurvivors = it) },
            { it.tributeCharacterExpirationSeconds },
            { copy(tributeCharacterExpirationSeconds = it) },
        ),
        Transfer(
            Res.string.server_details_transfers_items,
            Res.string.server_details_download_items_label,
            Res.string.server_details_upload_items_label,
            Res.string.server_details_override_item_upload_expiration_label,
            { it.preventDownloadItems },
            { copy(preventDownloadItems = it) },
            { it.preventUploadItems },
            { copy(preventUploadItems = it) },
            { it.tributeItemExpirationSeconds },
            { copy(tributeItemExpirationSeconds = it) },
        ),
        Transfer(
            Res.string.server_details_transfers_dinos,
            Res.string.server_details_download_dinos_label,
            Res.string.server_details_upload_dinos_label,
            Res.string.server_details_override_dino_upload_expiration_label,
            { it.preventDownloadDinos },
            { copy(preventDownloadDinos = it) },
            { it.preventUploadDinos },
            { copy(preventUploadDinos = it) },
            { it.tributeDinoExpirationSeconds },
            { copy(tributeDinoExpirationSeconds = it) },
        ),
    )

private fun ServerComponent.updateServerSettingsIni(change: ServerSettings.() -> ServerSettings) {
    updateServerGameUserSettings { it.copy(serverSettings = it.serverSettings.change()) }
}

@Composable
fun TransferSection(component: ServerComponent) {
    val settings =
        component.model
            .subscribeAsState()
            .value.server
            ?.gameUserSettings
            ?.serverSettings ?: return

    SectionHeader(stringResource(Res.string.server_details_group_transfers))
    BlockedTransfersAlert(component)
    FormCheckboxField(
        !settings.noTributeDownloads,
        onCheckedChange = { next -> component.updateServerSettingsIni { copy(noTributeDownloads = !next) } },
        label = stringResource(Res.string.server_details_enable_tribute_downloads_label),
        hint = stringResource(Res.string.server_details_enable_tribute_downloads_hint),
    )
    FormCheckboxField(
        settings.crossArkAllowForeignDinoDownloads,
        onCheckedChange = { next ->
            component.updateServerSettingsIni { copy(crossArkAllowForeignDinoDownloads = next) }
        },
        label = stringResource(Res.string.server_details_foreign_dino_downloads_label),
        hint = stringResource(Res.string.server_details_foreign_dino_downloads_hint),
        enabled = !settings.noTributeDownloads,
    )
    if (settings.noTributeDownloads) {
        Message(stringResource(Res.string.server_details_transfers_downloads_off), tone = Tone.Info)
    }
    TransferTable(component)
    Text(stringResource(Res.string.server_details_transfers_expiry_hint), variant = TextVariant.Muted)
}

/** A server in a cluster with anything blocked is usually a mistake. */
@Composable
private fun BlockedTransfersAlert(component: ServerComponent) {
    val server =
        component.model
            .subscribeAsState()
            .value.server ?: return
    if (server.cluster == null || !server.gameUserSettings.serverSettings.blocksTransfers) return
    val allow = stringResource(Res.string.transfers_allow)
    Alert(
        stringResource(Res.string.transfers_blocked_title),
        description = stringResource(Res.string.transfers_blocked_hint),
        tone = Tone.Warning,
        actions = {
            Button(
                allow,
                { component.updateServerSettingsIni { allowingTransfers() } },
                variant = ButtonVariant.Outline,
                size = ControlSize.Sm,
            )
        },
    )
}

@Composable
private fun TransferTable(component: ServerComponent) {
    @Composable
    fun settings() =
        component.model
            .subscribeAsState()
            .value.server
            ?.gameUserSettings
            ?.serverSettings

    DataTable(
        columns =
            listOf(
                DataTableColumn<Transfer>(
                    stringResource(Res.string.server_details_transfers_allow),
                    NAME_WEIGHT,
                ) { _, transfer -> Text(stringResource(transfer.name), scale = TextScale.Sm) },
                DataTableColumn(stringResource(Res.string.server_details_transfers_download), 1f) { _, transfer ->
                    val current = settings() ?: return@DataTableColumn
                    Switch(
                        checked = !transfer.preventsDownload(current),
                        onCheckedChange = { allowed ->
                            component.updateServerSettingsIni { transfer.setPreventsDownload(this, !allowed) }
                        },
                        label = stringResource(transfer.downloadLabel),
                        hideLabel = true,
                        enabled = !current.noTributeDownloads,
                        size = ControlSize.Sm,
                    )
                },
                DataTableColumn(stringResource(Res.string.server_details_transfers_upload), 1f) { _, transfer ->
                    val current = settings() ?: return@DataTableColumn
                    Switch(
                        checked = !transfer.preventsUpload(current),
                        onCheckedChange = { allowed ->
                            component.updateServerSettingsIni { transfer.setPreventsUpload(this, !allowed) }
                        },
                        label = stringResource(transfer.uploadLabel),
                        hideLabel = true,
                        size = ControlSize.Sm,
                    )
                },
                DataTableColumn(
                    stringResource(Res.string.server_details_transfers_expiry),
                    EXPIRY_WEIGHT,
                ) { _, transfer ->
                    val current = settings() ?: return@DataTableColumn
                    ExpiryInput(
                        seconds = transfer.expirySeconds(current),
                        label = stringResource(transfer.expiryLabel),
                    ) { seconds -> component.updateServerSettingsIni { transfer.setExpirySeconds(this, seconds) } }
                },
            ),
        rows = transfers,
        emptyText = "",
    )
}

@Composable
private fun ExpiryInput(
    seconds: Int?,
    label: String,
    onChange: (Int?) -> Unit,
) {
    val minutes = seconds?.div(SECONDS_PER_MINUTE)?.toString().orEmpty()
    var text by remember { mutableStateOf(minutes) }
    LaunchedEffect(minutes) { if (text.toIntOrNull()?.toString().orEmpty() != minutes) text = minutes }

    Input(
        value = text,
        onValueChange = { next ->
            text = next.filter(Char::isDigit)
            onChange(
                text
                    .toIntOrNull()
                    ?.takeIf { it <= Int.MAX_VALUE / SECONDS_PER_MINUTE }
                    ?.times(SECONDS_PER_MINUTE),
            )
        },
        label = label,
        modifier = Modifier.fillMaxWidth(),
        hideLabel = true,
        placeholder = stringResource(Res.string.server_details_transfers_expiry_default),
        size = ControlSize.Sm,
    )
}
