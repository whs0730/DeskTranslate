package com.whs0730.desktranslate.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle
import com.whs0730.desktranslate.DictionaryEntry
import com.whs0730.desktranslate.MAX_DEEPSEEK_CHARS
import com.whs0730.desktranslate.MAX_QUERY_BYTES
import com.whs0730.desktranslate.R
import com.whs0730.desktranslate.TranslationDirection
import com.whs0730.desktranslate.TranslationFailureKind
import com.whs0730.desktranslate.TranslationProvider
import com.whs0730.desktranslate.TranslationSettingsSnapshot
import com.whs0730.desktranslate.TranslationViewModel.InputValidationError
import com.whs0730.desktranslate.TranslationViewModel.UiState
import com.whs0730.desktranslate.deepSeekModelLabel
import com.whs0730.desktranslate.unicodeCharCount
import com.whs0730.desktranslate.utf8ByteCount

@Composable
fun MainScreen(
    sourceText: String,
    selectedDirection: TranslationDirection,
    settings: TranslationSettingsSnapshot,
    uiState: UiState,
    onSourceChange: (String) -> Unit,
    onClearSource: () -> Unit,
    onSelectDirection: (TranslationDirection) -> Unit,
    onTranslate: () -> Unit,
    onCopyResult: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val palette = DeskTranslatePalette.colors
    val backdrop = rememberLayerBackdrop()
    val scrollState = rememberScrollState()
    val inputFocusRequester = remember { FocusRequester() }
    var lastScrolledResult by remember { mutableStateOf<String?>(null) }
    var resultCardTopPx by remember { mutableIntStateOf(0) }

    LaunchedEffect(uiState.result) {
        val currentResult = uiState.result
        if (currentResult != null && currentResult != lastScrolledResult) {
            lastScrolledResult = currentResult
            val target = (resultCardTopPx - 24).coerceAtLeast(0)
            scrollState.animateScrollTo(target)
        } else if (currentResult == null) {
            lastScrolledResult = null
        }
    }

    LaunchedEffect(uiState.validationError) {
        if (uiState.validationError == InputValidationError.EMPTY ||
            uiState.validationError == InputValidationError.TOO_LONG_MYMEMORY ||
            uiState.validationError == InputValidationError.TOO_LONG_DEEPSEEK
        ) {
            runCatching { inputFocusRequester.requestFocus() }
        }
    }

    val providerBadgeLabel = when (settings.provider) {
        TranslationProvider.MYMEMORY -> stringResource(R.string.provider_badge_mymemory)
        TranslationProvider.DEEPSEEK -> stringResource(
            R.string.provider_badge_deepseek,
            deepSeekModelLabel(settings.activeModel).removePrefix("DeepSeek "),
        )
    }

    val statusMessage: String? = when {
        uiState.isLoading -> null
        uiState.validationError != null -> stringResource(validationMessageRes(uiState.validationError))
        uiState.error != null -> stringResource(errorMessageRes(uiState.error))
        else -> null
    }

    val directionOptions = listOf(
        stringResource(R.string.direction_auto),
        stringResource(R.string.direction_zh_to_en),
        stringResource(R.string.direction_en_to_zh),
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvasBase),
    ) {
        // 1. SOURCE LAYER (Sibling of all Liquid Glass chrome — never ancestor)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop),
        ) {
            LiquidAuroraBackdrop(darkTheme = palette.isDark)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp),
            ) {
                // Clearance below floating Liquid Glass top chrome so content scrolls cleanly under it
                Spacer(
                    modifier = Modifier
                        .statusBarsPadding()
                        .height(82.dp),
                )

                SourceInputCard(
                    sourceText = sourceText,
                    provider = settings.provider,
                    focusRequester = inputFocusRequester,
                    onSourceChange = onSourceChange,
                    onClear = onClearSource,
                )

                AnimatedVisibility(
                    visible = statusMessage != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    if (statusMessage != null) {
                        StatusAlertBanner(
                            message = statusMessage,
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                TranslationResultCard(
                    uiState = uiState,
                    selectedDirection = selectedDirection,
                    onCopy = onCopyResult,
                    modifier = Modifier.onGloballyPositioned { coords ->
                        resultCardTopPx = coords.positionInParent().y.toInt()
                    },
                )

                // Generous bottom clearance so result & dictionary entries scroll beneath the floating dock
                Spacer(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .imePadding()
                        .height(112.dp),
                )
            }
        }

        // 2. FLOATING APPLE MINIMAL + LIQUID GLASS TOP CHROME (Sibling surface)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to palette.canvasBase.copy(alpha = 0.92f),
                            0.72f to palette.canvasBase.copy(alpha = 0.72f),
                            1.0f to androidx.compose.ui.graphics.Color.Transparent,
                        ),
                    ),
                )
                .statusBarsPadding()
                .padding(start = 20.dp, end = 14.dp, top = 8.dp, bottom = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.screen_title),
                    color = palette.textPrimary,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )

                LiquidGlassHeaderPill(
                    backdrop = backdrop,
                    onClick = onOpenSettings,
                    modifier = Modifier.height(38.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(palette.mintIndicator, CircleShape),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = providerBadgeLabel,
                        color = palette.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }

                LiquidGlassCircleButton(
                    backdrop = backdrop,
                    contentDescription = stringResource(R.string.settings),
                    onClick = onOpenSettings,
                    size = 42.dp,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_settings),
                        contentDescription = null,
                        tint = palette.textPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        // 3. FLOATING LIQUID GLASS BOTTOM ACTION DOCK (Sibling surface)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LiquidGlassSegmentedControl(
                backdrop = backdrop,
                options = directionOptions,
                selectedIndex = directionToIndex(selectedDirection),
                onSelect = { index -> onSelectDirection(indexToDirection(index)) },
                enabled = !uiState.isLoading,
                height = 54.dp,
                modifier = Modifier.weight(1f),
            )

            LiquidGlassCapsuleButton(
                backdrop = backdrop,
                onClick = onTranslate,
                enabled = !uiState.isLoading,
                tint = palette.mintGlassTint,
                minHeight = 54.dp,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
            ) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = palette.mintOnGlass,
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = stringResource(R.string.translating),
                        color = palette.mintOnGlass,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.translate),
                        color = palette.mintOnGlass,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_forward),
                        contentDescription = null,
                        tint = palette.mintOnGlass,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SourceInputCard(
    sourceText: String,
    provider: TranslationProvider,
    focusRequester: FocusRequester,
    onSourceChange: (String) -> Unit,
    onClear: () -> Unit,
) {
    val palette = DeskTranslatePalette.colors
    val trimmed = sourceText.trim()
    val (counterText, overLimit) = if (provider == TranslationProvider.DEEPSEEK) {
        val chars = unicodeCharCount(trimmed)
        stringResource(R.string.char_counter, chars) to (chars > MAX_DEEPSEEK_CHARS)
    } else {
        val bytes = utf8ByteCount(trimmed)
        stringResource(R.string.byte_counter, bytes) to (bytes > MAX_QUERY_BYTES)
    }

    CleanContentCard(
        contentPadding = PaddingValues(start = 18.dp, top = 12.dp, end = 12.dp, bottom = 14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.source_title),
                color = palette.textSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )

            GhostActionPill(
                label = stringResource(R.string.clear),
                enabled = true,
                onClick = onClear,
                textColor = palette.textSecondary,
            )
        }

        HorizontalDivider(
            modifier = Modifier
                .padding(top = 4.dp, end = 6.dp),
            thickness = 0.8.dp,
            color = palette.divider,
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, end = 6.dp, bottom = 8.dp)
                .heightIn(min = 118.dp),
        ) {
            if (sourceText.isEmpty()) {
                Text(
                    text = stringResource(R.string.source_hint),
                    color = palette.textMuted,
                    fontSize = 16.5.sp,
                    lineHeight = 25.sp,
                )
            }
            BasicTextField(
                value = sourceText,
                onValueChange = onSourceChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 118.dp)
                    .focusRequester(focusRequester),
                textStyle = TextStyle(
                    color = palette.textPrimary,
                    fontSize = 16.5.sp,
                    lineHeight = 25.sp,
                    fontWeight = FontWeight.Normal,
                ),
                cursorBrush = SolidColor(palette.mintIndicator),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                ),
                minLines = 4,
                maxLines = 9,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = counterText,
                color = if (overLimit) palette.error else palette.textMuted,
                fontSize = 12.sp,
                fontWeight = if (overLimit) FontWeight.SemiBold else FontWeight.Medium,
                style = TextStyle(fontFeatureSettings = "tnum"),
            )
        }
    }
}

