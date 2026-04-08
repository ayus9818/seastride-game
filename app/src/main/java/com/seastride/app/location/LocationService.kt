/**
 * LocationService
 *
 * Wrapper around FusedLocationProviderClient.
 * Requests GPS updates every 1–2 seconds.
 * Sends latest Location object back via callback.
 */


package com.seastride.app.location

import android.annotation.SuppressLint
import android.app.Application
import android.location.Location
import com.google.android.gms.location.*

class LocationService(application: Application) {
    private val fusedClient = LocationServices.getFusedLocationProviderClient(application)

    private val request = LocationRequest.Builder(
        Priority.PRIORITY_HIGH_ACCURACY, 2000 // every 2 seconds
    ).setMinUpdateIntervalMillis(1000).build()

    private var userCallback: ((Location) -> Unit)? = null
    private var locationCallback: LocationCallback? = null

    @SuppressLint("MissingPermission")
    fun startLocationUpdates(onUpdate: (Location) -> Unit) {
        userCallback = onUpdate

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { loc -> userCallback?.invoke(loc) }
            }
        }

        fusedClient.requestLocationUpdates(
            request,
            locationCallback as LocationCallback,
            null
        )
    }

    fun stop() {
        locationCallback?.let {
            fusedClient.removeLocationUpdates(it)
        }
    }
}
