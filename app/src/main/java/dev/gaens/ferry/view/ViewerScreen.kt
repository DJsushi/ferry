package dev.gaens.ferry.view

import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleStartEffect
import dev.gaens.ferry.R
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.recent.Download
import dev.gaens.ferry.recent.groups
import dev.gaens.ferry.ui.effects
import dev.gaens.ferry.ui.fastEffects
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The photos and videos of the share with the file [key] that are there, in the order of its page. Empty if the file itself is not there. */
fun List<Download>.viewable(key: String): List<Download> {
    val seen = filter { it.location != null && it.choice.type != MediaType.AUDIO }
    return seen.groups().find { files -> files.any { it.key == key } }.orEmpty()
}

/** Photos and videos full screen, one after the other, beginning with the one at [start]. [photo] reads one, or gives null if this phone cannot. [onControls] says whether the controls show. */
@Composable
fun ViewerScreen(
    files: List<Download>, start: Int, player: Player, uri: (Download) -> Uri, photo: suspend (Download) -> Bitmap?,
    onBack: () -> Unit, onSend: (Download) -> Unit, onElsewhere: (Download) -> Unit, onControls: (Boolean) -> Unit = {},
) = MaterialTheme(darkColorScheme()) {
    val pager = rememberPagerState(start) { files.size }
    val page = pager.settledPage
    val file = files[page]
    val video = file.choice.type == MediaType.VIDEO
    val zoom = remember(page) { Zoom() }
    LaunchedEffect(page) { if (video) player.open(uri(file), true) else player.close() }

    var controls by rememberSaveable { mutableStateOf(true) }
    val tell by rememberUpdatedState(onControls)
    LaunchedEffect(controls) { tell(controls) }
    LifecycleStartEffect(Unit) { controls = true; onStopOrDispose {} } // Android 9 shows its bars again
    val reader = LocalContext.current.getSystemService(AccessibilityManager::class.java)
    val patience = LocalAccessibilityManager.current
    LaunchedEffect(page, controls, player.playing, player.dragging) {
        if (!controls || !player.playing || player.dragging) return@LaunchedEffect
        delay(patience?.calculateRecommendedTimeoutMillis(CONTROLS_MS, containsControls = true) ?: CONTROLS_MS)
        if (!reader.isTouchExplorationEnabled) controls = false
    }
    LaunchedEffect(player.over, player.failed) { if (player.over || player.failed) controls = true }
    val view = LocalView.current
    DisposableEffect(player.playing) {
        view.keepScreenOn = player.playing
        onDispose { view.keepScreenOn = false }
    }

    Surface(Modifier.fillMaxSize(), color = Color.Black, contentColor = Color.White) {
        // Swiping moves an enlarged photo instead.
        HorizontalPager(pager, userScrollEnabled = zoom.scale == 1f, key = { files[it].key }) {
            val shown = files[it]
            val tap = Modifier.fillMaxSize().semantics { contentDescription = shown.title }
            if (shown.choice.type == MediaType.VIDEO) Box(tap.pointerInput(Unit) { detectTapGestures { controls = !controls } }, Alignment.Center) {
                if (it != page) return@Box
                if (player.failed) Unknown { onElsewhere(shown) } else Video(player)
            } else Photo(shown, photo, if (it == page) zoom else remember { Zoom() }, tap, { controls = !controls }) { onElsewhere(shown) }
        }
        AnimatedVisibility(controls, enter = fadeIn(effects()), exit = fadeOut(fastEffects())) {
            Box(Modifier.fillMaxSize()) {
                Bar(Alignment.TopCenter) {
                    IconButton(onBack) { Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back)) }
                    Text(if (files.size > 1) "${page + 1} / ${files.size}" else "", Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
                    IconButton({ onElsewhere(file) }) { Icon(painterResource(R.drawable.ic_open), stringResource(R.string.open_elsewhere)) }
                    IconButton({ onSend(file) }) { Icon(painterResource(R.drawable.ic_send), stringResource(R.string.action_send)) }
                }
                if (video && !player.failed) Bar(Alignment.BottomCenter) {
                    PlayButton(player)
                    SeekBar(player, Modifier.weight(1f).padding(start = 4.dp, end = 16.dp))
                }
            }
        }
    }
}

/** How long the controls stay over a video that nobody touches. */
private const val CONTROLS_MS = 3000L

/** Plays, pauses or plays again. */
@Composable
internal fun PlayButton(player: Player) = IconButton(player::toggle) {
    if (player.playing) Icon(painterResource(R.drawable.ic_pause), stringResource(R.string.pause))
    else if (player.over) Icon(painterResource(R.drawable.ic_replay), stringResource(R.string.play_again))
    else Icon(painterResource(R.drawable.ic_play), stringResource(R.string.play))
}