@Composable
private fun TranslationResultCard(
    uiState: UiState,
    selectedDirection: TranslationDirection,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = DeskTranslatePalette.colors
    val canCopy = !uiState.isLoading && !uiState.result.isNullOrBlank()
    val headerTitle = if (!uiState.isLoading && uiState.result != null) {
        stringResource(
            R.string.result_with_direction,
            directionLabel(uiState.direction ?: selectedDirection),
        )
    } else {
        stringResource(R.string.result_title)
    }

    CleanContentCard(
        modifier = modifier,
        contentPadding = PaddingValues(start = 18.dp, top = 12.dp, end = 12.dp, bottom = 18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = headerTitle,
                color = palette.textSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )

            GhostActionPill(
                label = stringResource(R.string.copy),
                enabled = canCopy,
                onClick = onCopy,
                textColor = palette.textPrimary,
            )
        }

        HorizontalDivider(
            modifier = Modifier.padding(top = 4.dp, end = 6.dp),
            thickness = 0.8.dp,
            color = palette.divider,
        )

        Spacer(modifier = Modifier.height(14.dp))

        when {
            uiState.isLoading -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .padding(top = 3.dp)
                            .size(16.dp),
                        strokeWidth = 2.dp,
                        color = palette.mintIndicator,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.result_loading),
                        color = palette.textMuted,
                        fontSize = 16.sp,
                    )
                }
            }

            uiState.result != null -> {
                val cleanAlts = remember(uiState.alternatives) {
                    uiState.alternatives.filter { it.isNotBlank() }
                }
                val cleanEntries = remember(uiState.entries) {
                    uiState.entries.filter { it.pos.isNotBlank() && it.meanings.isNotEmpty() }
                }
                val hasExtras = !uiState.phonetic.isNullOrBlank() ||
                    cleanAlts.isNotEmpty() ||
                    cleanEntries.isNotEmpty()

                SelectionContainer {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 6.dp)
                            .then(if (hasExtras) Modifier else Modifier.heightIn(min = 120.dp)),
                    ) {
                        Text(
                            text = uiState.result,
                            color = palette.textPrimary,
                            fontSize = 20.sp,
                            lineHeight = 29.sp,
                            fontWeight = FontWeight.Medium,
                        )

                        if (!uiState.phonetic.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = uiState.phonetic,
                                color = palette.textSecondary,
                                fontSize = 13.5.sp,
                                fontFamily = FontFamily.Monospace,
                            )
                        }

                        if (cleanAlts.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(
                                    R.string.result_alternatives,
                                    cleanAlts.joinToString(" · "),
                                ),
                                color = palette.textSecondary,
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp,
                            )
                        }

                        if (cleanEntries.isNotEmpty()) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 12.dp),
                                thickness = 0.8.dp,
                                color = palette.divider,
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                cleanEntries.forEach { entry ->
                                    DictionaryEntryRow(entry = entry)
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp)
                        .padding(end = 6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.result_placeholder),
                        color = palette.textMuted,
                        fontSize = 16.5.sp,
                        lineHeight = 25.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun DictionaryEntryRow(entry: DictionaryEntry) {
    val palette = DeskTranslatePalette.colors
    val badgeShape = remember { RoundedRectangle(8.dp) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 42.dp)
                .clip(badgeShape)
                .background(palette.posBadgeBg, badgeShape)
                .border(0.8.dp, palette.posBadgeBorder, badgeShape)
                .padding(horizontal = 7.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = entry.pos,
                color = palette.mintAccent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = entry.meanings.joinToString("；"),
            color = palette.textPrimary,
            fontSize = 14.5.sp,
            lineHeight = 22.sp,
            modifier = Modifier
                .weight(1f)
                .padding(top = 1.dp),
        )
    }
}

