package ialorabi.ms.alminshawi.telawat.ui.home

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import ialorabi.ms.alminshawi.telawat.GuideActivity
import ialorabi.ms.alminshawi.telawat.R
import ialorabi.ms.alminshawi.telawat.SettingsActivity
import ialorabi.ms.alminshawi.telawat.data.SurahRepository
import ialorabi.ms.alminshawi.telawat.data.SurahSearch
import ialorabi.ms.alminshawi.telawat.player.PlayerViewModel
import ialorabi.ms.alminshawi.telawat.ui.player.FullScreenPlayer
import ialorabi.ms.alminshawi.telawat.ui.player.MiniPlayer
import ialorabi.ms.alminshawi.telawat.ui.player.formatTime
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AlMinshawiAppUi(viewModel: PlayerViewModel, openPlayerRequest: kotlinx.coroutines.flow.MutableStateFlow<Boolean>) {
    val surahs = SurahRepository.surahs
    val currentSurahId by viewModel.currentPlayingSurahId.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val isBuffering by viewModel.isBuffering.collectAsState()
    val downloadingSurahs by viewModel.downloadingSurahs.collectAsState()
    val cachedSurahIds by viewModel.cachedSurahIds.collectAsState()
    val favoriteSurahIds by viewModel.favoriteSurahIds.collectAsState()
    val downloadingProgress by viewModel.downloadingProgress.collectAsState()
    val pendingDownloadSurahId by viewModel.pendingDownloadSurahId.collectAsState()
    
    val context = LocalContext.current

    val sharedPref = remember { context.getSharedPreferences("AppConfig", Context.MODE_PRIVATE) }
    val initialScrollIndex = remember { sharedPref.getInt("scroll_index", 0) }
    val initialScrollOffset = remember { sharedPref.getInt("scroll_offset", 0) }
    val listState = rememberLazyListState(initialScrollIndex, initialScrollOffset)

    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collectLatest { (index, offset) ->
                delay(500.milliseconds)
                sharedPref.edit {
                    putInt("scroll_index", index)
                    putInt("scroll_offset", offset)
                }
            }
    }

    var showBottomSheet by remember { mutableStateOf(false) }
    var showJuzSheet by rememberSaveable { mutableStateOf(false) }
    var showFavoriteHint by remember { mutableStateOf(!sharedPref.getBoolean("favorite_hint_dismissed", false)) }
    val dismissFavoriteHint = {
        showFavoriteHint = false
        sharedPref.edit { putBoolean("favorite_hint_dismissed", true) }
    }
    @Suppress("DEPRECATION")
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val shouldOpenPlayer by openPlayerRequest.collectAsState()
    LaunchedEffect(shouldOpenPlayer, currentSurahId) {
        if (shouldOpenPlayer && currentSurahId != null) {
            showBottomSheet = true
            openPlayerRequest.value = false
        }
    }

    var searching by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var downloadFilter by rememberSaveable { mutableStateOf(DownloadFilter.ALL) }
    var showFavoritesOnly by rememberSaveable { mutableStateOf(false) }
    var filtersVisible by rememberSaveable { mutableStateOf(false) }
    val hasFilters = downloadFilter != DownloadFilter.ALL || showFavoritesOnly
    val focusManager = LocalFocusManager.current
    fun closeSearch() {
        focusManager.clearFocus()
        searchQuery = ""
        searching = false
        filtersVisible = hasFilters
    }
    BackHandler(enabled = !showBottomSheet && !showJuzSheet && (searching || filtersVisible || hasFilters)) {
        if (searching) closeSearch() else {
            filtersVisible = false
            downloadFilter = DownloadFilter.ALL
            showFavoritesOnly = false
        }
    }

    val localizedSurahNames = stringArrayResource(R.array.surah_names)
    // Keep the library position separate from temporary results, including across rotations.
    val resultsState = rememberLazyListState()
    val showingResults = searching || hasFilters
    LaunchedEffect(searchQuery, downloadFilter, showFavoritesOnly, showingResults) {
        if (showingResults) resultsState.scrollToItem(0)
    }

    val filteredSurahs = surahs.filter { surah ->
        val matchesSearch = SurahSearch.matches(
            surah,
            localizedSurahNames.getOrElse(surah.id - 1) { _ -> surah.name },
            searchQuery
        )
        
        val matchesDownload = when (downloadFilter) {
            DownloadFilter.ALL -> true
            DownloadFilter.DOWNLOADED -> cachedSurahIds.contains(surah.id)
            DownloadFilter.NOT_DOWNLOADED -> !cachedSurahIds.contains(surah.id)
        }

        val matchesFavorite = if (showFavoritesOnly) favoriteSurahIds.contains(surah.id) else true
        
        matchesSearch && matchesDownload && matchesFavorite
    }

    if (showBottomSheet && currentSurahId != null) {
        val currentSurah = surahs.find { it.id == currentSurahId }
        currentSurah?.let { surah ->
            ModalBottomSheet(
                onDismissRequest = { showBottomSheet = false },
                sheetState = sheetState,
                containerColor = MaterialTheme.colorScheme.surface,
                dragHandle = null,
                shape = androidx.compose.ui.graphics.RectangleShape,
                modifier = Modifier.fillMaxSize()
            ) {
                FullScreenPlayer(
                    surah = surah,
                    localizedName = localizedSurahNames.getOrElse(surah.id - 1) { _ -> surah.name },
                    localizedSurahNames = localizedSurahNames,
                    viewModel = viewModel
                )
            }
        }
    }

    if (showJuzSheet) {
        JuzDownloadSheet(
            viewModel = viewModel,
            onDismiss = { showJuzSheet = false }
        )
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val downloadLimitMsg = stringResource(R.string.download_limit_reached)
    val downloadQueueLimitMsg = stringResource(R.string.download_limit_queued_reached)
    val downloadFailedMsg = stringResource(R.string.download_failed)
    val storageLowMsg = stringResource(R.string.download_not_enough_space)
    val playbackErrorMsg = stringResource(R.string.playback_error)
    LaunchedEffect(Unit) {
        viewModel.downloadLimitReached.collect {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = downloadLimitMsg,
                duration = SnackbarDuration.Short
            )
        }
    }
    LaunchedEffect(Unit) {
        viewModel.downloadQueueLimitReached.collect {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = downloadQueueLimitMsg,
                duration = SnackbarDuration.Short
            )
        }
    }
    LaunchedEffect(Unit) {
        viewModel.downloadFailed.collect {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = downloadFailedMsg,
                duration = SnackbarDuration.Short
            )
        }
    }
    LaunchedEffect(Unit) {
        viewModel.downloadStorageLow.collect {
            if (!showJuzSheet) {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(storageLowMsg, duration = SnackbarDuration.Short)
            }
        }
    }
    val resumedFromMsg = stringResource(R.string.resumed_from)
    val startOverLabel = stringResource(R.string.start_over)
    LaunchedEffect(Unit) {
        viewModel.resumedAt.collect { positionMs ->
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = String.format(resumedFromMsg, formatTime(positionMs)),
                actionLabel = startOverLabel,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.restartCurrentSurah()
        }
    }
    LaunchedEffect(Unit) {
        viewModel.playbackError.collect {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = playbackErrorMsg,
                duration = SnackbarDuration.Short
            )
        }
    }

    val showFloatingPlayer = currentSurahId != null
    var playerHeightPx by remember { mutableIntStateOf(0) }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                HomePortraitHeader(
                    searching = searching,
                    searchBar = {
                        HomeSearchBar(
                            query = searchQuery,
                            searching = searching,
                            hasFilters = hasFilters,
                            filtersVisible = filtersVisible,
                            onQueryChange = { searchQuery = it },
                            onFocus = {
                                searching = true
                                filtersVisible = true
                            },
                            onBack = ::closeSearch,
                            onToggleFilters = { filtersVisible = !filtersVisible }
                        )
                    },
                    onSettingsClick = {
                        context.startActivity(Intent(context, SettingsActivity::class.java))
                    },
                    onInfoClick = {
                        context.startActivity(Intent(context, GuideActivity::class.java))
                    },
                    onDownloadJuzClick = { showJuzSheet = true }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                SearchFilters(
                    visible = filtersVisible,
                    favorites = showFavoritesOnly,
                    downloadFilter = downloadFilter,
                    onFavoritesToggle = { showFavoritesOnly = !showFavoritesOnly },
                    onDownloadFilterChange = { downloadFilter = it }
                )

                Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        state = if (showingResults) resultsState else listState,
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = if (showFloatingPlayer && playerHeightPx > 0) {
                                val navBarPx = WindowInsets.navigationBars.getBottom(LocalDensity.current)
                                with(LocalDensity.current) { (playerHeightPx - navBarPx).coerceAtLeast(0).toDp() } + 8.dp
                            } else 8.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!showingResults) {
                            item(key = "list_header") {
                                HomeListHeader(
                                    showFavoriteHint = showFavoriteHint,
                                    onDismissFavoriteHint = dismissFavoriteHint
                                )
                            }
                        }
                        items(filteredSurahs, key = { it.id }) { surah ->
                            SurahItem(
                                surah = surah,
                                localizedName = localizedSurahNames.getOrElse(surah.id - 1) { _ -> surah.name },
                                isCurrentSelected = currentSurahId == surah.id,
                                isPlaying = isPlaying,
                                isBuffering = isBuffering && currentSurahId == surah.id,
                                isDownloading = downloadingSurahs.contains(surah.id),
                                downloadProgress = downloadingProgress[surah.id] ?: 0f,
                                isDownloaded = cachedSurahIds.contains(surah.id),
                                isFavorite = favoriteSurahIds.contains(surah.id),
                                onPlayClick = { viewModel.playSurah(surah, autoPlay = true) },
                                onPauseClick = { viewModel.togglePlayPause() },
                                onDownloadClick = { viewModel.downloadSurah(surah) },
                                onCancelDownload = { viewModel.cancelDownload(surah.id) },
                                onToggleFavorite = {
                                    viewModel.toggleFavorite(surah.id)
                                    if (showFavoriteHint) dismissFavoriteHint()
                                }
                            )
                        }
                        if (filteredSurahs.isEmpty()) {
                            item {
                                Text(
                                    stringResource(R.string.search_no_results),
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 16.dp)
                            .padding(top = 8.dp)
                    ) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = MaterialTheme.colorScheme.inverseSurface,
                            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    ActiveDownloadIndicator(
                        downloadingSurahIds = downloadingSurahs,
                        downloadingProgress = downloadingProgress,
                        pendingDownloadSurahId = pendingDownloadSurahId,
                        localizedSurahNames = localizedSurahNames,
                        onCancelDownload = { viewModel.cancelDownload(it) },
                        onCancelAll = { viewModel.cancelAllDownloads() },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(
                                bottom = if (showFloatingPlayer && playerHeightPx > 0) {
                                    val navBarPx = WindowInsets.navigationBars.getBottom(LocalDensity.current)
                                    with(LocalDensity.current) { (playerHeightPx - navBarPx).coerceAtLeast(0).toDp() } + 16.dp
                                } else 16.dp
                            )
                    )
                }
            }
        }
        if (showFloatingPlayer) {
            surahs.find { it.id == currentSurahId }?.let { currentSurah ->
                MiniPlayer(
                    surah = currentSurah,
                    localizedSurahNames = localizedSurahNames,
                    viewModel = viewModel,
                    isPlaying = isPlaying,
                    isBuffering = isBuffering,
                    downloadingSurahs = downloadingSurahs,
                    downloadingProgress = downloadingProgress,
                    cachedSurahIds = cachedSurahIds,
                    onOpenPlayer = { showBottomSheet = true },
                    onHeightChanged = { playerHeightPx = it },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }

}
