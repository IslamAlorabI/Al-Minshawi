package ialorabi.ms.alminshawi.telawat.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.Badge
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ialorabi.ms.alminshawi.telawat.R

@Composable
internal fun HomeDownloadButton(
    activeCount: Int,
    progress: Float,
    besideSearch: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val downloading = activeCount > 0
    val container = if (besideSearch) colors.secondaryContainer else Color.Black.copy(alpha = 0.64f)
    val foreground = if (besideSearch) colors.onSecondaryContainer else Color.White
    val animatedProgress by animateFloatAsState(progress, tween(240), label = "downloadProgress")
    val arrowSize by animateFloatAsState(if (downloading) 20f else 24f, tween(180), label = "downloadIconSize")
    val arrowOffset = remember { Animatable(0f) }
    LaunchedEffect(downloading) {
        arrowOffset.snapTo(0f)
        if (downloading) {
            arrowOffset.animateTo(2f, tween(140))
            arrowOffset.animateTo(0f, tween(200))
        }
    }
    val status = if (downloading) {
        pluralStringResource(R.plurals.active_download_count, activeCount, activeCount)
    } else null

    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
        FilledIconButton(
            onClick = onClick,
            modifier = Modifier.size(48.dp).semantics {
                if (status != null) stateDescription = status
            },
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = container,
                contentColor = foreground
            )
        ) {
            Box(contentAlignment = Alignment.Center) {
                AnimatedVisibility(
                    visible = downloading,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(160))
                ) {
                    CircularProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier.size(36.dp).clearAndSetSemantics {},
                        color = foreground,
                        trackColor = foreground.copy(alpha = 0.2f),
                        strokeWidth = 2.dp,
                        gapSize = 0.dp
                    )
                }
                Icon(
                    Icons.Rounded.Download,
                    contentDescription = stringResource(R.string.downloads_sheet_title),
                    modifier = Modifier.size(arrowSize.dp)
                        .graphicsLayer { translationY = arrowOffset.value.dp.toPx() }
                )
            }
        }
        AnimatedContent(
            targetState = activeCount.coerceAtMost(10),
            modifier = Modifier.align(Alignment.TopEnd).clearAndSetSemantics {},
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(160)) },
            label = "downloadCount"
        ) { count ->
            if (count > 0) {
                Badge(containerColor = colors.primary, contentColor = colors.onPrimary) {
                    Text(if (count <= 9) count.toString() else "9+", fontSize = 10.sp)
                }
            }
        }
    }
}
