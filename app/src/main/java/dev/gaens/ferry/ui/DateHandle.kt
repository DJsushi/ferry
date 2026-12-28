package dev.gaens.ferry.ui

import android.content.Context
import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.HapticFeedbackConstantsCompat
import androidx.core.view.ViewCompat
import dev.gaens.ferry.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// All sizes and times are those of mockup.html in the change scroll-by-date.
/** How high the plate is at least, at each scale. */
private val HEIGHTS = listOf(82.dp, 96.dp, 110.dp)
/** How far from the edge plate and labels come from, and go to. */
private val HIDDEN = 30.dp
/** Stays free above the middle of the handle, for the header. */
private val ABOVE = 36.dp
/** What a finger can grab. */
private val GRIP = 48.dp to 64.dp
private const val ZOOM = 260
private val ZOOMING = CubicBezierEasing(0.2f, 0f, 0f, 1f)
private val PULLING = CubicBezierEasing(0.3f, 0f, 0.1f, 1f)

/** What a scale is laid on: the rows, and in pixels how far the middle of the handle and the list can go. */
private class Ground(val places: Places, val top: Float, val bottom: Float, val end: Float) {
    fun scale(size: Int, y: Float, place: Float) = Scale(size, y, place, top, bottom, end)
}

/** A finger holds the handle at the height [y], so many dp further [inwards] than where it came down. With [teach] the hint shows until the large scale is reached. */
private data class Held(val ground: Ground, val scale: Scale, val y: Float, val inwards: Float, val teach: Boolean)

/**
 * Scrolls a long [list] by date: a handle at its edge while it scrolls, and a plate and labels while a finger holds that. The list
 * has the [items], and what follows them is as high as [covered] by buttons. With [hint] it shows that pulling inwards is possible;
 * [onHeld] gets false each time the handle is grabbed with it, and true when it leads to the large scale. [onLeap] is called
 * before the list moves further than a screen at once. A [flight] takes over where the finger is too fast for the list.
 */
