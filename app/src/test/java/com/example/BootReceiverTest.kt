package com.example

import android.Manifest
import android.app.Application
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.service.BootReceiver
import com.example.service.LocationTrackingService
import com.example.service.TrackingResume
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BootReceiverTest {
    @Test
    fun startsByDefaultWithPermissionUnlessDisabledOrStopped() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val shadow = shadowOf(app)
        val state = TrackingResume(app)
        fun boot(): Intent? {
            BootReceiver().onReceive(app, Intent(Intent.ACTION_BOOT_COMPLETED))
            return shadow.nextStartedService
        }

        shadow.grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION)
        shadow.denyPermissions(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        assertEquals(true, state.enabled)
        assertNull(boot())
        shadow.grantPermissions(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        assertEquals(LocationTrackingService.ACTION_START, boot()?.action)
        state.setEnabled(false)
        assertNull(boot())
        state.setEnabled(true)
        state.setStopped(true)
        assertNull(boot())
        state.setStopped(false)
        assertEquals(LocationTrackingService.ACTION_START, boot()?.action)
    }
}
