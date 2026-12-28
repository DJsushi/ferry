package dev.gaens.ferry.search

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.gaens.ferry.R
import kotlinx.coroutines.delay

/** The [label] says what the search looks in. */
@Composable
fun SearchField(query: String, label: String, modifier: Modifier, onQuery: (String) -> Unit) {
    val focus = LocalFocusManager.current
    TextField(
        query, onQuery, modifier.fillMaxWidth(), singleLine = true, shape = MaterialTheme.shapes.extraLarge, textStyle = MaterialTheme.typography.bodyLarge,
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        trailingIcon = if (query.isEmpty()) null else ({ IconButton({ onQuery("") }) { Icon(painterResource(R.drawable.ic_close), stringResource(R.string.clear_search)) } }),
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search), keyboardActions = KeyboardActions { focus.clearFocus() },
        colors = TextFieldDefaults.colors(focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent),
    )
}

/** Tells a screen reader how many items a search left, once typing pauses. [asked] is what it was for. */
@Composable
fun Finds(asked: Any, count: Int) {
    val text = if (count == 0) stringResource(R.string.nothing_found) else stringResource(R.string.found_count, count)
    var said by remember { mutableStateOf("") }
    LaunchedEffect(asked, count) {
        said = ""
        delay(1000)
        said = text
    }
    if (said.isNotEmpty()) Box(Modifier.size(1.dp).semantics { liveRegion = LiveRegionMode.Polite; contentDescription = said })
}

/** The [text] with the [parts] of it that a search found. */
@Composable
fun marked(text: String, parts: List<IntRange>): AnnotatedString {
    val style = SpanStyle(MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
    return buildAnnotatedString {
        append(text)
        parts.forEach { addStyle(style, it.first, it.last + 1) }
    }
}
