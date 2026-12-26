package dev.gaens.ferry.paste

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import dev.gaens.ferry.R
import dev.gaens.ferry.share.ShareAction
import dev.gaens.ferry.share.SharedLink
import dev.gaens.ferry.ui.theme.FerryTheme

/** Asks for a link and what to do with it. [copied] reads the link on the clipboard, if there is one. */
@Composable
fun PasteDialog(copied: () -> String?, onShare: (ShareAction, String) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    var read by rememberSaveable { mutableStateOf(false) }
    val field = remember { FocusRequester() }
    @Composable fun Share(action: ShareAction, name: Int) =
        TextButton({ onShare(action, text) }, enabled = SharedLink.parse(text) != null) { Text(stringResource(name)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.paste_link)) },
        text = {
            // Android hands the clipboard only to a window that has the focus.
            val focused = LocalWindowInfo.current.isWindowFocused
            LaunchedEffect(focused) {
                if (!focused) return@LaunchedEffect
                if (!read) {
                    read = true
                    copied()?.let { text = it }
                }
                if (text.isEmpty()) field.requestFocus()
            }
            OutlinedTextField(
                text, { text = it }, Modifier.fillMaxWidth().focusRequester(field), label = { Text(stringResource(R.string.link)) },
                placeholder = { Text("https://…") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri), singleLine = true,
            )
        },
        dismissButton = { Share(ShareAction.SAVE, R.string.default_save) },
        confirmButton = { Share(ShareAction.SEND, R.string.default_send) },
    )
}

@Preview @Composable private fun PasteDialogPreview() = FerryTheme { PasteDialog({ "https://www.reddit.com/r/x/comments/1" }, { _, _ -> }, {}) }
