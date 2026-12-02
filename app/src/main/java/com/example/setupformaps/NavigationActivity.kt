package com.example.setupformaps

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.os.Looper
import android.widget.Button
import androidx.annotation.RequiresPermission
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.example.setupformaps.application.Constants
import com.example.setupformaps.application.Notifications
import com.example.setupformaps.application.Permissions
import com.example.setupformaps.user.Commuter
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.GoogleMap.CameraPerspective
import com.google.android.libraries.navigation.ArrivalEvent
import com.google.android.libraries.navigation.AudioGuidanceSettings
import com.google.android.libraries.navigation.NavigationApi
import com.google.android.libraries.navigation.NavigationFragment
import com.google.android.libraries.navigation.Navigator
import com.google.android.libraries.navigation.RoutingOptions
import com.google.android.libraries.navigation.SimulationOptions
import com.google.android.libraries.navigation.Waypoint


/**
 * An activity that displays a map and a navigation UI, guiding the user from their current location
 * to a single, given destination.
 */
class NavigationActivity : AppCompatActivity() {
    private var mNavigator: Navigator? = null
    private var mNavFragment: NavigationFragment? = null
    private var mRoutingOptions: RoutingOptions? = null

    private var destinationId: String = ""

    private lateinit var notificationManager: Notifications

    // Location & Deviation tracking state
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    private val commuter: Commuter get() = user as Commuter

    private var anchorLocation: Location? = null
    private var userArrived = false


    //backups
    private var lastIdleNotificationMs = 0L
    private var lastDeviationNotificationMs = 0L


    /**
     * callback that is triggered whenever the user's route changes, most likely because
     * of route deviation (but also something like road closures)
     */

    @SuppressLint("MissingPermission")
    private val routeChangedListener = Navigator.RouteChangedListener {
        val navigator = mNavigator ?: return@RouteChangedListener

        //suppresses notification if navigation isn't running yet
        if (!navigator.isGuidanceRunning || navigator.routeSegments.isNullOrEmpty()) {
            return@RouteChangedListener
        }

        commuter.publishRoute(navigator.currentRouteSegment)
    }

    private val locationCallback = object : LocationCallback() {
        @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
        override fun onLocationResult(result: LocationResult) {
            val current = result.lastLocation ?: return
            if (userArrived) return

            commuter.updateLocation(current)
            val now = System.currentTimeMillis()

            if (commuter.distanceFromRoute() > Constants.DEVIATION_DISTANCE_M &&
                now - lastDeviationNotificationMs >= Constants.DEVIATION_REPEAT_MS
            ) {
                notificationManager.sendNotification(
                    getString(R.string.app_name),
                    getString(R.string.deviation_notification),
                    applicationContext,
                    Constants.NOTIFICATION_DEVIATION_ID
                )
                lastDeviationNotificationMs = now
            }

            if (isUserIdle(current) && now - lastIdleNotificationMs >= Constants.IDLE_REPEAT_MS) {
                notificationManager.sendNotification(
                    getString(R.string.app_name),
                    getString(R.string.idle_notification),
                    applicationContext,
                    Constants.NOTIFICATION_IDLE_ID
                )
                lastIdleNotificationMs = now
            }
        }
    }

    fun isUserIdle(current: Location): Boolean {
        val anchor = anchorLocation
        // First fix, or user moved outside IDLE_RADIUS -> set a new anchor
        if (anchor == null || anchor.distanceTo(current) > Constants.IDLE_RADIUS_M) {
            anchorLocation = current
            return false
        }


        // User has stayed within IDLE_RADIUS of anchor; check how long
        val idleDurationMs = System.currentTimeMillis() - anchor.time
        return idleDurationMs >= Constants.IDLE_TIMEOUT_MS
    }

