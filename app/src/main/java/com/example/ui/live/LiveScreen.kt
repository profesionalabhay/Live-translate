package com.example.ui.live

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SupportedLanguages
import com.example.data.TranslationEntry
import com.example.data.TranslatorPreferences
import com.example.engine.SpeechState
import com.example.ui.components.FullscreenTranslationDialog
import com.example.ui.components.LanguagePickerSheet
import com.example.ui.components.LanguageSelectorPill
import com.example.ui.components.LiveWaveformVisualizer
import com.example.ui.components.TypeToTranslateDialog
import com.example.viewmodel.ActiveSpeaker
import com.example.viewmodel.LiveMode
import com.example.viewmodel.LiveTranscriptState
import kotlin.math.roundToInt

private enum class PickerTarget {
    NONE,
    SINGLE_SOURCE,
    SINGLE_TARGET,
    CONV_A,
    CONV_B
}

@Composable
fun LiveScreen(
    liveState: LiveTranscriptState,
    speechState: SpeechState,
    preferences: TranslatorPreferences,
    downloadedModels: Set<String>,
    downloadingModels: Set<String>,
    speakingId: String?,
    isExpanded: Boolean,
    hasMicPermission: Boolean,
    onRequestMic: (afterGranted: () -> Unit) -> Unit,
    onSetMode: (LiveMode) -> Unit,
    onSelectSource: (String) -> Unit,
    onSelectTarget: (String) -> Unit,
    onSwapSingle: () -> Unit,
    onSelectConvA: (String) -> Unit,
    onSelectConvB: (String) -> Unit,
    onSwapConv: () -> Unit,
    onToggleFlipTop: () -> Unit,
    onToggleSingleListen: () -> Unit,
    onToggleConvSpeaker: (ActiveSpeaker) -> Unit,
    onSubmitTyped: (String) -> Unit,
    onClearStage: () -> Unit,
    onDownloadPack: (String) -> Unit,
    onSpeak: (text: String, lang: String, id: String) -> Unit,
    onToggleCurrentFavorite: () -> Unit,
    onToggleEntryFavorite: (TranslationEntry) -> Unit,
    onOpenSettings: () -> Unit,
    onNotify: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var pickerTarget by remember { mutableStateOf(PickerTarget.NONE) }
    var showTypeDialog by remember { mutableStateOf(false) }
    var showFullscreen by remember { mutableStateOf(false) }
    val copiedMsg = stringResource(R.string.copied_snackbar)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        LiveHeaderBar(
            mode = liveState.mode,
            onSetMode = onSetMode,
            onOpenSettings = onOpenSettings
        )
        Spacer(modifier = Modifier.height(12.dp))

        if (liveState.mode == LiveMode.SINGLE) {
            SingleLiveLayout(
                liveState = liveState,
                speechState = speechState,
                preferences = preferences,
                downloadedModels = downloadedModels,
                downloadingModels = downloadingModels,
                speakingId = speakingId,
                isExpanded = isExpanded,
                onPickSource = { pickerTarget = PickerTarget.SINGLE_SOURCE },
                onPickTarget = { pickerTarget = PickerTarget.SINGLE_TARGET },
                onSwap = onSwapSingle,
                onMicClick = {
                    if (speechState.isListening && liveState.activeSpeaker == ActiveSpeaker.SINGLE) {
                        onToggleSingleListen()
                    } else if (hasMicPermission) {
                        onToggleSingleListen()
                    } else {
                        onRequestMic(onToggleSingleListen)
                    }
                },
                onTypeClick = { showTypeDialog = true },
                onClearClick = onClearStage,
                onDownloadPack = onDownloadPack,
                onSpeakCurrent = {
                    if (liveState.translatedText.isNotBlank()) {
                        onSpeak(liveState.translatedText, preferences.targetLang, "stage_current")
                    }
                },
                onCopyCurrent = {
                    if (liveState.translatedText.isNotBlank()) {
                        clipboard.setText(AnnotatedString(liveState.translatedText))
                        onNotify(copiedMsg)
                    }
                },
                onToggleCurrentFavorite = onToggleCurrentFavorite,
                onOpenFullscreen = {
                    if (liveState.translatedText.isNotBlank()) showFullscreen = true
                },
                onSpeakEntry = { entry ->
                    onSpeak(entry.translatedText, entry.targetLang, "feed_${entry.id}")
                },
                onCopyEntry = { entry ->
                    clipboard.setText(AnnotatedString(entry.translatedText))
                    onNotify(copiedMsg)
                },
                onToggleEntryFavorite = onToggleEntryFavorite,
                modifier = Modifier.weight(1f)
            )
        } else {
            ConversationSplitLayout(
                liveState = liveState,
                speechState = speechState,
                preferences = preferences,
                downloadedModels = downloadedModels,
                speakingId = speakingId,
                onPickLangA = { pickerTarget = PickerTarget.CONV_A },
                onPickLangB = { pickerTarget = PickerTarget.CONV_B },
                onSwapConv = onSwapConv,
                onToggleFlipTop = onToggleFlipTop,
                onMicSpeaker = { speaker ->
                    if (speechState.isListening && liveState.activeSpeaker == speaker) {
                        onToggleConvSpeaker(speaker)
                    } else if (hasMicPermission) {
                        onToggleConvSpeaker(speaker)
                    } else {
                        onRequestMic { onToggleConvSpeaker(speaker) }
                    }
                },
                onSpeak = onSpeak,
                onCopy = { text ->
                    clipboard.setText(AnnotatedString(text))
                    onNotify(copiedMsg)
                },
                modifier = Modifier.weight(1f)
            )
        }
    }

    if (pickerTarget != PickerTarget.NONE) {
        val (title, currentCode, includeAuto, onSelect) = when (pickerTarget) {
            PickerTarget.SINGLE_SOURCE -> Quad(
                stringResource(R.string.language_picker_title_source),
                preferences.sourceLang,
                true,
                onSelectSource
            )
            PickerTarget.SINGLE_TARGET -> Quad(
                stringResource(R.string.language_picker_title_target),
                preferences.targetLang,
                false,
                onSelectTarget
            )
            PickerTarget.CONV_A -> Quad(
                stringResource(R.string.speaker_a_label),
                preferences.conversationLangA,
                false,
                onSelectConvA
            )
            PickerTarget.CONV_B -> Quad(
                stringResource(R.string.speaker_b_label),
                preferences.conversationLangB,
                false,
                onSelectConvB
            )
            PickerTarget.NONE -> return
        }
        LanguagePickerSheet(
            title = title,
            selectedCode = currentCode,
            includeAutoDetect = includeAuto,
            downloadedModels = downloadedModels,
            onSelect = onSelect,
            onDismiss = { pickerTarget = PickerTarget.NONE }
        )
    }

    if (showTypeDialog) {
        TypeToTranslateDialog(
            sourceLabel = SupportedLanguages.displayName(preferences.sourceLang),
            targetLabel = SupportedLanguages.displayName(preferences.targetLang),
            onTranslate = onSubmitTyped,
            onDismiss = { showTypeDialog = false }
        )
    }

    if (showFullscreen && liveState.translatedText.isNotBlank()) {
        FullscreenTranslationDialog(
            sourceText = liveState.sourceText,
            translatedText = liveState.translatedText,
            targetLang = preferences.targetLang,
            isSpeaking = speakingId == "fullscreen_tts",
            onSpeak = {
                onSpeak(liveState.translatedText, preferences.targetLang, "fullscreen_tts")
            },
            onDismiss = { showFullscreen = false }
        )
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun LiveHeaderBar(
    mode: LiveMode,
    onSetMode: (LiveMode) -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f, fill = false)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = stringResource(R.string.live_tagline),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(modifier = Modifier.padding(3.dp)) {
                    ModeTogglePill(
                        selected = mode == LiveMode.SINGLE,
                        icon = Icons.Rounded.GraphicEq,
                        label = stringResource(R.string.mode_single),
                        onClick = { onSetMode(LiveMode.SINGLE) },
                        testTag = "mode_single_button"
                    )
                    ModeTogglePill(
                        selected = mode == LiveMode.CONVERSATION,
                        icon = Icons.Rounded.Forum,
                        label = stringResource(R.string.mode_split),
                        onClick = { onSetMode(LiveMode.CONVERSATION) },
                        testTag = "mode_split_button"
                    )
                }
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("settings_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = stringResource(R.string.cd_settings),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ModeTogglePill(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(11.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (label == "Live Mic") "Live" else "Chat",
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SingleLiveLayout(
    liveState: LiveTranscriptState,
    speechState: SpeechState,
    preferences: TranslatorPreferences,
    downloadedModels: Set<String>,
    downloadingModels: Set<String>,
    speakingId: String?,
    isExpanded: Boolean,
    onPickSource: () -> Unit,
    onPickTarget: () -> Unit,
    onSwap: () -> Unit,
    onMicClick: () -> Unit,
    onTypeClick: () -> Unit,
    onClearClick: () -> Unit,
    onDownloadPack: (String) -> Unit,
    onSpeakCurrent: () -> Unit,
    onCopyCurrent: () -> Unit,
    onToggleCurrentFavorite: () -> Unit,
    onOpenFullscreen: () -> Unit,
    onSpeakEntry: (TranslationEntry) -> Unit,
    onCopyEntry: (TranslationEntry) -> Unit,
    onToggleEntryFavorite: (TranslationEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val isListening = speechState.isListening && liveState.activeSpeaker == ActiveSpeaker.SINGLE
    val sourceReady = preferences.sourceLang == SupportedLanguages.AUTO_DETECT ||
        preferences.sourceLang in downloadedModels
    val targetReady = preferences.targetLang in downloadedModels
    val missingLangCode = when {
        !targetReady -> preferences.targetLang
        !sourceReady -> preferences.sourceLang
        else -> null
    }
    val missingDownloading = missingLangCode != null && missingLangCode in downloadingModels

    if (isExpanded) {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1.15f)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LanguagePairBar(
                    sourceLang = preferences.sourceLang,
                    targetLang = preferences.targetLang,
                    sourceReady = sourceReady,
                    targetReady = targetReady,
                    onPickSource = onPickSource,
                    onPickTarget = onPickTarget,
                    onSwap = onSwap
                )
                HeroStageCard(
                    liveState = liveState,
                    speechState = speechState,
                    isListening = isListening,
                    preferences = preferences,
                    missingLangCode = missingLangCode,
                    missingDownloading = missingDownloading,
                    isSpeakingCurrent = speakingId == "stage_current",
                    onDownloadPack = onDownloadPack,
                    onSpeakCurrent = onSpeakCurrent,
                    onCopyCurrent = onCopyCurrent,
                    onToggleCurrentFavorite = onToggleCurrentFavorite,
                    onOpenFullscreen = onOpenFullscreen,
                    onClearClick = onClearClick,
                    modifier = Modifier.weight(1f)
                )
                LiveMicDock(
                    isListening = isListening,
                    rmsLevel = speechState.rmsLevel,
                    continuousListening = preferences.continuousListening,
                    onMicClick = onMicClick,
                    onTypeClick = onTypeClick
                )
            }
            Column(
                modifier = Modifier
                    .weight(0.85f)
                    .fillMaxSize()
            ) {
                SessionFeedSection(
                    entries = liveState.sessionFeed,
                    speakingId = speakingId,
                    onSpeakEntry = onSpeakEntry,
                    onCopyEntry = onCopyEntry,
                    onToggleFavorite = onToggleEntryFavorite
                )
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LanguagePairBar(
                sourceLang = preferences.sourceLang,
                targetLang = preferences.targetLang,
                sourceReady = sourceReady,
                targetReady = targetReady,
                onPickSource = onPickSource,
                onPickTarget = onPickTarget,
                onSwap = onSwap
            )

            HeroStageCard(
                liveState = liveState,
                speechState = speechState,
                isListening = isListening,
                preferences = preferences,
                missingLangCode = missingLangCode,
                missingDownloading = missingDownloading,
                isSpeakingCurrent = speakingId == "stage_current",
                onDownloadPack = onDownloadPack,
                onSpeakCurrent = onSpeakCurrent,
                onCopyCurrent = onCopyCurrent,
                onToggleCurrentFavorite = onToggleCurrentFavorite,
                onOpenFullscreen = onOpenFullscreen,
                onClearClick = onClearClick,
                modifier = Modifier.weight(1f, fill = true)
            )

            if (liveState.sessionFeed.isNotEmpty()) {
                SessionFeedCompactStrip(
                    entries = liveState.sessionFeed.take(3),
                    speakingId = speakingId,
                    onSpeakEntry = onSpeakEntry,
                    onCopyEntry = onCopyEntry,
                    onToggleFavorite = onToggleEntryFavorite
                )
            }

            LiveMicDock(
                isListening = isListening,
                rmsLevel = speechState.rmsLevel,
                continuousListening = preferences.continuousListening,
                onMicClick = onMicClick,
                onTypeClick = onTypeClick
            )
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
private fun LanguagePairBar(
    sourceLang: String,
    targetLang: String,
    sourceReady: Boolean,
    targetReady: Boolean,
    onPickSource: () -> Unit,
    onPickTarget: () -> Unit,
    onSwap: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LanguageSelectorPill(
            languageCode = sourceLang,
            isPackInstalled = sourceReady,
            onClick = onPickSource,
            accentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
            testTag = "source_language_pill"
        )
        FilledTonalIconButton(
            onClick = onSwap,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            ),
            modifier = Modifier.testTag("swap_languages_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.SwapHoriz,
                contentDescription = stringResource(R.string.cd_swap_languages),
                tint = MaterialTheme.colorScheme.primary
            )
        }
        LanguageSelectorPill(
            languageCode = targetLang,
            isPackInstalled = targetReady,
            onClick = onPickTarget,
            accentColor = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.weight(1f),
            testTag = "target_language_pill"
        )
    }
}

@Composable
private fun HeroStageCard(
    liveState: LiveTranscriptState,
    speechState: SpeechState,
    isListening: Boolean,
    preferences: TranslatorPreferences,
    missingLangCode: String?,
    missingDownloading: Boolean,
    isSpeakingCurrent: Boolean,
    onDownloadPack: (String) -> Unit,
    onSpeakCurrent: () -> Unit,
    onCopyCurrent: () -> Unit,
    onToggleCurrentFavorite: () -> Unit,
    onOpenFullscreen: () -> Unit,
    onClearClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeAccent = if (isListening) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
    val borderColor = if (isListening) {
        MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (isListening) 1.5.dp else 1.dp, borderColor),
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 240.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            activeAccent.copy(alpha = if (isListening) 0.08f else 0.04f),
                            Color.Transparent,
                            MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.5f)
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Status Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val badgeColor = when {
                            isListening -> MaterialTheme.colorScheme.secondary
                            missingLangCode == null -> MaterialTheme.colorScheme.tertiary
                            else -> MaterialTheme.colorScheme.primary
                        }
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(badgeColor)
                        )
                        val statusLabel = when {
                            liveState.isDownloadingNeededPack -> stringResource(R.string.downloading_needed_pack)
                            isListening -> stringResource(R.string.listening_now)
                            liveState.isTranslating -> stringResource(R.string.translating_now)
                            missingLangCode == null -> stringResource(R.string.offline_ready)
                            else -> stringResource(R.string.pack_needed)
                        }
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = badgeColor
                        )
                        if (liveState.detectedSourceLang != null &&
                            preferences.sourceLang == SupportedLanguages.AUTO_DETECT
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                            ) {
                                val conf = liveState.detectionConfidence?.let { " ${(it * 100).roundToInt()}%" } ?: ""
                                Text(
                                    text = "${SupportedLanguages.isoLabel(liveState.detectedSourceLang)}$conf",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    if (missingLangCode != null && !liveState.isDownloadingNeededPack) {
                        Surface(
                            onClick = { onDownloadPack(missingLangCode) },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .testTag("hero_download_pack_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (missingDownloading) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(13.dp),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudDownload,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    text = "${stringResource(R.string.download_pack_cta)} ${SupportedLanguages.isoLabel(missingLangCode)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    } else if (missingLangCode == null && liveState.sourceText.isEmpty() && !isListening) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDone,
                            contentDescription = stringResource(R.string.offline_ready),
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Transcript & Translation Area
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = true)
                        .padding(vertical = 12.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    if (liveState.sourceText.isBlank() && liveState.translatedText.isBlank()) {
                        LiveWaveformVisualizer(
                            isActive = isListening,
                            rmsLevel = speechState.rmsLevel,
                            color = activeAccent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .padding(horizontal = 12.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (isListening) {
                                stringResource(R.string.listening_now)
                            } else {
                                stringResource(R.string.tap_mic_prompt)
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    } else {
                        Text(
                            text = liveState.sourceText,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(activeAccent.copy(alpha = 0.55f))
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        if (liveState.isTranslating && liveState.translatedText.isBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.translating_now),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            Text(
                                text = liveState.translatedText.ifBlank { "…" },
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 6,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isListening) {
                            Spacer(modifier = Modifier.height(14.dp))
                            LiveWaveformVisualizer(
                                isActive = true,
                                rmsLevel = speechState.rmsLevel,
                                color = activeAccent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(26.dp)
                            )
                        }
                    }
                }

                // Bottom Action Rail
                AnimatedVisibility(
                    visible = liveState.sourceText.isNotBlank() || liveState.translatedText.isNotBlank(),
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onSpeakCurrent,
                                modifier = Modifier.testTag("hero_speak_button")
                            ) {
                                Icon(
                                    imageVector = if (isSpeakingCurrent) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = stringResource(R.string.cd_speak_translation),
                                    tint = if (isSpeakingCurrent) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = onCopyCurrent,
                                modifier = Modifier.testTag("hero_copy_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = stringResource(R.string.cd_copy_text),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = onToggleCurrentFavorite,
                                enabled = liveState.lastSavedEntryId != null,
                                modifier = Modifier.testTag("hero_favorite_button")
                            ) {
                                Icon(
                                    imageVector = if (liveState.lastSavedFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = if (liveState.lastSavedFavorite) stringResource(R.string.cd_unbookmark_translation) else stringResource(R.string.cd_bookmark_translation),
                                    tint = if (liveState.lastSavedFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = onOpenFullscreen,
                                modifier = Modifier.testTag("hero_fullscreen_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OpenInFull,
                                    contentDescription = stringResource(R.string.cd_fullscreen_card),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(
                            onClick = onClearClick,
                            modifier = Modifier.testTag("hero_clear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = stringResource(R.string.cd_clear_text),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveMicDock(
    isListening: Boolean,
    rmsLevel: Float,
    continuousListening: Boolean,
    onMicClick: () -> Unit,
    onTypeClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "mic_pulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        FilledTonalIconButton(
            onClick = onTypeClick,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            ),
            modifier = Modifier
                .size(52.dp)
                .testTag("type_input_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Keyboard,
                contentDescription = stringResource(R.string.cd_type_input),
                tint = MaterialTheme.colorScheme.onSurface
            )
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(92.dp)
        ) {
            if (isListening) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .scale(pulse + rmsLevel * 0.16f)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f))
                )
            }
            Surface(
                onClick = onMicClick,
                shape = CircleShape,
                color = if (isListening) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                shadowElevation = if (isListening) 10.dp else 4.dp,
                modifier = Modifier
                    .size(72.dp)
                    .testTag("live_mic_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = if (isListening) stringResource(R.string.cd_stop_listening) else stringResource(R.string.cd_start_listening),
                        tint = if (isListening) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (continuousListening) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
            modifier = Modifier.widthIn(min = 52.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (continuousListening) "AUTO" else "1-SHOT",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (continuousListening) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (continuousListening) "Loop" else "Tap",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SessionFeedCompactStrip(
    entries: List<TranslationEntry>,
    speakingId: String?,
    onSpeakEntry: (TranslationEntry) -> Unit,
    onCopyEntry: (TranslationEntry) -> Unit,
    onToggleFavorite: (TranslationEntry) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = stringResource(R.string.session_feed_title).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        entries.forEach { entry ->
            SessionMiniCard(
                entry = entry,
                isSpeaking = speakingId == "feed_${entry.id}",
                onSpeak = { onSpeakEntry(entry) },
                onCopy = { onCopyEntry(entry) },
                onToggleFavorite = { onToggleFavorite(entry) }
            )
        }
    }
}

@Composable
private fun SessionFeedSection(
    entries: List<TranslationEntry>,
    speakingId: String?,
    onSpeakEntry: (TranslationEntry) -> Unit,
    onCopyEntry: (TranslationEntry) -> Unit,
    onToggleFavorite: (TranslationEntry) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = stringResource(R.string.session_feed_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(10.dp))
        if (entries.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.history_empty_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(20.dp)
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(entries, key = { it.id }) { entry ->
                    SessionMiniCard(
                        entry = entry,
                        isSpeaking = speakingId == "feed_${entry.id}",
                        onSpeak = { onSpeakEntry(entry) },
                        onCopy = { onCopyEntry(entry) },
                        onToggleFavorite = { onToggleFavorite(entry) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SessionMiniCard(
    entry: TranslationEntry,
    isSpeaking: Boolean,
    onSpeak: () -> Unit,
    onCopy: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCopy)
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${SupportedLanguages.isoLabel(entry.sourceLang)} → ${SupportedLanguages.isoLabel(entry.targetLang)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = entry.translatedText,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.sourceText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onSpeak) {
                Icon(
                    imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = stringResource(R.string.cd_speak_translation),
                    tint = if (isSpeaking) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (entry.isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = stringResource(R.string.cd_bookmark_translation),
                    tint = if (entry.isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun ConversationSplitLayout(
    liveState: LiveTranscriptState,
    speechState: SpeechState,
    preferences: TranslatorPreferences,
    downloadedModels: Set<String>,
    speakingId: String?,
    onPickLangA: () -> Unit,
    onPickLangB: () -> Unit,
    onSwapConv: () -> Unit,
    onToggleFlipTop: () -> Unit,
    onMicSpeaker: (ActiveSpeaker) -> Unit,
    onSpeak: (String, String, String) -> Unit,
    onCopy: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Speaker B (Top, optionally rotated 180° for face-to-face)
        SpeakerPanel(
            speakerLabel = stringResource(R.string.speaker_b_label),
            langCode = preferences.conversationLangB,
            isPackReady = preferences.conversationLangB in downloadedModels,
            isListening = speechState.isListening && liveState.activeSpeaker == ActiveSpeaker.SPEAKER_B,
            rmsLevel = speechState.rmsLevel,
            ownText = liveState.speakerBSource,
            receivedTranslation = liveState.speakerATranslated,
            accentColor = MaterialTheme.colorScheme.secondary,
            rotated = preferences.flipTopCard,
            isSpeaking = speakingId == "conv_b",
            onPickLanguage = onPickLangB,
            onMicClick = { onMicSpeaker(ActiveSpeaker.SPEAKER_B) },
            onSpeak = {
                if (liveState.speakerATranslated.isNotBlank()) {
                    onSpeak(liveState.speakerATranslated, preferences.conversationLangB, "conv_b")
                }
            },
            onCopy = {
                if (liveState.speakerATranslated.isNotBlank()) onCopy(liveState.speakerATranslated)
            },
            modifier = Modifier.weight(1f),
            micTestTag = "speaker_b_mic_button"
        )

        // Center Divider Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            TextButton(
                onClick = onToggleFlipTop,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ScreenRotation,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.flip_speaker_b))
            }
            Spacer(modifier = Modifier.width(12.dp))
            FilledTonalIconButton(onClick = onSwapConv) {
                Icon(
                    imageVector = Icons.Rounded.SwapHoriz,
                    contentDescription = stringResource(R.string.cd_swap_languages)
                )
            }
        }

        // Speaker A (Bottom)
        SpeakerPanel(
            speakerLabel = stringResource(R.string.speaker_a_label),
            langCode = preferences.conversationLangA,
            isPackReady = preferences.conversationLangA in downloadedModels,
            isListening = speechState.isListening && liveState.activeSpeaker == ActiveSpeaker.SPEAKER_A,
            rmsLevel = speechState.rmsLevel,
            ownText = liveState.speakerASource,
            receivedTranslation = liveState.speakerBTranslated,
            accentColor = MaterialTheme.colorScheme.primary,
            rotated = false,
            isSpeaking = speakingId == "conv_a",
            onPickLanguage = onPickLangA,
            onMicClick = { onMicSpeaker(ActiveSpeaker.SPEAKER_A) },
            onSpeak = {
                if (liveState.speakerBTranslated.isNotBlank()) {
                    onSpeak(liveState.speakerBTranslated, preferences.conversationLangA, "conv_a")
                }
            },
            onCopy = {
                if (liveState.speakerBTranslated.isNotBlank()) onCopy(liveState.speakerBTranslated)
            },
            modifier = Modifier.weight(1f),
            micTestTag = "speaker_a_mic_button"
        )
    }
}

@Composable
private fun SpeakerPanel(
    speakerLabel: String,
    langCode: String,
    isPackReady: Boolean,
    isListening: Boolean,
    rmsLevel: Float,
    ownText: String,
    receivedTranslation: String,
    accentColor: Color,
    rotated: Boolean,
    isSpeaking: Boolean,
    onPickLanguage: () -> Unit,
    onMicClick: () -> Unit,
    onSpeak: () -> Unit,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier,
    micTestTag: String
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isListening) 2.dp else 1.dp,
            color = if (isListening) accentColor else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .fillMaxWidth()
            .rotate(if (rotated) 180f else 0f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(accentColor.copy(alpha = if (isListening) 0.08f else 0.03f))
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LanguageSelectorPill(
                    languageCode = langCode,
                    isPackInstalled = isPackReady,
                    onClick = onPickLanguage,
                    accentColor = accentColor,
                    testTag = "${micTestTag}_lang_pill"
                )
                Row {
                    if (receivedTranslation.isNotBlank()) {
                        IconButton(onClick = onSpeak) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = stringResource(R.string.cd_speak_translation),
                                tint = accentColor
                            )
                        }
                        IconButton(onClick = onCopy) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.cd_copy_text),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                if (receivedTranslation.isNotBlank()) {
                    Text(
                        text = receivedTranslation,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (ownText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = ownText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (receivedTranslation.isBlank() && ownText.isBlank()) {
                    Text(
                        text = if (isListening) stringResource(R.string.listening_now) else "$speakerLabel · ${stringResource(R.string.tap_to_speak)}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LiveWaveformVisualizer(
                    isActive = isListening,
                    rmsLevel = rmsLevel,
                    color = accentColor,
                    modifier = Modifier
                        .weight(1f)
                        .height(30.dp)
                        .padding(end = 12.dp)
                )
                Surface(
                    onClick = onMicClick,
                    shape = CircleShape,
                    color = accentColor,
                    modifier = Modifier
                        .size(56.dp)
                        .testTag(micTestTag)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = if (isListening) stringResource(R.string.cd_stop_listening) else stringResource(R.string.cd_start_listening),
                            tint = if (accentColor == MaterialTheme.colorScheme.primary) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSecondary
                            }
                        )
                    }
                }
            }
        }
    }
}
