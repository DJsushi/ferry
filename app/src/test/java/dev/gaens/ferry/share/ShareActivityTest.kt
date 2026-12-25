package dev.gaens.ferry.share

import android.content.ComponentName
import android.content.Intent
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.shadows.ShadowToast

@RunWith(AndroidJUnit4::class)
class ShareActivityTest {
    private fun share(text: String, alias: String = "ShareSave"): Intent =
        Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
            .setComponent(ComponentName(ApplicationProvider.getApplicationContext(), "dev.gaens.ferry.$alias"))

    private fun assertClosesWith(text: String, message: String) {
        ActivityScenario.launch<ShareActivity>(share(text)).use { scenario ->
            assertEquals(message, ShadowToast.getTextOfLatestToast())
            assertEquals(Lifecycle.State.DESTROYED, scenario.state)
        }
    }

    @Test fun `text without a link closes with no link found`() =
        assertClosesWith("just some words", "No link found")

    @Test fun `spotify playlist closes with not supported`() =
        assertClosesWith("https://open.spotify.com/playlist/37i9dQZF1DXcBWIGoYBM5M?si=x",
            "Albums and playlists aren't supported yet")
}