    private val arrivalListener = object : Navigator.ArrivalListener {
        override fun onArrival(event: ArrivalEvent) {
            if (event.isFinalDestination) {
                userArrived = true
                commuter.clearRoute()
                stopLocationTracking()
                mNavigator?.removeArrivalListener(this)
                startActivity(Intent(this@NavigationActivity, ArrivalActivity::class.java))
                finish()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_navigation)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        notificationManager = Notifications(applicationContext)


        // no longer placeholder which is 15 hours away
        destinationId = user?.getCommuterDestinationId().orEmpty()

        val cancelRouteButton: Button = findViewById(R.id.cancel_button_id)
        setupCancelRouteButton(cancelRouteButton)
        val sendNoteButton: Button = findViewById(R.id.note_button_id)
        setupNoteButton(sendNoteButton)

        if (destinationId.isEmpty()) {
            displayErrorActivity(getString(R.string.nav_route_error))
            return
        }

        if (Permissions.isEnabled(Manifest.permission.ACCESS_FINE_LOCATION, applicationContext)) {
            initializeNavigationSdk()
        } else {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                PERMISSIONS_REQUEST_ACCESS_FINE_LOCATION
            )
        }
    }

    override fun onDestroy() {
        stopLocationTracking()
        commuter.clearRoute()


        notificationManager.clearNotifications(applicationContext)
        mNavigator?.removeRouteChangedListener(routeChangedListener)
        mNavigator?.removeArrivalListener(arrivalListener)
        mNavigator?.stopGuidance()
        mNavigator?.clearDestinations()
        super.onDestroy()
    }


    /**
     * Starts the Navigation SDK and sets the camera to follow the device's location. Calls the
     * navigateToPlace() method when the navigator is ready.
     */
    private fun initializeNavigationSdk() {
        NavigationApi.getNavigator(
            this,
            object : NavigationApi.NavigatorListener {
                @SuppressLint("MissingPermission")
                public override fun onNavigatorReady(navigator: Navigator) {
                    mNavigator = navigator
                    mNavFragment =
                        supportFragmentManager.findFragmentById(R.id.navigation_fragment) as NavigationFragment?

                    mNavFragment?.getMapAsync { googleMap ->
                        googleMap.followMyLocation(CameraPerspective.TILTED)
                        googleMap.uiSettings.isCompassEnabled = false
                    }

                    mNavFragment?.setReportIncidentButtonEnabled(false)

                    mRoutingOptions = RoutingOptions()
                    mRoutingOptions?.travelMode(RoutingOptions.TravelMode.WALKING)

                    mNavigator?.addRouteChangedListener(routeChangedListener)
                    mNavigator?.addArrivalListener(arrivalListener)

                    navigateToPlace(destinationId, mRoutingOptions)
                }

                public override fun onError(@NavigationApi.ErrorCode errorCode: Int) {
                    when (errorCode) {
                        NavigationApi.ErrorCode.NOT_AUTHORIZED -> displayErrorActivity(
                            getString(R.string.api_not_auth_error)
                        )

                        NavigationApi.ErrorCode.TERMS_NOT_ACCEPTED -> displayErrorActivity(
                            getString(R.string.api_terms_error)
                        )

                        NavigationApi.ErrorCode.NETWORK_ERROR -> displayErrorActivity(
                            getString(R.string.api_network_error)
                        )

                        NavigationApi.ErrorCode.LOCATION_PERMISSION_MISSING -> displayErrorActivity(
                            getString(R.string.api_location_perms_error)
                        )

                        else -> displayErrorActivity(getString(R.string.api_misc_error))
                    }
                }
            })
    }

