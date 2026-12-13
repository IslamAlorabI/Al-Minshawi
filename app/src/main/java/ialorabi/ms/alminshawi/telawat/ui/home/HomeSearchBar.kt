package ialorabi.ms.alminshawi.telawat.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ialorabi.ms.alminshawi.telawat.R

internal enum class DownloadFilter { ALL, DOWNLOADED, NOT_DOWNLOADED }

@Composable
internal fun HomeSearchBar(
    query: String,
    searching: Boolean,
    hasFilters: Boolean,
    filtersVisible: Boolean,
    onQueryChange: (String) -> Unit,
    onFocus: () -> Unit,
    onBack: () -> Unit,
    onToggleFilters: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = remember { FocusRequester() }
    val container by animateColorAsState(
        if (searching) colors.surfaceContainerHigh else Color(0xAD211714),
        label = "searchContainer"
    )
    val accent = if (searching) colors.primary else Color.White
    val content = if (searching) colors.onSurface else Color.White
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = container,
        contentColor = accent,
        border = BorderStroke(1.dp, if (searching) accent else Color.White.copy(alpha = 0.36f))
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (searching) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.search_close))
                }
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.weight(1f).focusRequester(focus).onFocusChanged {
                    if (it.isFocused && !searching) onFocus()
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = content),
                cursorBrush = SolidColor(accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                decorationBox = { field ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 56.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!searching) {
                            Icon(Icons.Rounded.Search, null, modifier = Modifier.padding(horizontal = 12.dp))
                        }
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) {
                                Text(
                                    stringResource(R.string.search_surahs),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (searching) colors.onSurfaceVariant else content,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            field()
                        }
                    }
                }
            )
            if (query.isNotEmpty()) {
                IconButton(onClick = {
                    onQueryChange("")
                    focus.requestFocus()
                    keyboard?.show()
                }) {
                    Icon(Icons.Rounded.Close, stringResource(R.string.search_clear))
                }
            }
            VerticalDivider(Modifier.height(22.dp), color = content.copy(alpha = 0.28f))
            IconToggleButton(
                checked = filtersVisible,
                onCheckedChange = { onToggleFilters() },
                colors = IconButtonDefaults.iconToggleButtonColors(
                    contentColor = accent,
                    checkedContentColor = accent
                )
            ) {
                BadgedBox(badge = { if (hasFilters) Badge(containerColor = colors.primary) }) {
                    Icon(
                        Icons.Rounded.Tune,
                        stringResource(if (hasFilters) R.string.search_filters_active else R.string.search_filters)
                    )
                }
            }
        }
    }
}

@Composable
internal fun SearchFilters(
    visible: Boolean,
    favorites: Boolean,
    downloadFilter: DownloadFilter,
    onFavoritesToggle: () -> Unit,
    onDownloadFilterChange: (DownloadFilter) -> Unit
) {
    AnimatedVisibility(visible) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
        ) {
            FilterChip(
                selected = favorites,
                onClick = onFavoritesToggle,
                label = { Text(stringResource(R.string.filter_favorites)) },
                shape = CircleShape
            )
            for (filter in listOf(DownloadFilter.DOWNLOADED, DownloadFilter.NOT_DOWNLOADED)) {
                val selected = downloadFilter == filter
                val label = if (filter == DownloadFilter.DOWNLOADED) R.string.filter_downloaded
                    else R.string.filter_not_downloaded
                FilterChip(
                    selected = selected,
                    onClick = { onDownloadFilterChange(if (selected) DownloadFilter.ALL else filter) },
                    label = { Text(stringResource(label)) },
                    shape = CircleShape
                )
            }
        }
    }
}
