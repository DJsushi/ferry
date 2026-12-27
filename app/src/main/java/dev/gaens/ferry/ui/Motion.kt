package dev.gaens.ferry.ui

import android.content.Context
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import androidx.core.content.edit
import dev.gaens.ferry.ui.theme.FerryTheme

/**
 * The "Animations" setting. Every animation in a window multiplies its duration by [scaleFactor],
 * those inside Material's components too, so 0 turns all of them off. Android's own setting wins.
 */
class Motion(private val context: Context) : MotionDurationScale {
    // Not a DataStore: the share sheet needs the answer before it first slides in.
    private val prefs = context.getSharedPreferences("motion", Context.MODE_PRIVATE)
    private var on by mutableStateOf(prefs.getBoolean(ON, true))

    var enabled: Boolean
        get() = on
        set(value) {
            on = value
            prefs.edit { putBoolean(ON, value) }
        }

    override val scaleFactor get() =
        if (on) Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) else 0f

    private companion object {
        const val ON = "on"
    }
}

/** The activity's content in Ferry's theme, moving as [motion] says. */
fun ComponentActivity.setContent(motion: Motion, content: @Composable () -> Unit) =
    setContent(window.decorView.createLifecycleAwareWindowRecomposer(motion, lifecycle)) { FerryTheme(content) }

// The standard springs of Material's motion scheme, which Material3 1.4.0 keeps to itself.
/** For what moves or changes its size. */
fun <T> spatial() = spring<T>(dampingRatio = 0.9f, stiffness = 700f)
/** For what fades or changes its colour. */
fun <T> effects() = spring<T>(dampingRatio = 1f, stiffness = 1600f)
fun <T> fastEffects() = spring<T>(dampingRatio = 1f, stiffness = 3800f)

/** Material's "fade through", between places that have no direction. */
fun fadeThrough() = fadeIn(effects()) + scaleIn(spatial(), 0.92f) togetherWith fadeOut(fastEffects())

/** A plain fade, for parts of a bar or a sheet. Only a new [key] animates. With [resize] the height follows gradually. */
@Composable
fun <T> Fade(state: T, modifier: Modifier = Modifier, key: (T) -> Any? = { it }, resize: Boolean = false, content: @Composable AnimatedVisibilityScope.(T) -> Unit) {
    AnimatedContent(
        state, modifier, contentAlignment = Alignment.TopCenter, contentKey = key, label = "fade",
        transitionSpec = { ContentTransform(fadeIn(effects()), fadeOut(fastEffects()), sizeTransform = if (resize) SizeTransform { _, _ -> spatial() } else null) },
        content = content,
    )
}

/** Unfolds downwards and folds up again. Gaps belong inside [content], so that they fold too. */
@Composable
fun Appear(visible: Boolean, content: @Composable AnimatedVisibilityScope.() -> Unit) {
    AnimatedVisibility(
        visible,
        enter = expandVertically(spatial(), Alignment.Top) + fadeIn(effects()), exit = shrinkVertically(spatial(), Alignment.Top) + fadeOut(fastEffects()),
        content = content,
    )
}

/** A list row that fades in and out and glides to its new place. */
@Composable
fun LazyItemScope.moving(): Modifier {
    return Modifier.animateItem(effects(), spatial(), fastEffects())
}

/**
 * A bottom sheet for as long as there is a [value]. When that turns null it slides away, still showing the last one.
 * With [onRefuse] the user cannot close it: it springs back and calls that instead of [onDismiss].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T : Any> Sheet(value: T?, onDismiss: () -> Unit, onRefuse: (() -> Unit)? = null, content: @Composable ColumnScope.(T) -> Unit) {
    var shown by remember { mutableStateOf(value) }
    if (value != null) shown = value
    val held = shown ?: return
    val refuse by rememberUpdatedState(onRefuse.takeIf { value != null })
    // Remembered: a new function would make a new state, and the sheet would slide in again.
    val mayChange = remember { { to: SheetValue -> to != SheetValue.Hidden || refuse == null || false.also { refuse?.invoke() } } }
    // Fully open: a half-open sheet would hide the buttons at its end on small phones.
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true, mayChange)
    LaunchedEffect(value == null) {
        if (value == null) {
            sheet.hide()
            shown = null
        }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        BackHandler(refuse != null) { refuse?.invoke() } // on back the sheet would close without asking its state
        content(held)
    }
}