@Composable
fun DateHandle(
    list: LazyListState, items: List<DateItem>, covered: Dp, flight: Flight, modifier: Modifier = Modifier, hint: Boolean = false, onHeld: (understood: Boolean) -> Unit = {},
    onLeap: () -> Unit = {},
) {
    val density = LocalDensity.current
    /** Of each kind, as soon as one was on the screen. */
    val heights = remember(density) { mutableStateMapOf<ItemKind, Int>() }
    LaunchedEffect(heights, items) {
        snapshotFlow { list.layoutInfo.visibleItemsInfo }.collect { visible ->
            for (info in visible) items.getOrNull(info.index)?.takeIf { it.key == info.key && it.kind !in heights }?.let { heights[it.kind] = info.size }
        }
    }
    val height by remember(list) { derivedStateOf { if (flight.place(list) != null) flight.height else list.layoutInfo.run { viewportSize.height - afterContentPadding } } }
    val header = heights[ItemKind.HEADER] ?: return
    // Running downloads can fill the first screen; then their height stands for the others' until one of those shows.
    val row = heights[ItemKind.ROW] ?: heights[ItemKind.RUNNING] ?: return
    val running = heights[ItemKind.RUNNING] ?: row
    val places = remember(items, header, row, running) { Places(items, header, row, running) }
    if (places.height < 3 * height) return

    val ground = remember(places, height, covered, density) { with(density) {
        val top = ABOVE.toPx()
        Ground(places, top, maxOf(height - covered.toPx() - GRIP.second.toPx() / 2, top + 1), places.height + covered.toPx() - height)
    } }
    SideEffect { flight.lay(list, places, row, height, with(density) { covered.roundToPx() }) }
    fun place() = flight.place(list)?.roundToInt() ?: ground.places.of(list.firstVisibleItemIndex, list.firstVisibleItemScrollOffset)
    fun rest() = ground.run { top + (bottom - top) * (place() / end).coerceIn(0f, 1f) }
    fun jump(place: Float) {
        if (abs(place - place()) > height) onLeap()
        ground.places.at(place.roundToInt()).let { (index, offset) -> list.requestScrollToItem(index, offset) }
    }
    val time = remember(ground) { derivedStateOf { ground.places.time(place()) ?: 0 } }

    var held by remember { mutableStateOf<Held?>(null) }
    // Rows came or went: the topmost one stays, and the same scale begins anew there.
    SideEffect {
        val now = held
        if (now != null && now.ground !== ground) {
            val place = now.ground.places.moved(now.scale.place(now.y).roundToInt(), places).toFloat()
            held = now.copy(ground = ground, scale = ground.scale(now.scale.size, now.y.coerceIn(ground.top, ground.bottom), place))
            jump(place)
        }
    }
    BackHandler(held != null) {}

    val active = list.isScrollInProgress || held != null
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(active) {
        if (!active) delay(2000)
        shown = active
    }

    /** Where the handle was grabbed. What the finger holds stays there, or its movements would count twice. */
    var grabbed by remember { mutableFloatStateOf(0f) }
    /** How far the handle still is from its place after it was let go. */
    val slip = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    val view = LocalView.current
    val inwards = if (LocalLayoutDirection.current == LayoutDirection.Ltr) -1 else 1
    val grab by rememberUpdatedState { y: Float ->
        grabbed = rest()
        flight.grab(list)
        flight.lay(list, places, row, height, with(density) { covered.roundToPx() })
        val finger = (grabbed + y).coerceIn(ground.top, ground.bottom)
        val place = place().toFloat()
        held = Held(ground, ground.scale(0, finger, place), finger, 0f, hint)
        if (flight.rests) jump(place) // which also stops the list
        if (hint) onHeld(false)
    }
    val move by rememberUpdatedState { x: Float, y: Float, uptime: Long -> held?.let { before ->
        val finger = (grabbed + y).coerceIn(ground.top, ground.bottom)
        val pulled = x * inwards / density.density
        val place = before.scale.place(finger)
        if (!flight.leads(place, uptime, far = before.scale.size > 0)) jump(place)
        val scale = before.scale.pulled(pulled, finger)
        held = before.copy(scale = scale, y = finger, inwards = pulled, teach = before.teach && scale.size < 2)
        if (scale !== before.scale) ViewCompat.performHapticFeedback(view, HapticFeedbackConstantsCompat.SEGMENT_TICK)
        if (before.teach && scale.size == 2) onHeld(true)
    } }
    val letGo by rememberUpdatedState {
        flight.letGo()
        val from = held?.let { it.y - rest() } ?: 0f
        held = null
        // At once, or the handle would jump to its place for a moment.
        scope.launch(start = CoroutineStart.UNDISPATCHED) { slip.snapTo(from); slip.animateTo(0f, tween(200)) }
    }
    val drag = Modifier.pointerInput(Unit) {
        val middle = GRIP.second.toPx() / 2
        awaitEachGesture {
            val down = awaitFirstDown()
            down.consume()
            grab(down.position.y - middle)
            try {
                do {
                    val change = awaitPointerEvent().changes.find { it.id == down.id } ?: break
                    move(change.position.x - down.position.x, change.position.y - middle, change.uptimeMillis)
                    change.consume()
                } while (change.pressed)
            } finally {
                letGo()
            }
        }
    }

    AnimatedVisibility(shown, modifier.fillMaxSize(), enter = fadeIn(effects()), exit = fadeOut(effects())) {
        Box {
            Handle(held != null, time.value) { held?.y ?: (rest() + slip.value) }
            // Once let go, all of it fades where it was.
            var last by remember { mutableStateOf<Held?>(null) }
            held?.let { last = it }
            last?.let { Scales(held != null, it, time.value) }
            Box(Modifier.standing({ 0f }) { if (held == null) rest() else grabbed }.size(GRIP.first, GRIP.second).silent("grip").systemGestureExclusion().then(drag))
        }
    }
}

/** At the edge, and beside it the month and year of the [time] while nobody holds it. */
@Composable
private fun Handle(held: Boolean, time: Long, y: () -> Float) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val width by animateDpAsState(if (held) 32.dp else 26.dp, spatial(), label = "width")
    val word by animateFloatAsState(if (held) 0f else 1f, effects(), label = "word")
    val month = remember(time) { DateUtils.formatDateTime(context, time, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_NO_MONTH_DAY or DateUtils.FORMAT_SHOW_YEAR) }
    Text(
        month,
        Modifier.standing({ 36.dp.toPx() }, y).silent("date $month".takeIf { !held }).graphicsLayer { alpha = word }.plain(CircleShape, colors.surfaceContainer, 2.dp).padding(horizontal = 12.dp, vertical = 4.dp),
        colors.onSurface, style = CHIP, maxLines = 1,
    )
    Canvas(Modifier.standing({ 0f }, y).silent("handle").background(colors.primary, RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp)).size(width, 48.dp)) {
        val x = if (layoutDirection == LayoutDirection.Ltr) size.width / density - 17 else 7f
        scale(density, Offset.Zero) { arrow(x, 20f, up = true, 2f, colors.onPrimary); arrow(x, 28f, up = false, 2f, colors.onPrimary) }
    }
}

