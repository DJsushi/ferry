package dev.gaens.ferry.search

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import dev.gaens.ferry.R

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
