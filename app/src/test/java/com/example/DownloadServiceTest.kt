package com.example

import android.app.Application
import android.content.pm.ServiceInfo
import androidx.test.core.app.ApplicationProvider
import com.example.data.download.DownloadService
import com.example.data.download.EnqueueResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DownloadServiceTest {
    private val app = ApplicationProvider.getApplicationContext<Application>() as SonoraApplication

    @Test
    fun `starting a download asks for the foreground service`() {
        val result = app.container.downloadManager.enqueue("https://youtu.be/jNQXAC9IVRw")
        assertEquals(EnqueueResult.STARTED, result)
        assertEquals(DownloadService::class.java.name, shadowOf(app).nextStartedService?.component?.className)
    }

    @Test
    fun `service enters the foreground and stops when nothing is downloading`() {
        val service = Robolectric.buildService(DownloadService::class.java).create().startCommand(0, 1).get()
        assertNotNull(shadowOf(service).lastForegroundNotification)
        assertEquals(ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC, service.foregroundServiceType)
        assertTrue(shadowOf(service).isStoppedBySelf)
    }
}
