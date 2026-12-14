package ialorabi.ms.alminshawi.telawat.ui.home

import android.text.format.Formatter
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ialorabi.ms.alminshawi.telawat.R
import ialorabi.ms.alminshawi.telawat.data.Surah
import ialorabi.ms.alminshawi.telawat.data.SurahRepository
import ialorabi.ms.alminshawi.telawat.player.JuzDownloadPhase
import ialorabi.ms.alminshawi.telawat.player.JuzDownloadStart
import ialorabi.ms.alminshawi.telawat.player.JuzDownloadStatus
import ialorabi.ms.alminshawi.telawat.player.PlayerViewModel
import ialorabi.ms.alminshawi.telawat.player.juzDownloadStatus
import java.text.NumberFormat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DownloadsSheet(viewModel: PlayerViewModel, onDismiss: () -> Unit) {
    var showJuz by rememberSaveable { mutableStateOf(false) }
    var selectedJuz by rememberSaveable { mutableStateOf<Int?>(null) }
    var storageLow by remember { mutableStateOf(false) }
    @Suppress("DEPRECATION")
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val juzListState = rememberLazyListState()
    val cachedIds by viewModel.cachedSurahIds.collectAsState()
    val downloads by viewModel.downloadingProgress.collectAsState()
    val pendingDownloadSurahId by viewModel.pendingDownloadSurahId.collectAsState()
    val batches by viewModel.juzDownloadBatches.collectAsState()
    val surahsByJuz = remember { (1..30).associateWith(SurahRepository::surahsInJuz) }
    val idsByJuz = remember { surahsByJuz.mapValues { (_, surahs) -> surahs.map { it.id }.toSet() } }

    val names = stringArrayResource(R.array.surah_names)
    val completed = remember(cachedIds) { idsByJuz.values.count { cachedIds.containsAll(it) } }

    LaunchedEffect(viewModel) {
        viewModel.downloadStorageLow.collect { storageLow = true }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.downloads_sheet_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            PrimaryTabRow(
                selectedTabIndex = if (showJuz) 1 else 0,
                containerColor = Color.Transparent
            ) {
                Tab(
                    selected = !showJuz,
                    onClick = { showJuz = false },
                    text = { Text(stringResource(R.string.active_downloads_tab)) }
                )
                Tab(
                    selected = showJuz,
                    onClick = { showJuz = true },
                    text = { Text(stringResource(R.string.download_juz_title)) }
                )
            }
            if (storageLow) {
                Text(
                    text = stringResource(R.string.download_not_enough_space),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                )
            }
            if (showJuz) {
                LazyColumn(state = juzListState, contentPadding = PaddingValues(vertical = 4.dp)) {
                    item(key = "juz_summary") {
                        Text(
                            text = stringResource(R.string.juz_summary, completed, idsByJuz.size),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 6.dp)
                        )
                        LinearProgressIndicator(
                            progress = { completed.toFloat() / idsByJuz.size },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 12.dp),
                            gapSize = 0.dp,
                            drawStopIndicator = {}
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 24.dp))
                    }
                    items(surahsByJuz.keys.toList(), key = { it }) { juz ->
                        JuzDownloadRow(
                            juz = juz,
                            surahs = surahsByJuz.getValue(juz),
                            names = names,
                            cachedIds = cachedIds,
                            status = juzDownloadStatus(idsByJuz.getValue(juz), cachedIds, downloads, batches[juz]),
                            onOpen = {
                                storageLow = false
                                selectedJuz = juz
                            },
                            onCancel = { viewModel.cancelJuz(juz) }
                        )
                        if (juz != 30) HorizontalDivider(modifier = Modifier.padding(horizontal = 24.dp))
                    }
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            if (downloads.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.no_active_downloads),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 16.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            } else {
                                ActiveDownloadsPanel(
                                    downloadingProgress = downloads,
                                    pendingDownloadSurahId = pendingDownloadSurahId,
                                    localizedSurahNames = names,
                                    onCancelDownload = viewModel::cancelDownload,
                                    onCancelAll = viewModel::cancelAllDownloads
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    selectedJuz?.let { juz ->
        val surahs = surahsByJuz.getValue(juz)
        val status = juzDownloadStatus(idsByJuz.getValue(juz), cachedIds, downloads, batches[juz])
        JuzDetailsDialog(
            juz = juz,
            surahs = surahs,
            cachedIds = cachedIds,
            remaining = if (status.canStart) surahs.filter { it.id !in cachedIds && it.id !in downloads }
                else emptyList(),
            status = status,
            viewModel = viewModel,
            onDownloadStarted = { selectedJuz = null },
            onDismiss = { selectedJuz = null }
        )
    }
}

@Composable
private fun surahSummary(surahs: List<Surah>, names: Array<String>): String {
    val first = names[surahs.first().id - 1]
    if (surahs.size == 1) return first
    val pair = stringResource(R.string.juz_pair, first, names[surahs[1].id - 1])
    val extra = surahs.size - 2
    return if (extra == 0) pair else pluralStringResource(R.plurals.juz_more, extra, pair, extra)
}

@Composable
private fun JuzDownloadRow(
    juz: Int,
    surahs: List<Surah>,
    names: Array<String>,
    cachedIds: Set<Int>,
    status: JuzDownloadStatus,
    onOpen: () -> Unit,
    onCancel: () -> Unit
) {
    val detailsLabel = stringResource(R.string.juz_view_details, juz)
    ListItem(
        modifier = Modifier.clickable(onClickLabel = detailsLabel, onClick = onOpen),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        headlineContent = {
            Text(stringResource(R.string.juz_label, juz), style = MaterialTheme.typography.titleMedium)
        },
        supportingContent = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(surahSummary(surahs, names))
                val saved = surahs.filter { it.id in cachedIds }
                when {
                    status.phase == JuzDownloadPhase.DOWNLOADABLE && saved.isNotEmpty() -> {
                        val label = if (saved.size == 1) R.string.juz_saved_name else R.string.juz_saved_names
                        Text(
                            stringResource(label, surahSummary(saved, names)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    status.phase in listOf(JuzDownloadPhase.RETRY, JuzDownloadPhase.SHARED, JuzDownloadPhase.QUEUED) ->
                        Text(
                            juzStatusText(status),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (status.phase == JuzDownloadPhase.RETRY) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                }
            }
        },
        trailingContent = {
            when (status.phase) {
                JuzDownloadPhase.DOWNLOADING, JuzDownloadPhase.QUEUED -> Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (status.phase == JuzDownloadPhase.DOWNLOADING) {
                        Text(progressLabel(status.progress), color = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = onCancel) {
                        Box(contentAlignment = Alignment.Center) {
                            if (status.phase == JuzDownloadPhase.DOWNLOADING) {
                                CircularProgressIndicator(
                                    progress = { status.progress },
                                    modifier = Modifier.size(30.dp),
                                    strokeWidth = 2.dp,
                                    trackColor = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.juz_cancel_download, juz),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                else -> Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    val icon = when (status.phase) {
                        JuzDownloadPhase.AVAILABLE -> Icons.Rounded.CheckCircle
                        JuzDownloadPhase.RETRY -> Icons.Rounded.Refresh
                        else -> if (status.canStart) Icons.Rounded.Download else Icons.Rounded.Link
                    }
                    Icon(
                        icon,
                        contentDescription = if (status.phase == JuzDownloadPhase.AVAILABLE)
                            stringResource(R.string.juz_available_offline) else null,
                        tint = if (status.canStart || status.phase == JuzDownloadPhase.AVAILABLE)
                            MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    )
}

@Composable
private fun progressLabel(progress: Float): String {
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) { NumberFormat.getPercentInstance(locale) }
    return formatter.format((progress * 100).toInt().coerceIn(0, 99) / 100.0)
}

@Composable
private fun juzStatusText(status: JuzDownloadStatus): String = when (status.phase) {
    JuzDownloadPhase.AVAILABLE -> stringResource(R.string.juz_available_offline)
    JuzDownloadPhase.DOWNLOADING -> stringResource(R.string.juz_downloading, progressLabel(status.progress))
    JuzDownloadPhase.QUEUED -> stringResource(R.string.download_queued)
    JuzDownloadPhase.SHARED -> stringResource(R.string.juz_shared_download)
    JuzDownloadPhase.RETRY -> stringResource(R.string.juz_retry)
    JuzDownloadPhase.DOWNLOADABLE -> stringResource(R.string.juz_download)
}

private sealed interface DownloadSize {
    data object Loading : DownloadSize
    data object Unknown : DownloadSize
    data class Known(val bytes: Long) : DownloadSize
}

@Composable
private fun JuzDetailsDialog(
    juz: Int,
    surahs: List<Surah>,
    cachedIds: Set<Int>,
    remaining: List<Surah>,
    status: JuzDownloadStatus,
    viewModel: PlayerViewModel,
    onDownloadStarted: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var size by remember(remaining) { mutableStateOf<DownloadSize>(DownloadSize.Loading) }
    var starting by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<JuzDownloadStart?>(null) }
    LaunchedEffect(remaining) {
        if (remaining.isNotEmpty()) {
            val timeout = launch {
                delay(8_000)
                size = DownloadSize.Unknown
            }
            val bytes = viewModel.downloadSizeBytes(remaining)
            timeout.cancel()
            size = bytes?.let { DownloadSize.Known(it) } ?: DownloadSize.Unknown
        }
    }

    fun hasSpace(): Boolean {
        val available = viewModel.availableDownloadBytes()
        return available > 0 && ((size as? DownloadSize.Known)?.bytes ?: 0L) <= available
    }

    val count = remaining.size
    val storageLow = count > 0 && (result == JuzDownloadStart.STORAGE_LOW || !hasSpace())
    AlertDialog(
        onDismissRequest = { if (!starting) onDismiss() },
        title = { Text(stringResource(R.string.juz_label, juz)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (count > 0) {
                    Text(pluralStringResource(R.plurals.juz_recordings_to_download, count, count))
                    when (size) {
                        DownloadSize.Loading -> Text(stringResource(R.string.download_juz_calculating))
                        DownloadSize.Unknown -> Text(stringResource(R.string.juz_estimate_unavailable))
                        is DownloadSize.Known -> Unit
                    }
                } else {
                    Text(juzStatusText(status))
                }
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                JuzSurahDetails(juz, surahs, cachedIds)
                if (storageLow || result == JuzDownloadStart.UNAVAILABLE) {
                    Text(
                        text = stringResource(
                            if (storageLow) R.string.download_not_enough_space else R.string.juz_download_start_failed
                        ),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            if (count > 0) {
                Button(
                    onClick = {
                        if (hasSpace()) {
                            starting = true
                            result = null
                            viewModel.downloadJuz(juz) { outcome ->
                                starting = false
                                result = outcome
                                if (outcome == JuzDownloadStart.ACCEPTED) onDownloadStarted()
                            }
                        } else {
                            result = JuzDownloadStart.STORAGE_LOW
                        }
                    },
                    enabled = !starting && !storageLow && size != DownloadSize.Loading
                ) {
                    val bytes = (size as? DownloadSize.Known)?.bytes
                    Text(
                        if (bytes == null) stringResource(R.string.juz_download)
                        else stringResource(R.string.juz_download_size, Formatter.formatShortFileSize(context, bytes))
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !starting) {
                Text(stringResource(if (count == 0) R.string.close else R.string.cancel))
            }
        }
    )
}

@Composable
private fun JuzSurahDetails(juz: Int, surahs: List<Surah>, cachedIds: Set<Int>) {
    val names = stringArrayResource(R.array.surah_names)
    surahs.forEach { surah ->
        val range = SurahRepository.juzRange(surah)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(names[surah.id - 1], style = MaterialTheme.typography.titleSmall)
                if (surah.id in cachedIds) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = stringResource(R.string.juz_available_offline),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            if (range.first != range.last) {
                val ayahs = checkNotNull(SurahRepository.ayahRangeInJuz(surah, juz))
                Text(
                    if (ayahs.first == ayahs.last) stringResource(R.string.juz_single_ayah, ayahs.first)
                    else stringResource(R.string.juz_ayah_range, ayahs.first, ayahs.last)
                )
                val overlap = when {
                    range.first < juz && range.last > juz ->
                        stringResource(R.string.juz_recording_spans_parts, range.first, range.last)
                    range.first < juz -> stringResource(R.string.juz_recording_starts_in, range.first)
                    else -> stringResource(R.string.juz_recording_ends_in, range.last)
                }
                Text(overlap, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
    if (surahs.any { SurahRepository.juzRange(it).let { range -> range.first != range.last } }) {
        HorizontalDivider(Modifier.padding(vertical = 4.dp))
        Text(stringResource(R.string.juz_download_recordings), style = MaterialTheme.typography.bodySmall)
    }
}