/** Controls at the top or bottom, on a shade that keeps them readable over bright pictures. They stay in place when Android's own bars go. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BoxScope.Bar(at: Alignment, content: @Composable RowScope.() -> Unit) {
    val shade = listOf(Color.Black.copy(alpha = 0.7f), Color.Transparent)
    val top = at == Alignment.TopCenter
    // Android 9 forgets the first while the bars are away.
    val insets = WindowInsets.systemBarsIgnoringVisibility.union(WindowInsets.systemBars).union(WindowInsets.displayCutout)
    Row(
        Modifier.align(at).fillMaxWidth().background(Brush.verticalGradient(if (top) shade else shade.reversed()))
            // Taps between the buttons are not meant for the picture.
            .pointerInput(Unit) { detectTapGestures {} }
            .windowInsetsPadding(insets.only(WindowInsetsSides.Horizontal + if (top) WindowInsetsSides.Top else WindowInsetsSides.Bottom))
            .padding(start = 8.dp, end = 8.dp, top = if (top) 8.dp else 24.dp, bottom = if (top) 24.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically, content = content,
    )
}

@Composable
private fun Video(player: Player) = AndroidView(
    {
        TextureView(it).apply {
            surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                override fun onSurfaceTextureAvailable(texture: SurfaceTexture, width: Int, height: Int) { player.surface = Surface(texture) }
                override fun onSurfaceTextureSizeChanged(texture: SurfaceTexture, width: Int, height: Int) {}
                override fun onSurfaceTextureUpdated(texture: SurfaceTexture) {}
                override fun onSurfaceTextureDestroyed(texture: SurfaceTexture): Boolean = true.also { player.surface = null }
            }
        }
    },
    if (player.ratio > 0) Modifier.aspectRatio(player.ratio) else Modifier.fillMaxSize(),
)

@Composable
private fun Photo(file: Download, read: suspend (Download) -> Bitmap?, zoom: Zoom, modifier: Modifier, onTap: () -> Unit, onElsewhere: () -> Unit) {
    val result by produceState<Result<Bitmap?>?>(null, file.key) { value = Result.success(read(file)) }
    val bitmap = (result ?: return Box(modifier)).getOrNull()
    if (bitmap == null) return Box(modifier.pointerInput(Unit) { detectTapGestures { onTap() } }, Alignment.Center) { Unknown(onElsewhere) }
    val scope = rememberCoroutineScope()
    zoom.photo = Size(bitmap.width.toFloat(), bitmap.height.toFloat())
    Image(
        bitmap.asImageBitmap(), null,
        modifier.onSizeChanged { zoom.fit(it.toSize()) }.pointerInput(zoom) { zoom.follow(this) }.pointerInput(zoom) {
            detectTapGestures(onTap = { onTap() }, onDoubleTap = { at ->
                scope.launch { animate(zoom.scale, if (zoom.scale > 1f) 1f else 2.5f, animationSpec = spring(stiffness = 700f)) { scale, _ -> zoom.by(scale / zoom.scale, at - zoom.center) } }
            })
        }.graphicsLayer { scaleX = zoom.scale; scaleY = zoom.scale; translationX = zoom.offset.x; translationY = zoom.offset.y },
        contentScale = ContentScale.Fit,
    )
}

/** In place of a file that this phone cannot show. */
@Composable
private fun Unknown(onElsewhere: () -> Unit) = Column(Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
    Text(stringResource(R.string.cannot_show), textAlign = TextAlign.Center)
    OutlinedButton(onElsewhere, Modifier.padding(top = 16.dp)) { Text(stringResource(R.string.open_elsewhere)) }
}

/** How far a photo is enlarged, and moved from the middle. */
internal class Zoom {
    var scale by mutableFloatStateOf(1f)
        private set
    var offset by mutableStateOf(Offset.Zero)
        private set
    var photo = Size.Zero
    private var screen = Size.Zero
    val center get() = Offset(screen.width / 2, screen.height / 2)

    /** The [screen], which changes when the phone is turned. */
    fun fit(screen: Size) {
        this.screen = screen
        by(1f, Offset.Zero)
    }

    /** Enlarges around [focus], which is seen from the middle of the screen, and moves by [pan], but never past the edges of the photo. */
    fun by(factor: Float, focus: Offset, pan: Offset = Offset.Zero) {
        val to = (scale * factor).coerceIn(1f, 6f)
        val moved = focus - (focus - offset) * (to / scale) + pan
        val fit = minOf(screen.width / photo.width, screen.height / photo.height)
        val x = maxOf(0f, (photo.width * fit * to - screen.width) / 2)
        val y = maxOf(0f, (photo.height * fit * to - screen.height) / 2)
        scale = to
        offset = Offset(moved.x.coerceIn(-x, x), moved.y.coerceIn(-y, y))
    }

    /** Follows two fingers, or one on an enlarged photo. All others stay for swiping and tapping. */
    suspend fun follow(input: PointerInputScope) = with(input) {
        awaitEachGesture {
            var way = Offset.Zero
            var moves = false
            awaitFirstDown(requireUnconsumed = false)
            do {
                val event = awaitPointerEvent()
                val fingers = event.changes.count { it.pressed }
                if (fingers > 1 || fingers == 1 && scale > 1f) {
                    way += event.calculatePan()
                    moves = moves || fingers > 1 || way.getDistance() > viewConfiguration.touchSlop // else it may be a tap
                    if (moves) {
                        by(event.calculateZoom(), event.calculateCentroid() - center, event.calculatePan())
                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                    }
                }
            } while (event.changes.any { it.pressed })
        }
    }
}
