package dev.relony.pinry.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import dev.relony.pinry.R
import dev.relony.pinry.data.api.Pin
import dev.relony.pinry.ui.theme.LocalAppSettings

private val Spacing = 8.dp

/** Actions for a long-pressed pin, shown over any grid; null disables long-press. */
val LocalPinMenu = staticCompositionLocalOf<(@Composable (pin: Pin, onDismiss: () -> Unit) -> Unit)?> { null }

/** Masonry grid of pins that asks for the next page when the end comes within 10 items. */
@Composable
fun PinGrid(
    state: PagerState<Pin>,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onOpen: (Pin) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    gridState: LazyStaggeredGridState = rememberLazyStaggeredGridState(),
    header: (@Composable () -> Unit)? = null,
    emptyText: String? = null,
) {
    val loadMore by rememberUpdatedState(onLoadMore)
    val menu = LocalPinMenu.current
    var menuPin by remember { mutableStateOf<Pin?>(null) }
    menuPin?.let { pin -> menu?.invoke(pin) { menuPin = null } }
    LaunchedEffect(gridState) {
        snapshotFlow {
            val info = gridState.layoutInfo
            (info.visibleItemsInfo.lastOrNull()?.index ?: 0) to info.totalItemsCount
        }.collect { (last, total) -> if (last >= total - 10) loadMore() }
    }

    BoxWithConstraints(modifier) {
        val direction = LocalLayoutDirection.current
        val usable = maxWidth - contentPadding.calculateStartPadding(direction) - contentPadding.calculateEndPadding(direction)
        val minCellWidth = LocalAppSettings.current.density.minCellWidthDp.dp
        val columns = ((usable + Spacing) / (minCellWidth + Spacing)).toInt().coerceAtLeast(1)
        val cellWidthPx = with(LocalDensity.current) { ((usable - Spacing * (columns - 1)) / columns).roundToPx() }

        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Fixed(columns),
            state = gridState,
            contentPadding = contentPadding,
            verticalItemSpacing = Spacing,
            horizontalArrangement = Arrangement.spacedBy(Spacing),
        ) {
            if (header != null) {
                item(key = "header", contentType = "header", span = StaggeredGridItemSpan.FullLine) { header() }
            }
            items(state.items, key = { it.id }, contentType = { "pin" }) { pin ->
                PinCard(
                    pin,
                    cellWidthPx,
                    onClick = { onOpen(pin) },
                    onLongClick = if (menu != null) ({ menuPin = pin }) else null,
                    modifier = Modifier.animateItem(),
                )
            }
            val nothing = emptyText != null && state.items.isEmpty()
            if (!state.endReached || state.error != null || nothing) {
                item(key = "footer", contentType = "footer", span = StaggeredGridItemSpan.FullLine) {
                    Column(
                        Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        when {
                            state.error != null -> {
                                Text(stringResource(R.string.feed_error), style = MaterialTheme.typography.bodyLarge)
                                TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
                            }
                            !state.endReached -> PinryLoadingIndicator()
                            emptyText != null -> Text(emptyText, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PinCard(
    pin: Pin,
    widthPx: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
) {
    val haptics = LocalHapticFeedback.current
    val context = LocalPlatformContext.current
    val request = remember(pin.id, widthPx) {
        ImageRequest.Builder(context)
            .data(pin.image.urlFor(widthPx))
            .memoryCacheKey(gridCacheKey(pin.id))
            .build()
    }
    Column(modifier) {
        Surface(
            shape = RoundedCornerShape(PinCardCorner),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.sharedPinImage(pin.id, PinCardCorner),
        ) {
            AsyncImage(
                model = request,
                contentDescription = pin.description?.takeIf { it.isNotBlank() }
                    ?: stringResource(R.string.pin_by, pin.submitter.username),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(pin.image.gridAspectRatio())
                    .combinedClickable(
                        onClick = onClick,
                        onLongClickLabel = stringResource(R.string.pin_actions),
                        onLongClick = onLongClick?.let { { haptics.performHapticFeedback(HapticFeedbackType.LongPress); it() } },
                    ),
            )
        }
        val description = pin.description?.trim()
        if (!description.isNullOrEmpty()) {
            Text(
                description,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 4.dp),
            )
        }
    }
}
