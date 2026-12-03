package com.whs0730.desktranslate

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.whs0730.desktranslate.ui.DeskTranslateTheme
import com.whs0730.desktranslate.ui.SettingsEditorState
import com.whs0730.desktranslate.ui.SettingsScreen

/**
 * Apple WWDC 2025 Liquid Glass settings screen mirroring desktop `settings.html`'s
 * Translation Options: choose between free MyMemory and DeepSeek (multi-profile API key management).
 */
class SettingsActivity : ComponentActivity() {

    private lateinit var repository: TranslationSettingsRepository

    private var selectedProvider by mutableStateOf(TranslationProvider.MYMEMORY)
    private var configs by mutableStateOf<List<DeepSeekApiConfig>>(emptyList())
    private var activeConfigId by mutableStateOf("")
    private val pendingDeletes = linkedSetOf<String>()
    private var editor by mutableStateOf(SettingsEditorState())
    private var errorMessage by mutableStateOf<String?>(null)
    private var statusMessage by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        repository = TranslationSettingsRepository(this)
        loadInitialSettings()

        setContent {
            DeskTranslateTheme {
                SettingsScreen(
                    selectedProvider = selectedProvider,
                    configs = configs,
                    editor = editor,
                    errorMessage = errorMessage,
                    statusMessage = statusMessage,
                    onSelectProvider = { provider ->
                        selectedProvider = provider
                        clearFeedback()
                    },
                    onSelectActiveConfig = { configId ->
                        selectActiveConfig(configId)
                    },
                    onOpenNewEditor = { openEditor(null) },
                    onOpenEditEditor = { config -> openEditor(config.id) },
                    onQueueDeleteConfig = { configId -> queueDeleteConfig(configId) },
                    onEditorNameChange = { name ->
                        editor = editor.copy(name = name)
                    },
                    onEditorModelChange = { model ->
                        editor = editor.copy(model = sanitizeDeepSeekModel(model))
                    },
                    onEditorKeyChange = { key ->
                        editor = editor.copy(apiKey = key)
                    },
                    onCloseEditor = { closeEditor() },
                    onSaveEditorConfig = { saveEditorConfig() },
                    onSaveAllSettings = { saveAllSettings() },
                    onClose = { finish() },
                )
            }
        }
    }

    private fun loadInitialSettings() {
        val snapshot = repository.load()
        selectedProvider = snapshot.provider
        applySnapshot(snapshot)
    }

    private fun applySnapshot(snapshot: TranslationSettingsSnapshot) {
        val filtered = snapshot.configs.filterNot { it.id in pendingDeletes }
        activeConfigId = if (filtered.any { it.id == activeConfigId }) {
            activeConfigId
        } else if (filtered.any { it.id == snapshot.activeConfigId }) {
            snapshot.activeConfigId
        } else {
            filtered.firstOrNull()?.id.orEmpty()
        }
        configs = filtered.map { it.copy(active = it.id == activeConfigId) }
        if (editor.editingConfigId != null && configs.none { it.id == editor.editingConfigId }) {
            closeEditor()
        }
    }

    private fun selectActiveConfig(configId: String) {
        activeConfigId = configId
        configs = configs.map { it.copy(active = it.id == configId) }
        clearFeedback()
    }

    private fun queueDeleteConfig(configId: String) {
        if (configs.size <= 1) return
        pendingDeletes.add(configId)
        configs = configs.filterNot { it.id == configId }
        if (activeConfigId == configId) {
            activeConfigId = configs.firstOrNull()?.id.orEmpty()
        }
        configs = configs.map { it.copy(active = it.id == activeConfigId) }
        if (editor.editingConfigId == configId) {
            closeEditor()
        }
        showStatus(getString(R.string.api_config_pending_delete))
    }

    private fun openEditor(configId: String?) {
        val existing = configId?.let { id -> configs.firstOrNull { it.id == id } }
        clearFeedback()
        editor = SettingsEditorState(
            isOpen = true,
            editingConfigId = existing?.id,
            editingHasExistingKey = existing?.hasKey == true,
            editingIsActive = existing?.active == true,
            name = existing?.name ?: repository.nextDefaultConfigName(configs),
            model = sanitizeDeepSeekModel(existing?.model ?: activeModelOrDefault()),
            apiKey = "",
        )
    }

    private fun closeEditor() {
        editor = SettingsEditorState(isOpen = false)
    }

    private fun saveEditorConfig() {
        val creating = editor.editingConfigId == null
        clearFeedback()
        try {
            val updated = repository.saveApiConfig(
                configId = editor.editingConfigId,
                rawName = editor.name,
                rawModel = editor.model,
                rawKey = editor.apiKey,
            )
            if (creating) {
                activeConfigId = updated.activeConfigId
            }
            applySnapshot(updated)
            closeEditor()
            showStatus(
                getString(if (creating) R.string.api_config_saved_new else R.string.api_config_saved_edit),
            )
        } catch (error: IllegalArgumentException) {
            showError(error.message ?: getString(R.string.error_unknown))
        }
    }

    private fun saveAllSettings() {
        clearFeedback()
        val active = configs.firstOrNull { it.id == activeConfigId }
        if (selectedProvider == TranslationProvider.DEEPSEEK && active?.hasKey != true) {
            showError(getString(R.string.settings_error_need_key))
            return
        }

        for (id in pendingDeletes.toList()) {
            runCatching { repository.deleteApiConfig(id) }
            pendingDeletes.remove(id)
        }
        if (activeConfigId.isNotEmpty()) {
            repository.activateConfig(activeConfigId)
        }
        repository.setProvider(selectedProvider)

        Toast.makeText(this, R.string.settings_saved, Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun activeModelOrDefault(): String =
        configs.firstOrNull { it.id == activeConfigId }?.model ?: DEFAULT_DEEPSEEK_MODEL

    private fun showError(message: String) {
        statusMessage = null
        errorMessage = message
    }

    private fun showStatus(message: String) {
        errorMessage = null
        statusMessage = message
    }

    private fun clearFeedback() {
        errorMessage = null
        statusMessage = null
    }
}
