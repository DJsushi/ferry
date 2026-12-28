package dev.gaens.ferry.fetch

import android.app.Application
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowNetworkCapabilities

@RunWith(AndroidJUnit4::class)
class OnlineTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()

    @Test fun `only a network that leads to the internet counts`() {
        val manager = shadowOf(app.getSystemService(ConnectivityManager::class.java))
        val network = app.getSystemService(ConnectivityManager::class.java).activeNetwork!!
        val capabilities = ShadowNetworkCapabilities.newInstance()
        manager.setNetworkCapabilities(network, capabilities)
        assertFalse(FetchWorker.online(app))
        shadowOf(capabilities).addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        assertTrue(FetchWorker.online(app))
        manager.setDefaultNetworkActive(false)
        manager.setActiveNetworkInfo(null)
        assertFalse(FetchWorker.online(app))
    }
}
