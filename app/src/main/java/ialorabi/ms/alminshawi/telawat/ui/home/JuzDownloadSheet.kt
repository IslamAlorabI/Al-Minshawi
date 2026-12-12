package ialorabi.ms.alminshawi.telawat.ui.home

import android.text.format.Formatter
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ialorabi.ms.alminshawi.telawat.R
import ialorabi.ms.alminshawi.telawat.data.Surah
import ialorabi.ms.alminshawi.telawat.data.SurahRepository
import ialorabi.ms.alminshawi.telawat.player.PlayerViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JuzDownloadSheet(viewModel: PlayerViewModel, onDismiss: () -> Unit) {
    var confirmJuz by rememberSaveable { mutableStateOf<Int?>(null) }
    var storageLow by remember { mutableStateOf(false) }
    var startingDownload by remember { mutableStateOf(false) }
    var startFailed by remember { mutableStateOf(false) }
    val cachedIds by viewModel.cachedSurahIds.collectAsState()
    val downloads by viewModel.downloadingProgress.collectAsState()
    val failedIds by viewModel.failedDownloads.collectAsState()
    val surahsByJuz = remember { (1..30).associateWith(SurahRepository::surahsInJuz) }

    LaunchedEffect(viewModel) {
        viewModel.downloadStorageLow.collect { storageLow = true }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.download_juz_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            Text(
                text = stringResource(R.string.juz_download_recordings),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
            )
            if (storageLow) {
                Text(
                    text = stringResource(R.string.download_not_enough_space),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp)
                )
            }
            HorizontalDivider()
            LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
                items(surahsByJuz.keys.toList(), key = { it }) { juz ->
                    JuzDownloadRow(
                        juz = juz,
                        surahs = surahsByJuz.getValue(juz),
                        cachedIds = cachedIds,
                        downloads = downloads,
                        failedIds = failedIds,
                        onClick = {
                            startFailed = false
                            confirmJuz = juz
                        }
                    )
                }
            }
        }
    }

    confirmJuz?.let { juz ->
        val remaining = surahsByJuz.getValue(juz).filter { it.id !in cachedIds && it.id !in downloads }
        JuzDownloadConfirmDialog(
            juz = juz,
            surahs = remaining,
            viewModel = viewModel,
            starting = startingDownload,
            startFailed = startFailed,
            onConfirm = {
                startingDownload = true
                startFailed = false
                storageLow = false
                viewModel.downloadJuz(juz) { accepted ->
                    startingDownload = false
                    startFailed = !accepted
                    if (accepted) confirmJuz = null
                }
            },
            onDismiss = { if (!startingDownload) confirmJuz = null }
        )
    }
}

@Composable
private fun JuzDownloadRow(
    juz: Int,
    surahs: List<Surah>,
    cachedIds: Set<Int>,
    downloads: Map<Int, Float>,
    failedIds: Set<Int>,
    onClick: () -> Unit
) {
    val pending = surahs.filterNot { it.id in cachedIds }
    val downloadedCount = surahs.size - pending.size
    val queued = pending.count { downloads[it.id] == 0f }
    val running = pending.count { (downloads[it.id] ?: 0f) > 0f }
    val failed = pending.count { it.id in failedIds && it.id !in downloads }
    val canDownload = pending.size > queued + running
    val complete = pending.isEmpty()

    ListItem(
        modifier = if (canDownload) Modifier.clickable(onClick = onClick) else Modifier,
        headlineContent = { Text(stringResource(R.string.juz_label, juz)) },
        supportingContent = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    if (complete) stringResource(R.string.juz_available_offline)
                    else stringResource(R.string.juz_downloaded_count, downloadedCount, surahs.size)
                )
                if (queued > 0 || running > 0) {
                    Text(stringResource(R.string.juz_download_queue_status, running, queued))
                    LinearProgressIndicator(
                        progress = {
                            val partial = pending.sumOf { (downloads[it.id] ?: 0f).toDouble() }
                            ((downloadedCount + partial) / surahs.size).toFloat().coerceIn(0f, 1f)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (failed > 0) {
                    Text(
                        pluralStringResource(R.plurals.juz_failed_downloads, failed, failed),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        trailingContent = {
            when {
                complete -> Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                canDownload -> Icon(
                    if (failed > 0) Icons.Rounded.Refresh else Icons.Rounded.Download,
                    contentDescription = stringResource(
                        if (failed > 0) R.string.juz_retry_remaining else R.string.download_juz_confirm_title,
                        juz
                    ),
                    tint = MaterialTheme.colorScheme.primary
                )
                else -> Unit
            }
        }
    )
}

private sealed interface DownloadSize {
    data object Loading : DownloadSize
    data object Unknown : DownloadSize
    data class Known(val bytes: Long) : DownloadSize
}

@Composable
private fun JuzDownloadConfirmDialog(
    juz: Int,
    surahs: List<Surah>,
    viewModel: PlayerViewModel,
    starting: Boolean,
    startFailed: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var size by remember(surahs) { mutableStateOf<DownloadSize>(DownloadSize.Loading) }
    var storageLowOnSubmit by remember(surahs) { mutableStateOf(false) }

    LaunchedEffect(surahs) {
        if (surahs.isNotEmpty()) {
            val timeout = launch {
                delay(8_000)
                size = DownloadSize.Unknown
            }
            val bytes = viewModel.downloadSizeBytes(surahs)
            timeout.cancel()
            size = bytes?.let { DownloadSize.Known(it) } ?: DownloadSize.Unknown
        }
    }

    fun hasSpace(available: Long): Boolean {
        val estimate = (size as? DownloadSize.Known)?.bytes ?: 0L
        return available > 0 && estimate <= available
    }

    val storageLow = storageLowOnSubmit || !hasSpace(viewModel.availableDownloadBytes())
    val count = surahs.size
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.download_juz_confirm_title, juz)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (count == 0) {
                    Text(stringResource(R.string.juz_no_missing_downloads))
                } else {
                    Text(pluralStringResource(R.plurals.juz_recordings_to_download, count, count))
                    when (val estimate = size) {
                        DownloadSize.Loading -> Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            Text(stringResource(R.string.download_juz_calculating))
                        }
                        DownloadSize.Unknown -> Text(stringResource(R.string.juz_estimate_unavailable))
                        is DownloadSize.Known -> Text(
                            stringResource(R.string.juz_estimated_size, Formatter.formatShortFileSize(context, estimate.bytes))
                        )
                    }
                    if (storageLow) {
                        Text(
                            text = stringResource(R.string.download_not_enough_space),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                if (startFailed) {
                    Text(
                        text = stringResource(R.string.juz_download_start_failed),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            if (count > 0) {
                TextButton(
                    onClick = {
                        storageLowOnSubmit = !hasSpace(viewModel.availableDownloadBytes())
                        if (!storageLowOnSubmit) onConfirm()
                    },
                    enabled = !starting && size != DownloadSize.Loading && !storageLow
                ) {
                    Text(stringResource(R.string.download_action))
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