    private fun navigateToPlace(placeId: String?, travelMode: RoutingOptions?) {
        val destination: Waypoint?
        try {
            destination = Waypoint.builder().setPlaceIdString(placeId).build()
        } catch (e: Waypoint.UnsupportedPlaceIdException) {
            displayErrorActivity(getString(R.string.nav_route_error))
            return
        }

        mNavigator?.stopGuidance()
        mNavigator?.simulator?.unsetUserLocation()

        mNavigator?.setDestination(destination, travelMode) @RequiresPermission(
            allOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION]
        ) { routeDescription ->
            when (routeDescription.routeStatus) {
                Navigator.RouteStatus.OK -> {

                    actionBar?.hide()

                    val silentSettings = AudioGuidanceSettings.Builder()
                        .setGuidanceMode(AudioGuidanceSettings.GuidanceMode.SILENT)
                        .setVolumeLevel(AudioGuidanceSettings.VolumeLevel.NORMAL)
                        .build()


                    mNavigator?.setAudioGuidanceSettings(silentSettings)

                    if (BuildConfig.DEBUG && Constants.USE_SIMULATOR) {
                        mNavigator?.simulator?.simulateLocationsAlongExistingRoute(
                            SimulationOptions().speedMultiplier(20f)
                        )
                    }

                    mNavigator!!.startGuidance()

                    commuter.setRoute(mNavigator?.currentRouteSegment)

                    try {
                        startLocationTracking()
                    } catch (e: SecurityException) {
                    }
                }

                Navigator.RouteStatus.NO_ROUTE_FOUND -> displayErrorActivity(getString(R.string.nav_route_error))


                Navigator.RouteStatus.NETWORK_ERROR -> displayErrorActivity(getString(R.string.nav_network_error))
                Navigator.RouteStatus.ROUTE_CANCELED -> displayErrorActivity(getString(R.string.nav_cancel_error))

                Navigator.RouteStatus.ROUTING_TIMEOUT -> displayErrorActivity(getString(R.string.nav_timeout_error))
                else -> displayErrorActivity(getString(R.string.nav_misc_error))
            }
        }
    }

    @RequiresPermission(allOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
    private fun startLocationTracking() {
        val locationRequest = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            Constants.UPDATE_LOOP_FREQUENCY_MS // Check every 2 seconds
        ).build()

        fusedLocationClient.requestLocationUpdates(
            locationRequest,
            locationCallback,
            Looper.getMainLooper()
        )
    }

    private fun stopLocationTracking() {
        fusedLocationClient.removeLocationUpdates(locationCallback)
    }

    /** Handles the result of the request for location permissions.  */
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == PERMISSIONS_REQUEST_ACCESS_FINE_LOCATION) {
            // If request is canceled, the result arrays are empty.
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                initializeNavigationSdk()
            } else {
                displayErrorActivity(getString(R.string.api_location_perms_error))
            }
        }
    }

    private fun displayErrorActivity(errorMessage: String) {
        val intent = Intent(this, ErrorPageActivity::class.java).apply {
            putExtra("ERROR_MESSAGE", errorMessage)
        }

        stopLocationTracking()
        mNavigator?.removeRouteChangedListener(routeChangedListener)
        mNavigator?.removeArrivalListener(arrivalListener)
        mNavigator?.stopGuidance()

        startActivity(intent)

        finish()
    }

    fun setupNoteButton(sendNoteButton: Button) {
        sendNoteButton.setOnClickListener {
            val intent = Intent(this, NoteViewActivity::class.java)
            startActivity(intent)
        }
    }

    fun setupCancelRouteButton(cancelRouteButton: Button) {
        cancelRouteButton.setOnClickListener {
            stopLocationTracking()
            commuter.clearRoute()
            mNavigator?.removeRouteChangedListener(routeChangedListener)
            mNavigator?.removeArrivalListener(arrivalListener)
            mNavigator?.stopGuidance()

            val context = applicationContext

            notificationManager.clearNotifications(context)

            val packageManager = context.packageManager
            val intent = packageManager.getLaunchIntentForPackage(context.packageName)
            val componentName = intent?.component
            val mainIntent = Intent.makeRestartActivityTask(componentName)
            context.startActivity(mainIntent)
            Runtime.getRuntime().exit(0)
        }
    }

    companion object {
        private const val PERMISSIONS_REQUEST_ACCESS_FINE_LOCATION = 1
    }
}