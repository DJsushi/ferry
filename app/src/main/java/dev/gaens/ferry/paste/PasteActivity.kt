package dev.gaens.ferry.paste

import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import dev.gaens.ferry.share.ShareAction
import dev.gaens.ferry.share.SharedLink
import dev.gaens.ferry.ui.Motion
import dev.gaens.ferry.ui.setContent

/** For apps that can copy a link but not share it: hands the copied link to "Ferry Save" or "Ferry Send". */
class PasteActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // As dark as Material's scrim; the theme, made for the sheet, turns it off for dialogs too.
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        window.setDimAmount(0.32f)
        setContent(Motion(this)) { PasteDialog(::copiedLink, ::share, ::finish) }
    }

    private fun copiedLink(): String? {
        val clipboard = getSystemService(ClipboardManager::class.java)
        // Unlike the content, the description can be read without Android telling the user.
        if (clipboard.primaryClipDescription?.hasMimeType("text/*") != true) return null
        val copied = clipboard.primaryClip?.getItemAt(0) ?: return null
        return SharedLink.parse("${copied.text ?: copied.uri}")?.url
    }

    private fun share(action: ShareAction, text: String) {
        val entry = if (action == ShareAction.SAVE) "ShareSave" else "ShareSend"
        startActivity(
            Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                .setComponent(ComponentName(this, "dev.gaens.ferry.$entry")),
        )
        finish()
    }
}
