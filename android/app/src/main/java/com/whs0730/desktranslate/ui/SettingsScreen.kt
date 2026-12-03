package com.whs0730.desktranslate.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle
import com.whs0730.desktranslate.DEEPSEEK_MODELS
import com.whs0730.desktranslate.DeepSeekApiConfig
import com.whs0730.desktranslate.MAX_CONFIG_NAME_LENGTH
import com.whs0730.desktranslate.R
import com.whs0730.desktranslate.TranslationProvider

data class SettingsEditorState(
    val isOpen: Boolean = false,
    val editingConfigId: String? = null,
    val editingHasExistingKey: Boolean = false,
    val editingIsActive: Boolean = false,
    val name: String = "",
    val model: String = DEEPSEEK_MODELS.first().first,
    val apiKey: String = "",
)

@Composable
fun SettingsScreen(
    selectedProvider: TranslationProvider,
    configs: List<DeepSeekApiConfig>,
    editor: SettingsEditorState,
    errorMessage: String?,
    statusMessage: String?,
    onSelectProvider: (TranslationProvider) -> Unit,
    onSelectActiveConfig: (String) -> Unit,
    onOpenNewEditor: () -> Unit,
    onOpenEditEditor: (DeepSeekApiConfig) -> Unit,
    onQueueDeleteConfig: (String) -> Unit,
    onEditorNameChange: (String) -> Unit,
    onEditorModelChange: (String) -> Unit,
    onEditorKeyChange: (String) -> Unit,
    onCloseEditor: () -> Unit,
    onSaveEditorConfig: () -> Unit,
    onSaveAllSettings: () -> Unit,
    onClose: () -> Unit,
) {
    val palette = DeskTranslatePalette.colors
    val backdrop = rememberLayerBackdrop()
    val scrollState = rememberScrollState()

    LaunchedEffect(editor.isOpen) {
        if (editor.isOpen) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvasBase),
    ) {
        // 1. SOURCE LAYER (Sibling of all Liquid Glass chrome)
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
                // Top clearance below floating Liquid Glass header
                Spacer(
                    modifier = Modifier
                        .statusBarsPadding()
                        .height(86.dp),
                )

                // Category indicator pill
                Box(
                    modifier = Modifier
                        .clip(Capsule())
                        .background(palette.posBadgeBg, Capsule())
                        .border(0.8.dp, palette.posBadgeBorder, Capsule())
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.settings_tab_translation),
                        color = palette.mintAccent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Provider Selection Card
                CleanContentCard(
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Text(
                        text = stringResource(R.string.settings_provider_label),
                        color = palette.textSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    ProviderOptionRow(
                        title = stringResource(R.string.provider_mymemory_title),
                        description = stringResource(R.string.provider_mymemory_desc),
                        selected = selectedProvider == TranslationProvider.MYMEMORY,
                        onClick = { onSelectProvider(TranslationProvider.MYMEMORY) },
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    ProviderOptionRow(
                        title = stringResource(R.string.provider_deepseek_title),
                        description = stringResource(R.string.provider_deepseek_desc),
                        selected = selectedProvider == TranslationProvider.DEEPSEEK,
                        onClick = { onSelectProvider(TranslationProvider.DEEPSEEK) },
                    )
                }

                // DeepSeek Multi-Profile Section
                AnimatedVisibility(
                    visible = selectedProvider == TranslationProvider.DEEPSEEK,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    CleanContentCard(
                        modifier = Modifier.padding(top = 14.dp),
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.api_configs_caption),
                                color = palette.textSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                            )

                            GhostActionPill(
                                label = stringResource(R.string.api_config_add),
                                enabled = true,
                                onClick = onOpenNewEditor,
                                textColor = palette.mintAccent,
                            )
                        }

                        if (configs.isEmpty()) {
                            Text(
                                text = stringResource(R.string.api_config_empty),
                                color = palette.textSecondary,
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        } else {
                            val allowDelete = configs.size > 1
                            Column(
                                modifier = Modifier.padding(top = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(9.dp),
                            ) {
                                configs.forEach { config ->
                                    ApiConfigRow(
                                        config = config,
                                        allowDelete = allowDelete,
                                        onSelect = { onSelectActiveConfig(config.id) },
                                        onEdit = { onOpenEditEditor(config) },
                                        onDelete = { onQueueDeleteConfig(config.id) },
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = editor.isOpen,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically(),
                        ) {
                            InlineProfileEditor(
                                editor = editor,
                                onNameChange = onEditorNameChange,
                                onModelChange = onEditorModelChange,
                                onKeyChange = onEditorKeyChange,
                                onCancel = onCloseEditor,
                                onSave = onSaveEditorConfig,
                                modifier = Modifier.padding(top = 14.dp),
                            )
                        }
                    }
                }

                // Scroll viewport absorbs IME padding so fields scroll cleanly above the keyboard
                // while the bottom Liquid Glass action dock remains anchored at screen bottom.
                Spacer(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .imePadding()
                        .height(124.dp),
                )
            }
        }

        // 2. FLOATING APPLE MINIMAL + LIQUID GLASS TOP CHROME (Sibling surface)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to palette.canvasBase.copy(alpha = 0.94f),
                            0.74f to palette.canvasBase.copy(alpha = 0.76f),
                            1.0f to Color.Transparent,
                        ),
                    ),
                )
                .statusBarsPadding()
                .padding(start = 20.dp, end = 14.dp, top = 8.dp, bottom = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings),
                        color = palette.textPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.4).sp,
                        maxLines = 1,
                    )
                    Text(
                        text = stringResource(R.string.settings_subtitle),
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                LiquidGlassCircleButton(
                    backdrop = backdrop,
                    contentDescription = stringResource(R.string.close_settings),
                    onClick = onClose,
                    size = 42.dp,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = null,
                        tint = palette.textPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        // 3. FLOATING LIQUID GLASS BOTTOM ACTION DOCK (Anchored at bottom, unaffected by IME)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.End,
        ) {
            AnimatedVisibility(
                visible = errorMessage != null || statusMessage != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                val isError = errorMessage != null
                val msg = errorMessage ?: statusMessage.orEmpty()
                val bannerShape = remember { RoundedRectangle(14.dp) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .clip(bannerShape)
                        .background(
                            if (isError) palette.errorContainer else palette.contentSurfaceElevated,
                            bannerShape,
                        )
                        .border(
                            width = 1.dp,
                            color = if (isError) palette.error.copy(alpha = 0.30f) else palette.contentBorderActive,
                            shape = bannerShape,
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(
                                if (isError) palette.error else palette.mintIndicator,
                                CircleShape,
                            ),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = msg,
                        color = if (isError) palette.error else palette.mintAccent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LiquidGlassCapsuleButton(
                    backdrop = backdrop,
                    onClick = onClose,
                    minHeight = 50.dp,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.settings_cancel),
                        color = palette.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                LiquidGlassCapsuleButton(
                    backdrop = backdrop,
                    onClick = onSaveAllSettings,
                    tint = palette.mintGlassTint,
                    minHeight = 50.dp,
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.settings_save),
                        color = palette.mintOnGlass,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun ProviderOptionRow(
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = DeskTranslatePalette.colors
    val shape = remember { RoundedRectangle(16.dp) }
    val bgColor = if (selected) {
        palette.posBadgeBg.copy(alpha = if (palette.isDark) 0.22f else 0.16f)
    } else {
        palette.contentSurfaceSubtle
    }
    val borderColor = if (selected) palette.contentBorderActive else palette.contentBorder

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgColor, shape)
            .border(width = if (selected) 1.2.dp else 0.9.dp, color = borderColor, shape = shape)
            .semantics {
                this.selected = selected
                this.role = Role.RadioButton
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlassRadioIndicator(selected = selected)

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                color = palette.textSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
        }
    }
}

@Composable
private fun ApiConfigRow(
    config: DeepSeekApiConfig,
    allowDelete: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = DeskTranslatePalette.colors
    val shape = remember { RoundedRectangle(16.dp) }
    val bgColor = if (config.active) {
        palette.posBadgeBg.copy(alpha = if (palette.isDark) 0.22f else 0.15f)
    } else {
        palette.contentSurfaceSubtle
    }
    val borderColor = if (config.active) palette.contentBorderActive else palette.contentBorder
    val metaText = if (config.hasKey) {
        stringResource(R.string.api_config_meta_key, config.model, config.keyPreview)
    } else {
        stringResource(R.string.api_config_meta_missing, config.model)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgColor, shape)
            .border(width = if (config.active) 1.2.dp else 0.9.dp, color = borderColor, shape = shape)
            .clickable(onClick = onSelect)
            .padding(start = 13.dp, top = 11.dp, end = 8.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlassRadioIndicator(selected = config.active)

        Spacer(modifier = Modifier.width(11.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = config.name,
                color = palette.textPrimary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = metaText,
                color = palette.textSecondary,
                fontSize = 11.5.sp,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        GhostActionPill(
            label = stringResource(R.string.api_config_edit),
            enabled = true,
            onClick = onEdit,
            textColor = palette.textSecondary,
        )

        GhostActionPill(
            label = stringResource(R.string.api_config_delete),
            enabled = allowDelete,
            onClick = onDelete,
            textColor = palette.error,
        )
    }
}

@Composable
private fun InlineProfileEditor(
    editor: SettingsEditorState,
    onNameChange: (String) -> Unit,
    onModelChange: (String) -> Unit,
    onKeyChange: (String) -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = DeskTranslatePalette.colors
    val containerShape = remember { RoundedRectangle(18.dp) }
    val fieldShape = remember { RoundedRectangle(14.dp) }
    var revealKey by remember(editor.editingConfigId, editor.isOpen) { mutableStateOf(false) }

    val hintText = when {
        editor.editingConfigId == null -> stringResource(R.string.api_config_hint_new)
        editor.editingIsActive -> stringResource(R.string.api_config_hint_active)
        else -> ""
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(containerShape)
            .background(palette.contentSurfaceElevated, containerShape)
            .border(1.dp, palette.contentBorder, containerShape)
            .padding(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(
                    if (editor.editingConfigId != null) {
                        R.string.api_config_editor_edit
                    } else {
                        R.string.api_config_editor_new
                    },
                ),
                color = palette.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            if (hintText.isNotEmpty()) {
                Text(
                    text = hintText,
                    color = palette.textMuted,
                    fontSize = 12.sp,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = stringResource(R.string.api_config_name_label),
            color = palette.textSecondary,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .clip(fieldShape)
                .background(palette.contentSurfaceSubtle, fieldShape)
                .border(1.dp, palette.contentBorder, fieldShape)
                .padding(horizontal = 13.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (editor.name.isEmpty()) {
                Text(
                    text = stringResource(R.string.api_config_name_hint),
                    color = palette.textMuted,
                    fontSize = 14.5.sp,
                )
            }
            BasicTextField(
                value = editor.name,
                onValueChange = { next ->
                    onNameChange(next.take(MAX_CONFIG_NAME_LENGTH))
                },
                singleLine = true,
                textStyle = TextStyle(
                    color = palette.textPrimary,
                    fontSize = 14.5.sp,
                ),
                cursorBrush = SolidColor(palette.mintIndicator),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = stringResource(R.string.api_config_model_label),
            color = palette.textSecondary,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
        )
        Spacer(modifier = Modifier.height(6.dp))
        ModelSegmentedSelector(
            selectedModel = editor.model,
            onSelectModel = onModelChange,
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = stringResource(R.string.api_config_key_label),
            color = palette.textSecondary,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .clip(fieldShape)
                .background(palette.contentSurfaceSubtle, fieldShape)
                .border(1.dp, palette.contentBorder, fieldShape)
                .padding(start = 13.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (editor.apiKey.isEmpty()) {
                    Text(
                        text = stringResource(
                            if (editor.editingHasExistingKey) {
                                R.string.api_config_key_hint_keep
                            } else {
                                R.string.api_config_key_hint_new
                            },
                        ),
                        color = palette.textMuted,
                        fontSize = 13.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = editor.apiKey,
                    onValueChange = onKeyChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = palette.textPrimary,
                        fontSize = 14.sp,
                        fontFamily = FontFamily.Monospace,
                    ),
                    cursorBrush = SolidColor(palette.mintIndicator),
                    visualTransformation = if (revealKey) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        autoCorrectEnabled = false,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            GhostActionPill(
                label = stringResource(
                    if (revealKey) R.string.api_config_key_hide else R.string.api_config_key_show,
                ),
                enabled = true,
                onClick = { revealKey = !revealKey },
                textColor = palette.textSecondary,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.api_config_key_help),
            color = palette.textMuted,
            fontSize = 11.5.sp,
            lineHeight = 16.5.sp,
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GhostActionPill(
                label = stringResource(R.string.settings_cancel),
                enabled = true,
                onClick = onCancel,
                textColor = palette.textSecondary,
            )

            Spacer(modifier = Modifier.width(8.dp))

            val saveShape = remember { Capsule() }
            Box(
                modifier = Modifier
                    .defaultMinSize(minHeight = 40.dp)
                    .clip(saveShape)
                    .background(palette.mintGlassTint, saveShape)
                    .semantics { role = Role.Button }
                    .clickable(onClick = onSave)
                    .padding(horizontal = 18.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.api_config_save),
                    color = palette.mintOnGlass,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun ModelSegmentedSelector(
    selectedModel: String,
    onSelectModel: (String) -> Unit,
) {
    val palette = DeskTranslatePalette.colors
    val reducedMotion = LocalReducedMotion.current
    val trackShape = remember { Capsule() }
    val thumbShape = remember { Capsule() }
    val selectedIdx = DEEPSEEK_MODELS.indexOfFirst { it.first == selectedModel }.coerceAtLeast(0)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(trackShape)
            .background(palette.contentSurfaceSubtle, trackShape)
            .border(1.dp, palette.contentBorder, trackShape)
            .padding(3.dp),
    ) {
        val segmentWidth = maxWidth / DEEPSEEK_MODELS.size
        val targetOffset = segmentWidth * selectedIdx
        val animatedOffset by animateDpAsState(
            targetValue = targetOffset,
            animationSpec = if (reducedMotion) {
                spring(stiffness = 10_000f)
            } else {
                spring(dampingRatio = 0.85f, stiffness = 700f)
            },
            label = "model_thumb_offset",
        )

        Box(
            modifier = Modifier
                .offset(x = animatedOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .background(
                    brush = Brush.verticalGradient(
                        listOf(
                            palette.glassSelectionTop,
                            palette.glassSelectionBottom,
                        ),
                    ),
                    shape = thumbShape,
                )
                .border(
                    width = 0.85.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            palette.glassSelectionBorderTop,
                            palette.glassSelectionBorderBottom,
                        ),
                    ),
                    shape = thumbShape,
                ),
        )

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DEEPSEEK_MODELS.forEachIndexed { index, (modelId, label) ->
                val isSelected = index == selectedIdx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .semantics {
                            this.selected = isSelected
                            this.role = Role.Tab
                        }
                        .clickable(interactionSource = null, indication = null) {
                            onSelectModel(modelId)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) palette.mintAccent else palette.textSecondary,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassRadioIndicator(selected: Boolean) {
    val palette = DeskTranslatePalette.colors
    Box(
        modifier = Modifier
            .size(20.dp)
            .clip(CircleShape)
            .border(
                width = if (selected) 2.dp else 1.5.dp,
                color = if (selected) palette.mintIndicator else palette.textMuted.copy(alpha = 0.55f),
                shape = CircleShape,
            )
            .background(
                if (selected) palette.mintIndicator.copy(alpha = 0.14f) else Color.Transparent,
                CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .background(palette.mintIndicator, CircleShape),
            )
        }
    }
}