@Composable
private fun StatusAlertBanner(
    message: String,
    modifier: Modifier = Modifier,
) {
    val palette = DeskTranslatePalette.colors
    val shape = remember { RoundedRectangle(16.dp) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite }
            .clip(shape)
            .background(palette.errorContainer, shape)
            .border(1.dp, palette.error.copy(alpha = 0.28f), shape)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .background(palette.error, CircleShape),
        )
        Spacer(modifier = Modifier.width(9.dp))
        Text(
            text = message,
            color = palette.error,
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
internal fun GhostActionPill(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    textColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    val shape = remember { Capsule() }
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
            .alpha(if (enabled) 1f else 0.36f)
            .clip(shape)
            .semantics { role = Role.Button }
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

private fun directionToIndex(direction: TranslationDirection): Int = when (direction) {
    TranslationDirection.AUTO -> 0
    TranslationDirection.ZH_TO_EN -> 1
    TranslationDirection.EN_TO_ZH -> 2
}

private fun indexToDirection(index: Int): TranslationDirection = when (index) {
    1 -> TranslationDirection.ZH_TO_EN
    2 -> TranslationDirection.EN_TO_ZH
    else -> TranslationDirection.AUTO
}

@Composable
private fun directionLabel(direction: TranslationDirection): String = when (direction) {
    TranslationDirection.AUTO -> stringResource(R.string.direction_auto)
    TranslationDirection.ZH_TO_EN -> stringResource(R.string.direction_zh_to_en)
    TranslationDirection.EN_TO_ZH -> stringResource(R.string.direction_en_to_zh)
}

private fun validationMessageRes(error: InputValidationError): Int = when (error) {
    InputValidationError.EMPTY -> R.string.error_empty
    InputValidationError.TOO_LONG_MYMEMORY -> R.string.error_too_long
    InputValidationError.TOO_LONG_DEEPSEEK -> R.string.error_too_long_deepseek
    InputValidationError.USE_EN_TO_ZH -> R.string.error_direction_use_en_to_zh
    InputValidationError.USE_ZH_TO_EN -> R.string.error_direction_use_zh_to_en
    InputValidationError.MISSING_DEEPSEEK_KEY -> R.string.error_missing_api_key
}

private fun errorMessageRes(kind: TranslationFailureKind): Int = when (kind) {
    TranslationFailureKind.NETWORK -> R.string.error_network
    TranslationFailureKind.TIMEOUT -> R.string.error_timeout
    TranslationFailureKind.SERVICE -> R.string.error_service
    TranslationFailureKind.EMPTY_RESULT -> R.string.error_empty_result
    TranslationFailureKind.INVALID_RESPONSE -> R.string.error_invalid_response
    TranslationFailureKind.MISSING_API_KEY -> R.string.error_missing_api_key
    TranslationFailureKind.AUTH_INVALID -> R.string.error_auth_invalid
    TranslationFailureKind.INSUFFICIENT_BALANCE -> R.string.error_insufficient_balance
    TranslationFailureKind.RATE_LIMITED -> R.string.error_rate_limited
    TranslationFailureKind.INCOMPLETE_RESULT -> R.string.error_incomplete_result
    TranslationFailureKind.UNKNOWN -> R.string.error_unknown
}
