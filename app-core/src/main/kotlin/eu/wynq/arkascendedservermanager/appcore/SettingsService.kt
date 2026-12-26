package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.DomainEvent
import eu.wynq.arkascendedservermanager.core.db.models.Settings
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface SettingsService {
    val settings: StateFlow<Settings?>
    val error: StateFlow<String?>

    fun loadSettings()

    fun updateSettings(settings: Settings): Result<Unit>
}

class SettingsServiceImpl(
    private val repository: SettingsRepositoryPort = ExposedSettingsRepositoryPort(),
    private val eventBus: DomainEventBus = DomainEventBus(),
    loadOnInit: Boolean = true,
) : SettingsService {
    private val logger = KotlinLogging.logger {}
    private val _settings = MutableStateFlow<Settings?>(null)
    override val settings: StateFlow<Settings?> = _settings.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    override val error: StateFlow<String?> = _error.asStateFlow()

    init {
        if (loadOnInit) {
            loadSettings()
        }
    }

    override fun loadSettings() {
        repository
            .getSettings()
            .onSuccess {
                _settings.value = it
                _error.value = null
            }.onFailure { cause ->
                logger.error(cause) { "Failed to load settings" }
                _error.value = cause.message
                _settings.value = null
            }
    }

    override fun updateSettings(settings: Settings): Result<Unit> {
        val previous = _settings.value
        _settings.value = settings
        return repository
            .saveSettings(settings)
            .onSuccess {
                _error.value = null
            }.onFailure { cause ->
                // Roll back in-memory state so UI reflects what is actually persisted.
                _settings.value = previous
                logger.error(cause) { "Failed to save settings" }
                _error.value = cause.message
                eventBus.emit(DomainEvent.SettingsSaveFailed(cause.message))
            }
    }
}
