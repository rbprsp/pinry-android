package dev.relony.pinry.ui.pin

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.relony.pinry.R
import dev.relony.pinry.ui.common.PinryLoadingIndicator
import kotlinx.coroutines.flow.drop
import me.saket.telephoto.zoomable.DoubleClickToZoomListener
import me.saket.telephoto.zoomable.DynamicZoomSpec
import me.saket.telephoto.zoomable.DynamicZoomSpecInputs
import me.saket.telephoto.zoomable.DynamicZoomSpecScope
import me.saket.telephoto.zoomable.ZoomSpec
import me.saket.telephoto.zoomable.ZoomableState
import me.saket.telephoto.zoomable.coil3.ZoomableAsyncImage
import me.saket.telephoto.zoomable.rememberZoomableImageState
import me.saket.telephoto.zoomable.rememberZoomableState

private const val FitZoomLimit = 5f
private const val PixelZoomLimit = 2f
private const val DoubleTapZoom = 2.5f

private object DeepZoom : DynamicZoomSpec {
    override fun DynamicZoomSpecScope.compute(inputs: DynamicZoomSpecInputs): ZoomSpec {
        val fit = inputs.scaledContentBounds.size.maxDimension / inputs.unscaledContentSize.maxDimension
        return ZoomSpec(maxZoomFactor = if (fit * FitZoomLimit > PixelZoomLimit) fit * FitZoomLimit else PixelZoomLimit)
    }
}

private object ZoomOnDoubleTap : DoubleClickToZoomListener {
    override suspend fun onDoubleClick(state: ZoomableState, centroid: Offset) {
        if (state.isZoomed) state.resetZoom() else state.zoomBy(DoubleTapZoom, centroid)
    }
}

private val ZoomableState.isZoomed get() = (zoomFraction ?: 0f) > 0.01f

/** Full-screen images with pinch and double-tap zoom; swipe sideways through the feed the pin came from. */
@Composable
fun ImageViewerScreen(vm: ViewerViewModel, pinViewModel: @Composable (Int) -> PinViewModel, onBack: () -> Unit) {
    val pins = vm.pins
    var chrome by rememberSaveable { mutableStateOf(true) }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (pins.isEmpty()) {
            Box(Modifier.align(Alignment.Center)) {
                if (vm.failed) TextButton(onClick = onBack) { Text(stringResource(R.string.back)) } else PinryLoadingIndicator()
            }
        } else {
            val pager = rememberPagerState(initialPage = vm.start) { pins.size }
            LaunchedEffect(pager.currentPage, pins.size) { if (pager.currentPage >= pins.size - 3) vm.loadMore() }
            HorizontalPager(pager, beyondViewportPageCount = 1, key = { pins[it].id }) { page ->
                val pin = pins[page]
                val zoom = rememberZoomableState(DeepZoom)
                val zoomed by remember(zoom) { derivedStateOf { zoom.isZoomed } }
                val current = pager.settledPage == page
                LaunchedEffect(current) { if (!current) zoom.resetZoom(snap()) }
                LaunchedEffect(zoom) { snapshotFlow { zoomed }.drop(1).collect { chrome = !it } }
                Box(Modifier.fillMaxSize().dismissOnSwipeDown(enabled = !zoomed, onDismiss = onBack)) {
                    ZoomableAsyncImage(
                        model = rememberFullImageRequest(pin),
                        contentDescription = pin.description,
                        modifier = Modifier.fillMaxSize(),
                        state = rememberZoomableImageState(zoom),
                        onClick = { chrome = !chrome },
                        onDoubleClick = ZoomOnDoubleTap,
                    )
                }
            }
            val current = pinViewModel(pins[pager.currentPage.coerceAtMost(pins.lastIndex)].id)
            val download = rememberDownload(current)
            AnimatedVisibility(chrome, Modifier.align(Alignment.TopEnd), enter = fadeIn(), exit = fadeOut()) {
                FilledTonalIconButton(
                    onClick = { if (!current.downloaded) download() },
                    modifier = Modifier.statusBarsPadding().padding(8.dp),
                ) {
                    DownloadIcon(current)
                }
            }
            current.imageError?.let {
                Text(
                    it,
                    color = Color.White,
                    modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp),
                )
            }
        }
        AnimatedVisibility(chrome, enter = fadeIn(), exit = fadeOut()) {
            FilledTonalIconButton(onClick = onBack, modifier = Modifier.statusBarsPadding().padding(8.dp)) {
                Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.back))
            }
        }
    }
}
