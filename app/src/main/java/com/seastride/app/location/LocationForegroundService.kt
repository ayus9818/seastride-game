/**
 * LocationForegroundService
 *
 * Foreground service that keeps GPS tracking alive
 * when the app is in the background.
 * Shows a notification while active.
 */


package com.seastride.app.location

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.*
import com.seastride.app.R

class LocationForegroundService : Service() {

    private lateinit var fusedClient: FusedLocationProviderClient
    private lateinit var locationRequest: LocationRequest
    private var callback: LocationCallback? = null

    override fun onCreate() {
        super.onCreate()

        // Location client
        fusedClient = LocationServices.getFusedLocationProviderClient(this)

        // Location request: every 2 seconds
        locationRequest = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY, 2000
        ).setMinUpdateIntervalMillis(1000).build()

        // Create notification channel (required Android 8+)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(
            NOTIF_ID,
            buildNotification("Tracking location in background")
        )
        startLocationUpdates()
        return START_STICKY
    }

    private fun startLocationUpdates() {
        callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                // TODO: forward this location to ViewModel or save in DB
            }
        }

        try {
            fusedClient.requestLocationUpdates(
                locationRequest,
                callback!!,
                mainLooper
            )
        } catch (e: SecurityException) {
            e.printStackTrace()
        }
    }

    private fun buildNotification(content: String): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("SeaStride")
            .setContentText(content)
            .setSmallIcon(R.mipmap.ic_launcher) // ✅ your app icon
            .setOngoing(true) // can't swipe away
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "SeaStride Location Service",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        callback?.let { fusedClient.removeLocationUpdates(it) }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "seastride_location_channel"
        private const val NOTIF_ID = 1
    }
}
