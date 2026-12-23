package com.example.ui.packs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LanguageInfo
import com.example.data.SupportedLanguages
import com.example.data.TranslatorPreferences

private enum class PacksFilter {
    ALL,
    DOWNLOADED,
    POPULAR
}

@Composable
fun PacksScreen(
    downloadedModels: Set<String>,
    downloadingModels: Set<String>,
    isRefreshing: Boolean,
    preferences: TranslatorPreferences,
    onDownloadPack: (String) -> Unit,
    onDeletePack: (String) -> Unit,
    onRefresh: () -> Unit,
    onToggleWifiOnly: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(PacksFilter.ALL) }
    var pendingDelete by remember { mutableStateOf<LanguageInfo?>(null) }

    val filteredLanguages = remember(searchQuery, filter, downloadedModels) {
        val base = when (filter) {
            PacksFilter.ALL -> SupportedLanguages.all
            PacksFilter.DOWNLOADED -> SupportedLanguages.all.filter { it.code in downloadedModels }
            PacksFilter.POPULAR -> SupportedLanguages.all.filter { it.isPopular }
        }
        val q = searchQuery.trim().lowercase()
        val searched = if (q.isEmpty()) base else base.filter {
            it.englishName.lowercase().contains(q) ||
                it.nativeName.lowercase().contains(q) ||
                it.code.lowercase().contains(q)
        }
        searched.sortedByDescending { it.code in downloadedModels }
    }

    val totalStorageMb = remember(downloadedModels) {
        SupportedLanguages.all
            .filter { it.code in downloadedModels }
            .sumOf { it.estimatedSizeMb }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.packs_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.packs_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    enabled = !isRefreshing,
                    modifier = Modifier.testTag("packs_refresh_button")
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh packs",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        item(key = "banner_card") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(R.drawable.acoustic_packs_banner),
                    contentDescription = stringResource(R.string.cd_acoustic_banner),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0x660B171A),
                                    Color(0xD80A1417)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0x334FD8DE)
                        ) {
                            Text(
                                text = "ML KIT ON-DEVICE",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFB5F1F4),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.CloudDone,
                            contentDescription = null,
                            tint = Color(0xFF8BE2C9),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        BannerMetric(
                            value = downloadedModels.size.toString(),
                            label = stringResource(R.string.packs_installed_label)
                        )
                        BannerMetric(
                            value = if (totalStorageMb == 0) "0 MB" else "~$totalStorageMb MB",
                            label = stringResource(R.string.packs_storage_label)
                        )
                        BannerMetric(
                            value = SupportedLanguages.all.size.toString(),
                            label = stringResource(R.string.packs_available_label)
                        )
                    }
                }
            }
        }

        item(key = "search_bar") {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(stringResource(R.string.packs_search_hint)) },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.cd_search))
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_clear_search))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("packs_search_input")
            )
        }

        item(key = "filters") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = filter == PacksFilter.ALL,
                    onClick = { filter = PacksFilter.ALL },
                    label = { Text(stringResource(R.string.filter_all)) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                FilterChip(
                    selected = filter == PacksFilter.DOWNLOADED,
                    onClick = { filter = PacksFilter.DOWNLOADED },
                    label = { Text("${stringResource(R.string.filter_downloaded)} (${downloadedModels.size})") },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                FilterChip(
                    selected = filter == PacksFilter.POPULAR,
                    onClick = { filter = PacksFilter.POPULAR },
                    label = { Text(stringResource(R.string.filter_popular)) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                Spacer(modifier = Modifier.weight(1f))
                FilterChip(
                    selected = preferences.wifiOnlyDownloads,
                    onClick = onToggleWifiOnly,
                    label = {
                        Icon(
                            imageVector = Icons.Rounded.Wifi,
                            contentDescription = stringResource(R.string.setting_wifi_only_title),
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        item(key = "device_note") {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.packs_device_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (filteredLanguages.isEmpty()) {
            item(key = "empty") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (filter == PacksFilter.DOWNLOADED && searchQuery.isBlank()) {
                            stringResource(R.string.packs_empty_downloaded)
                        } else {
                            stringResource(R.string.packs_empty_search)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
        } else {
            items(filteredLanguages, key = { it.code }) { lang ->
                val isInstalled = lang.code in downloadedModels
                val isDownloading = lang.code in downloadingModels
                LanguagePackCard(
                    lang = lang,
                    isInstalled = isInstalled,
                    isDownloading = isDownloading,
                    onDownload = { onDownloadPack(lang.code) },
                    onDeleteRequest = { pendingDelete = lang }
                )
            }
        }
    }

    pendingDelete?.let { lang ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.delete_pack_title)) },
            text = { Text(stringResource(R.string.delete_pack_message, lang.englishName)) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePack(lang.code)
                        pendingDelete = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.remove_button))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDelete = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.cancel_button))
                }
            }
        )
    }
}

@Composable
private fun BannerMetric(value: String, label: String) {
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = Color(0xFFF2F9FA),
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFB5CDD1)
        )
    }
}

@Composable
private fun LanguagePackCard(
    lang: LanguageInfo,
    isInstalled: Boolean,
    isDownloading: Boolean,
    onDownload: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isInstalled) {
                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pack_card_${lang.code}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (isInstalled) MaterialTheme.colorScheme.tertiaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = lang.isoDisplay,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isInstalled) MaterialTheme.colorScheme.onTertiaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = lang.englishName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = lang.nativeName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "· ~${lang.estimatedSizeMb} MB",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isInstalled) {
                    Text(
                        text = stringResource(R.string.packs_offline_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                } else if (isDownloading) {
                    Text(
                        text = stringResource(R.string.packs_downloading),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            when {
                isDownloading -> {
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                isInstalled -> {
                    IconButton(
                        onClick = onDeleteRequest,
                        modifier = Modifier.testTag("pack_delete_${lang.code}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_delete_pack),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                else -> {
                    IconButton(
                        onClick = onDownload,
                        modifier = Modifier.testTag("pack_download_${lang.code}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDownload,
                            contentDescription = stringResource(R.string.cd_download_pack),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
