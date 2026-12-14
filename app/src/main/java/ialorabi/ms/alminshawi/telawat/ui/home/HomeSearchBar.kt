package ialorabi.ms.alminshawi.telawat.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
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
    filters: @Composable () -> Unit,
    onQueryChange: (String) -> Unit,
    onFocus: () -> Unit,
    onBack: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = remember { FocusRequester() }
    val container by animateColorAsState(
        targetValue = if (searching) colors.secondaryContainer else colors.surfaceContainerHighest,
        label = "searchFill"
    )
    val content = if (searching) colors.onSecondaryContainer else colors.onSurface
    Surface(
        shape = CircleShape,
        color = container,
        contentColor = content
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
                cursorBrush = SolidColor(colors.primary),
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
                                    stringResource(if (searching) R.string.search_surahs else R.string.search_short),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = content,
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
            if (!searching) filters()
        }
    }
}

@Composable
internal fun SearchFilters(
    showLabels: Boolean,
    favorites: Boolean,
    downloadFilter: DownloadFilter,
    onFavoritesToggle: () -> Unit,
    onDownloadFilterChange: (DownloadFilter) -> Unit
) {
    val modifier = if (showLabels) {
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)
    } else Modifier
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(if (showLabels) 8.dp else 0.dp, Alignment.CenterHorizontally)
    ) {
        SearchFilter(
            Icons.Rounded.CloudDone, stringResource(R.string.filter_saved),
            downloadFilter == DownloadFilter.DOWNLOADED, showLabels
        ) { onDownloadFilterChange(DownloadFilter.DOWNLOADED) }
        SearchFilter(
            Icons.Rounded.CloudOff, stringResource(R.string.filter_not_saved),
            downloadFilter == DownloadFilter.NOT_DOWNLOADED, showLabels
        ) { onDownloadFilterChange(DownloadFilter.NOT_DOWNLOADED) }
        SearchFilter(
            if (favorites) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            stringResource(R.string.filter_favorites), favorites, showLabels, onFavoritesToggle
        )
    }
}

@Composable
private fun SearchFilter(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    showLabel: Boolean,
    onToggle: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    if (showLabel) {
        FilterChip(
            selected = selected,
            onClick = onToggle,
            label = { Text(label) },
            leadingIcon = { Icon(icon, null, Modifier.size(18.dp)) },
            shape = CircleShape,
            border = null,
            colors = FilterChipDefaults.filterChipColors(
                containerColor = colors.surfaceContainerHigh,
                selectedContainerColor = colors.secondaryContainer,
                selectedLabelColor = colors.onSecondaryContainer,
                selectedLeadingIconColor = colors.onSecondaryContainer
            )
        )
    } else {
        IconToggleButton(
            checked = selected,
            onCheckedChange = { onToggle() },
            colors = IconButtonDefaults.iconToggleButtonColors(
                contentColor = colors.onSurfaceVariant,
                checkedContainerColor = colors.secondaryContainer,
                checkedContentColor = colors.onSecondaryContainer
            )
        ) {
            Icon(icon, label, Modifier.size(21.dp))
        }
    }
}
