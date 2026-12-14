package ialorabi.ms.alminshawi.telawat.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ialorabi.ms.alminshawi.telawat.R
import ialorabi.ms.alminshawi.telawat.ui.theme.FustatFontFamily

@Composable
internal fun HomePortraitHeader(
    searching: Boolean,
    downloadingProgress: Map<Int, Float>,
    savedSurahIds: Set<Int>,
    searchBar: @Composable () -> Unit,
    onSettingsClick: () -> Unit,
    onInfoClick: () -> Unit,
    onDownloadsClick: () -> Unit
) {
    val windowSize = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current
    val compactHeight = with(density) { windowSize.height.toDp() } < 500.dp
    val screenWidth = with(density) { windowSize.width.toDp() }
    val portraitHeight = if (compactHeight) 84.dp else (screenWidth * 0.53f).coerceIn(176.dp, 248.dp)
    val portraitAlpha by animateFloatAsState(if (searching) 0f else 1f, label = "portrait")
    val portraitWidth = if (compactHeight) 320.dp else 496.dp
    val backdrop = Color(0xFF25211D)
    val activeIds = downloadingProgress.keys
    var sessionIds by remember { mutableStateOf(emptySet<Int>()) }
    LaunchedEffect(activeIds) {
        sessionIds = if (activeIds.isEmpty()) emptySet() else sessionIds + activeIds
    }
    val finishedCount = sessionIds.count { it !in activeIds && it in savedSurahIds }
    val progress = if (activeIds.isEmpty()) 0f
        else (downloadingProgress.values.sum() + finishedCount) / (activeIds.size + finishedCount)

    val actions: @Composable () -> Unit = {
        PortraitAction(Icons.Rounded.Settings, stringResource(R.string.settings), onSettingsClick)
        PortraitAction(Icons.Rounded.Info, stringResource(R.string.guide_title), onInfoClick)
        HomeDownloadButton(activeIds.size, progress, besideSearch = false, onClick = onDownloadsClick)
    }
    val nameStyle = if (compactHeight) {
        MaterialTheme.typography.headlineSmall
    } else {
        MaterialTheme.typography.headlineLarge
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(backdrop)
    ) {
        Box(Modifier.matchParentSize().alpha(portraitAlpha), contentAlignment = Alignment.Center) {
            Box(Modifier.widthIn(max = portraitWidth).fillMaxSize()) {
                Image(
                    painter = painterResource(R.drawable.sheikh_photo),
                    contentDescription = null,
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop,
                    alignment = BiasAlignment(0f, if (compactHeight) -0.3f else -0.8f)
                )
                if (screenWidth > portraitWidth) {
                    Box(
                        Modifier.matchParentSize().background(
                            Brush.horizontalGradient(
                                0f to backdrop,
                                0.2f to Color.Transparent,
                                0.8f to Color.Transparent,
                                1f to backdrop
                            )
                        )
                    )
                }
            }
        }
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.78f),
                    0.3f to Color.Transparent,
                    0.42f to Color.Transparent,
                    1f to Color.Black.copy(alpha = 0.88f)
                )
            )
        )
        Column(
            Modifier.fillMaxWidth().windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
            )
        ) {
            AnimatedVisibility(
                visible = !searching,
                enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
                exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .heightIn(min = portraitHeight)
                        .padding(start = 16.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = stringResource(R.string.sheikh_name),
                        modifier = Modifier.weight(1f).semantics { heading() },
                        style = nameStyle.copy(
                            fontFamily = FustatFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            shadow = Shadow(Color.Black, Offset(0f, 2f), blurRadius = 8f)
                        )
                    )
                    if (compactHeight) {
                        Row(
                            modifier = Modifier.align(Alignment.Top),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) { actions() }
                    } else {
                        Column(
                            modifier = Modifier.align(Alignment.Top),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) { actions() }
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 1f - portraitAlpha.coerceIn(0f, 1f)))
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp, bottom = if (searching) 4.dp else 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.weight(1f)) { searchBar() }
                if (searching && activeIds.isNotEmpty()) {
                    HomeDownloadButton(activeIds.size, progress, besideSearch = true, onClick = onDownloadsClick)
                }
            }
        }
    }
}

@Composable
private fun PortraitAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    FilledIconButton(
        onClick = onClick,
        modifier = Modifier.size(48.dp),
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = Color.Black.copy(alpha = 0.64f),
            contentColor = Color.White
        )
    ) {
        Icon(icon, contentDescription = label)
    }
}
