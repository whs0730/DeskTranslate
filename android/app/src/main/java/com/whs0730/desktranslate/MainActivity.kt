package com.whs0730.desktranslate

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.whs0730.desktranslate.TranslationViewModel.InputValidationError
import com.whs0730.desktranslate.TranslationViewModel.UiState
import com.whs0730.desktranslate.ui.DeskTranslateTheme
import com.whs0730.desktranslate.ui.MainScreen

class MainActivity : ComponentActivity() {

    private val viewModel: TranslationViewModel by viewModels()
    private lateinit var settingsRepository: TranslationSettingsRepository
    private var currentSettings by mutableStateOf(TranslationSettingsSnapshot())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        settingsRepository = TranslationSettingsRepository(this)
        currentSettings = settingsRepository.load()

        setContent {
            DeskTranslateTheme {
                var sourceText by rememberSaveable { mutableStateOf("") }
                var selectedDirectionName by rememberSaveable {
                    mutableStateOf(TranslationDirection.AUTO.name)
                }
                val selectedDirection = runCatching {
                    TranslationDirection.valueOf(selectedDirectionName)
                }.getOrDefault(TranslationDirection.AUTO)

                var uiState by remember { mutableStateOf(viewModel.state) }

                DisposableEffect(viewModel) {
                    val observer: (UiState) -> Unit = { next -> uiState = next }
                    viewModel.attach(observer)
                    onDispose { viewModel.detach(observer) }
                }

                MainScreen(
                    sourceText = sourceText,
                    selectedDirection = selectedDirection,
                    settings = currentSettings,
                    uiState = uiState,
                    onSourceChange = { updated ->
                        if (updated != sourceText) {
                            sourceText = updated
                            viewModel.invalidate()
                        }
                    },
                    onClearSource = {
                        sourceText = ""
                        viewModel.invalidate()
                    },
                    onSelectDirection = { nextDirection ->
                        val changed = nextDirection != selectedDirection
                        selectedDirectionName = nextDirection.name
                        if (changed) {
                            viewModel.clearValidationError()
                        }
                    },
                    onTranslate = {
                        submitTranslation(sourceText, selectedDirection)
                    },
                    onCopyResult = {
                        copyTranslation()
                    },
                    onOpenSettings = {
                        startActivity(Intent(this, SettingsActivity::class.java))
                    },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        currentSettings = settingsRepository.load()
    }

    private fun submitTranslation(
        rawText: String,
        selectedDirection: TranslationDirection,
    ) {
        val text = rawText.trim()
        val requestConfig = settingsRepository.buildRequestConfig()
        when {
            text.isEmpty() -> {
                viewModel.showValidationError(InputValidationError.EMPTY)
            }

            requestConfig.provider == TranslationProvider.MYMEMORY && !isWithinQueryLimit(text) -> {
                viewModel.showValidationError(InputValidationError.TOO_LONG_MYMEMORY)
            }

            requestConfig.provider == TranslationProvider.DEEPSEEK &&
                unicodeCharCount(text) > MAX_DEEPSEEK_CHARS -> {
                viewModel.showValidationError(InputValidationError.TOO_LONG_DEEPSEEK)
            }

            else -> {
                when (validateManualDirection(text, selectedDirection)) {
                    DirectionMismatch.USE_EN_TO_ZH -> {
                        viewModel.showValidationError(InputValidationError.USE_EN_TO_ZH)
                    }

                    DirectionMismatch.USE_ZH_TO_EN -> {
                        viewModel.showValidationError(InputValidationError.USE_ZH_TO_EN)
                    }

                    null -> {
                        if (requestConfig.provider == TranslationProvider.DEEPSEEK &&
                            requestConfig.deepSeekApiKey.isNullOrBlank()
                        ) {
                            viewModel.showValidationError(InputValidationError.MISSING_DEEPSEEK_KEY)
                        } else {
                            viewModel.translate(text, selectedDirection, requestConfig)
                        }
                    }
                }
            }
        }
    }

    private fun copyTranslation() {
        val translation = viewModel.state.result ?: return
        val clipboard = getSystemService(ClipboardManager::class.java) ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.clip_label), translation))
        Toast.makeText(this, R.string.copied, Toast.LENGTH_SHORT).show()
    }
}