/** Plate, labels and hint for a finger, or on their way out after it [holds] the handle no longer. */
@Composable
private fun Scales(holds: Boolean, held: Held, time: Long) {
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val size = held.scale.size
    val edge = snapping(HIDDEN.value, if (holds) plateEdge(size, held.inwards) else HIDDEN.value)
    var tall by remember { mutableIntStateOf(0) }

    // On their way some go far beyond the list.
    Box(Modifier.fillMaxSize().clipToBounds()) { Labels(held.takeIf { holds }, tall / 2f) { edge.value } }

    val (month, year) = remember(time) { word(time, "LLL") to word(time, "y") }
    val seen by animateFloatAsState(if (holds) 1f else 0f, tween(150), label = "plate")
    val least by animateDpAsState(HEIGHTS[size], tween(200), label = "height")
    Column(
        Modifier.standing({ edge.value.dp.toPx() }) { held.y }.silent("plate $size $month $year".takeIf { holds }).graphicsLayer { alpha = seen }.onSizeChanged { tall = it.height }
            .plain(RoundedCornerShape(20.dp), colors.primary, 3.dp).widthIn(min = 76.dp).heightIn(min = least).padding(horizontal = 8.dp, vertical = 6.dp),
        Arrangement.spacedBy(3.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
    ) {
        Arrows(size + 1, up = true, colors.onPrimary)
        Text(month, color = colors.onPrimary, maxLines = 1, style = TextStyle(fontSize = 18.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold))
        Text(year, color = colors.onPrimary, maxLines = 1, style = TextStyle(fontSize = 13.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium))
        Arrows(size + 1, up = false, colors.onPrimary)
    }

    var teaching by remember { mutableStateOf(false) }
    val teach = holds && held.teach
    LaunchedEffect(teach) {
        if (teach) delay(350)
        teaching = teach
    }
    AnimatedVisibility(teaching, enter = fadeIn(tween(250)), exit = fadeOut(tween(250))) {
        Hint(further = size > 0) { hint -> with(density) {
            val away = (tall + hint) / 2 + 11.dp.toPx()
            if (held.y - away - hint / 2 < 0) held.y + away else held.y - away
        } }
    }
}

/** Moves with a spring [from] where it begins to the [goal]. */
@Composable
internal fun snapping(from: Float, goal: Float): Animatable<Float, AnimationVector1D> {
    val value = remember { Animatable(from) }
    val now by rememberUpdatedState(goal)
    // Not an effect for each goal: that ends the movement before the next one takes over its speed, and nothing moves while the finger does.
    LaunchedEffect(value) {
        // For a mass of 1: a stiffness of 420 with a damping of 26.
        snapshotFlow { now }.collect { launch { value.animateTo(it, spring(26 / (2 * sqrt(420f)), 420f)) } }
    }
    return value
}

/** A label on its way to its [goal], both as heights. */
private class Chip(start: Start, from: Float) {
    /** Changes when rows come or go above it. */
    var start by mutableStateOf(start)
    val y = Animatable(from)
    var goal by mutableFloatStateOf(from)
    var leaves by mutableStateOf(false)
}

/** They end where the plate does, at [edge], and do not show within its height, which is [plate] to each side of the finger. */
@Composable
private fun Labels(held: Held?, plate: Float, edge: () -> Float) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    /** Of one label, which grows with the text size. */
    val height = with(LocalDensity.current) { CHIP.lineHeight.toPx() + 6.dp.toPx() }
    val space = with(LocalDensity.current) { 8.dp.toPx() }
    var chips by remember { mutableStateOf(emptyList<Chip>()) }
    var before by remember { mutableStateOf<Held?>(null) }
    LaunchedEffect(held?.scale, held?.ground) {
        // As if the scale was zoomed: old ones move on to their new height while they fade, new ones come from their old height.
        val old = before?.scale.takeIf { before?.ground === held?.ground }
        before = held
        val there = chips.filterNot { it.leaves }.associateBy { it.start.period to it.start.time }
        val labels = held?.run { ground.places.labels(scale, height + space) }.orEmpty()
        val now = labels.map { (start, y) -> (there[start.period to start.time] ?: Chip(start, old?.height(start.place.toFloat()) ?: y)).also { it.start = start; it.goal = y } }
        val gone = chips - now.toSet()
        for (chip in gone) {
            chip.leaves = true
            if (old != null) chip.goal = held!!.scale.height(chip.start.place.toFloat())
        }
        chips = gone + now
        coroutineScope { for (chip in chips) launch { chip.y.animateTo(chip.goal, tween(ZOOM, easing = ZOOMING)) } }
        chips = now
    }
    for (chip in chips) key(chip) {
        val free = !chip.leaves && held != null && abs(chip.goal - held.y) > plate + height / 2 + space / 4
        var came by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { came = true }
        val seen by animateFloatAsState(if (free && came) 1f else 0f, tween(180), label = "label")
        val text = remember(chip.start) { context.label(chip.start) }
        Text(
            text,
            Modifier.standing({ edge().dp.toPx() }) { chip.y.value }.silent("label $text".takeIf { free }).graphicsLayer { alpha = seen }.plain(CircleShape, colors.surfaceContainerHighest, 1.dp).padding(horizontal = 11.dp, vertical = 3.dp),
            colors.onSurface, style = CHIP, maxLines = 1,
        )
    }
}

