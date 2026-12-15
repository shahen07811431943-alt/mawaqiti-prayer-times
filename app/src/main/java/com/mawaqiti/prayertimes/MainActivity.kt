package com.mawaqiti.prayertimes

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.mawaqiti.prayertimes.engine.GeoPoint

class MainActivity : ComponentActivity() {
    private var currentPoint by mutableStateOf<GeoPoint?>(null)
    private var activeLocationListener: LocationListener? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var locationTimeout: Runnable? = null

    private val locationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            refreshLocation()
            requestFreshLocation()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        refreshLocation()
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize(), color = Ui.cream) {
                    MawaqitiApp(
                        point = currentPoint,
                        onRequestLocation = ::requestLocation
                    )
                }
            }
        }
    }

    private fun requestLocation() {
        val fine = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!fine && !coarse) {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
            return
        }
        refreshLocation()
        requestFreshLocation()
    }

    private fun refreshLocation() {
        if (!hasLocationPermission()) return
        val manager = getSystemService(LOCATION_SERVICE) as LocationManager
        val candidates = manager.getProviders(true).mapNotNull { provider ->
            try {
                manager.getLastKnownLocation(provider)
            } catch (_: SecurityException) {
                null
            }
        }.filter { System.currentTimeMillis() - it.time < 24L * 60L * 60L * 1000L }
        val best = candidates.minByOrNull { it.accuracy }
        if (best != null) currentPoint = best.toGeoPoint()
    }

    private fun requestFreshLocation() {
        if (!hasLocationPermission()) return
        val manager = getSystemService(LOCATION_SERVICE) as LocationManager
        val providers = manager.getProviders(true)
        if (providers.isEmpty()) return

        activeLocationListener?.let { manager.removeUpdates(it) }
        locationTimeout?.let { mainHandler.removeCallbacks(it) }
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                currentPoint = location.toGeoPoint()
                manager.removeUpdates(this)
                locationTimeout?.let { mainHandler.removeCallbacks(it) }
                locationTimeout = null
                activeLocationListener = null
            }

            @Deprecated("Deprecated by Android")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
            override fun onProviderEnabled(provider: String) = Unit
            override fun onProviderDisabled(provider: String) = Unit
        }
        activeLocationListener = listener
        val timeout = Runnable {
            activeLocationListener?.let { manager.removeUpdates(it) }
            activeLocationListener = null
            locationTimeout = null
        }
        locationTimeout = timeout
        mainHandler.postDelayed(timeout, 20_000L)
        providers.forEach { provider ->
            try {
                manager.requestLocationUpdates(
                    provider, 1_000L, 0f, listener, Looper.getMainLooper()
                )
            } catch (_: SecurityException) {
                // Permission can be revoked while the activity is open.
            } catch (_: IllegalArgumentException) {
                // A provider may disappear while requesting an update.
            }
        }
    }

    private fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

    private fun Location.toGeoPoint(): GeoPoint {
        val known = Build.VERSION.SDK_INT >= 26 && hasAltitude()
        return GeoPoint(
            latitude = latitude,
            longitude = longitude,
            elevationMeters = if (known) altitude else 0.0,
            elevationKnown = known
        )
    }

    override fun onDestroy() {
        activeLocationListener?.let {
            val manager = getSystemService(LOCATION_SERVICE) as LocationManager
            try {
                manager.removeUpdates(it)
            } catch (_: SecurityException) {
                // No action needed during teardown.
            }
        }
        activeLocationListener = null
        locationTimeout?.let { mainHandler.removeCallbacks(it) }
        locationTimeout = null
        super.onDestroy()
    }
}