/** At the height that [y] gives for its own height. With [further] the first step is done. */
@Composable
private fun Hint(further: Boolean, y: (height: Int) -> Float) {
    val colors = MaterialTheme.colorScheme
    val text = stringResource(if (further) R.string.pull_further else R.string.pull_inwards)
    val time by rememberInfiniteTransition(label = "hint").animateFloat(0f, 1f, infiniteRepeatable(tween(1600, easing = LinearEasing)), label = "hint")
    Row(
        Modifier.fillMaxSize().layout { measurable, constraints ->
            val side = 8.dp.roundToPx()
            val pill = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0, maxWidth = constraints.maxWidth - 2 * side))
            layout(constraints.maxWidth, constraints.maxHeight) {
                pill.placeRelative(maxOf(side, constraints.maxWidth - 64.dp.roundToPx() - pill.width), (y(pill.height) - pill.height / 2f).roundToInt())
            }
        }.silent("hint $text").plain(RoundedCornerShape(22.dp), colors.primaryContainer, 4.dp).heightIn(min = 44.dp).padding(start = 12.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
        Arrangement.spacedBy(10.dp), Alignment.CenterVertically,
    ) {
        // The dot is pulled away from the edge and leaves a trail.
        Canvas(Modifier.size(44.dp, 24.dp)) {
            fun part(from: Float, to: Float) = ((time - from) / (to - from)).coerceIn(0f, 1f)
            val still = time == 1f // only with animations off
            val way = 28 * PULLING.transform(part(0.15f, 0.65f))
            val ltr = layoutDirection == LayoutDirection.Ltr
            scale(if (ltr) density else -density, density, Offset(if (ltr) 0f else size.width / (1 + density), 0f)) { // around the point that mirrors it within its own width
                val trail = if (still) 0.35f else 0.35f * (1 - part(0.65f, 0.85f))
                drawRoundRect(colors.onPrimaryContainer, Offset(if (still) 8f else 36 - way, 8f), Size(if (still) 28f else way, 8f), CornerRadius(4f), alpha = trail)
                drawCircle(colors.onPrimaryContainer, 7f, Offset(if (still) 36f else 36 - way, 12f), alpha = if (still) 1f else 1 - part(0.8f, 0.95f))
            }
        }
        Fade(text) { Text(it, color = colors.onPrimaryContainer, style = MaterialTheme.typography.labelLarge) }
    }
}

@Composable
private fun Arrows(count: Int, up: Boolean, color: Color) = Canvas(Modifier.size(16.dp, (count * 7 + 2).dp)) {
    scale(density, Offset.Zero) { repeat(count) { arrow(3f, it * 7 + if (up) 7f else 2f, up, 2.2f, color) } }
}

/** From its left end at [x] and [y], 10 wide and 5 high. */
private fun DrawScope.arrow(x: Float, y: Float, up: Boolean, width: Float, color: Color) {
    val tip = if (up) -5f else 5f
    val path = Path().apply { moveTo(x, y); relativeLineTo(5f, tip); relativeLineTo(5f, -tip) }
    drawPath(path, color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private val CHIP = TextStyle(fontSize = 13.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)

/** Not a Surface, which would keep touches from the rows below. */
private fun Modifier.plain(shape: Shape, color: Color, shadow: Dp) = shadow(shadow, shape).background(color, shape)

/** Hidden from screen readers, which move by headers instead. Tests find it by its [name], unless it is invisible or on its way out. */
private fun Modifier.silent(name: String?) = clearAndSetSemantics { if (name != null) testTag = name }

/** So far from the end of the space it is in, with its middle at the height [y], both in pixels. */
private fun Modifier.standing(end: Density.() -> Float, y: () -> Float) = layout { measurable, constraints ->
    val it = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
    layout(constraints.maxWidth, constraints.maxHeight) { it.placeRelative((constraints.maxWidth - end() - it.width).roundToInt(), (y() - it.height / 2f).roundToInt()) }
}

private fun word(time: Long, pattern: String) = SimpleDateFormat(pattern, Locale.getDefault()).format(Date(time))

/** "5 Nov", "Nov", or "Nov 2026" for the first one of a year, "2026" */
private fun Context.label(start: Start): String {
    fun format(flags: Int) = DateUtils.formatDateTime(this, start.time, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH or flags)
    return when (start.period) {
        Period.DAY -> format(DateUtils.FORMAT_NO_YEAR)
        Period.MONTH -> if (start.newYear) format(DateUtils.FORMAT_NO_MONTH_DAY or DateUtils.FORMAT_SHOW_YEAR) else word(start.time, "LLL")
        Period.YEAR -> word(start.time, "y")
    }
}
