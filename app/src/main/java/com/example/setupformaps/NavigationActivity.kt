package com.example.setupformaps

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.os.Looper
import android.widget.Button
import androidx.annotation.RequiresPermission
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.setupformaps.application.Constants
import com.example.setupformaps.application.Notifications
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

    private var mLocationPermissionGranted = false

    private var destinationId: String = ""

    private lateinit var notificationManager: Notifications

    // Location & Deviation tracking state
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var isInitialRoute = true

    private var anchorLocation: Location? = null
    private var hasSentIdleNotification = false

    private var userArrived = false


    /**
     * callback that is triggered whenever the user's route changes, most likely because
     * of route deviation (but also something like road closures)
     */
    private val routeChangedListener = Navigator.RouteChangedListener {

        //suppresses notification if navigation isn't running yet
        if (!mNavigator?.isGuidanceRunning!! || mNavigator?.routeSegments.isNullOrEmpty()) {
            return@RouteChangedListener
        }
        //suppresses notification when route is first generated
        else if (isInitialRoute) {
            isInitialRoute = false
            return@RouteChangedListener
        }
        //notify user of route deviation
        else {
            val context = applicationContext
            try{
                notificationManager.sendNotification(
                    getString(R.string.app_name),
                    getString(R.string.deviation_notification),
                    context,
                    Constants.NOTIFICATION_DEVIATION_ID)

            }
            catch (e: SecurityException){
                displayErrorActivity(getString(R.string.general_missing_perms_error))
            }



        }
    }

    private val locationCallback = object : LocationCallback() {
        @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
        override fun onLocationResult(result: LocationResult) {

            val current = result.lastLocation ?: return
            val currentTime = System.currentTimeMillis()
            var repeatIdleNotification =
                (currentTime - lastNotificationTimeMs) > Constants.IDLE_TIMEOUT_MS

            if (isUserIdle(current) && !userArrived) {
                if (!hasSentIdleNotification || repeatIdleNotification) {
                    notificationManager.sendNotification(
                        getString(R.string.app_name),
                        getString(R.string.idle_notification),
                        applicationContext,
                        Constants.NOTIFICATION_IDLE_ID
                    )
                    hasSentIdleNotification = true
                    lastNotificationTimeMs = System.currentTimeMillis()
                }
            } else {
                hasSentIdleNotification = false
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
                val context = applicationContext
                if (ActivityCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    //permission denied
                    displayErrorActivity(getString(R.string.general_missing_perms_error))
                }
                //permission granted
                notificationManager.sendNotification(
                    getString(R.string.app_name),
                    getString((R.string.arrival_notification)),
                    context,
                    Constants.NOTIFICATION_ARRIVAL_ID
                )

                // remove listener, so arrival only fires once if the user clicks on
                //the notification
                mNavigator?.removeArrivalListener(this)

                //disable idle notifications
                userArrived = true
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_navigation)

        //set the timer for idle notifications, in case of
        //revisiting the activity from a notification
        lastNotificationTimeMs = System.currentTimeMillis()

        //set destinationId. Defaults to computer history museum for now
        //   destinationId = intent.getStringExtra("destinationId")?: "ChIJm7NJkla3j4AR8vR-HWRxgOo";
        destinationId = "ChIJm7NJkla3j4AR8vR-HWRxgOo"

        intent?.getStringExtra("PLACE_ID")?.let {
            destinationId = it
        }

        // Initialize the Navigation SDK.
        initializeNavigationSdk()

        //initialize tracker for route deviation
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        val context = applicationContext
        notificationManager = Notifications(context)

        val cancelRouteButton: Button = findViewById(R.id.cancel_button_id)
        setupCancelRouteButton(cancelRouteButton)
        val sendNoteButton: Button = findViewById(R.id.note_button_id)
        setupNoteButton((sendNoteButton))


    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)

        //set the timer for idle notifications, in case of
        //revisiting the activity from a notification
        lastNotificationTimeMs = System.currentTimeMillis()

        val newPlaceId = intent.getStringExtra("PLACE_ID")
        if (!newPlaceId.isNullOrEmpty()) {
            destinationId = newPlaceId
            if (mNavigator != null) {
                navigateToPlace(destinationId, mRoutingOptions)
            }
        }
    }

    override fun onDestroy() {
        stopLocationTracking()
        val context = applicationContext
        notificationManager.clearNotifications(context)
        mNavigator?.removeRouteChangedListener(routeChangedListener)
        mNavigator?.removeArrivalListener(arrivalListener)
        mNavigator?.stopGuidance()
        super.onDestroy()
        //don't restart app here, should be done elsewhere, ie on an end route button
    }


    /**
     * Starts the Navigation SDK and sets the camera to follow the device's location. Calls the
     * navigateToPlace() method when the navigator is ready.
     */
    private fun initializeNavigationSdk() {
        /*
     * Request location permission, so that we can get the location of the
     * device. The result of the permission request is handled by a callback,
     * onRequestPermissionsResult.
     */
        if (ContextCompat.checkSelfPermission(
                this.applicationContext, Manifest.permission.ACCESS_FINE_LOCATION
            )
            == PackageManager.PERMISSION_GRANTED
        ) {
            mLocationPermissionGranted = true
        } else {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                PERMISSIONS_REQUEST_ACCESS_FINE_LOCATION
            )
        }

        if (!mLocationPermissionGranted) {
            displayErrorActivity(getString(R.string.general_missing_perms_error))
            return
        }

        // Get a navigator.
        NavigationApi.getNavigator(
            this,
            object : NavigationApi.NavigatorListener {
                /** Sets up the navigation UI when the navigator is ready for use.  */

                override fun onNavigatorReady(navigator: Navigator) {
                    val context = applicationContext
                    mNavigator = navigator
                    mNavFragment =
                        supportFragmentManager.findFragmentById(R.id.navigation_fragment) as NavigationFragment?

                    // Set the camera to follow the device location with 'TILTED' driving view.
                    mNavFragment?.getMapAsync { googleMap ->
                        if (ActivityCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_FINE_LOCATION
                            ) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            ) != PackageManager.PERMISSION_GRANTED
                        ) {
                            //permissions denied, send error message which will reset app
                            displayErrorActivity(
                                getString(R.string.general_missing_perms_error))
                        }

                        googleMap.followMyLocation(
                            CameraPerspective.TILTED

                        )
                        //removes compass ui button from Google Maps
                        googleMap.uiSettings.isCompassEnabled = false
                    }

                    //remove report button from navigation sdk
                    mNavFragment?.setReportIncidentButtonEnabled(false)


                    // Set the travel mode (DRIVING, WALKING, CYCLING, or TWO_WHEELER).
                    mRoutingOptions = RoutingOptions()
                    mRoutingOptions?.travelMode(RoutingOptions.TravelMode.WALKING)

                    mNavigator?.addRouteChangedListener(routeChangedListener)
                    mNavigator?.addArrivalListener(arrivalListener)


                    // Navigate to a place, specified by Place ID.
                    navigateToPlace(destinationId, mRoutingOptions)
                }

                /**
                 * Handles errors from the Navigation SDK.
                 *
                 * @param errorCode The error code returned by the navigator.
                 */
                override fun onError(@NavigationApi.ErrorCode errorCode: Int) {
                    val context = applicationContext
                    when (errorCode) {
                        NavigationApi.ErrorCode.NOT_AUTHORIZED -> displayErrorActivity(
                            getString(R.string.api_not_auth_error), context
                        )

                        NavigationApi.ErrorCode.TERMS_NOT_ACCEPTED -> displayErrorActivity(
                            getString(R.string.api_terms_error), context
                        )

                        NavigationApi.ErrorCode.NETWORK_ERROR -> displayErrorActivity(
                            getString(R.string.api_network_error), context
                        )

                        NavigationApi.ErrorCode.LOCATION_PERMISSION_MISSING -> displayErrorActivity(
                            getString(R.string.api_location_perms_error), context
                        )

                        else -> displayErrorActivity(
                            getString(R.string.api_misc_error), context
                        )

                    }
                }
            })
    }

    /**
     * Requests directions from the user's current location to a specific place (provided by the
     * Google Places API).
     */
    private fun navigateToPlace(placeId: String?, travelMode: RoutingOptions?) {
        val destination: Waypoint?
        try {
            destination = Waypoint.builder().setPlaceIdString(placeId).build()
        } catch (e: Waypoint.UnsupportedPlaceIdException) {
            displayErrorActivity(getString(R.string.nav_route_error))
            return
        }

        //reset navigator partially, in case of user clicking on
        //a notification and resuming the activity
        mNavigator?.stopGuidance()
        mNavigator?.simulator?.unsetUserLocation()

        // Create a future to await the result of the asynchronous navigator task.
        mNavigator?.setDestination(destination, travelMode) @RequiresPermission(
            allOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION]
        ) { routeDescription ->
            when (routeDescription.routeStatus) {
                Navigator.RouteStatus.OK -> {
                    // Hide the toolbar to maximize the navigation UI.
                    actionBar?.hide()

                    // disable voice audio guidance
                    val silentSettings = AudioGuidanceSettings.Builder()
                        .setGuidanceMode(AudioGuidanceSettings.GuidanceMode.SILENT)
                        .setVolumeLevel(AudioGuidanceSettings.VolumeLevel.NORMAL)
                        .build()

                    mNavigator?.setAudioGuidanceSettings(silentSettings)


                    // simulate vehicle progress along the route
                    mNavigator?.simulator?.simulateLocationsAlongExistingRoute(
                        SimulationOptions().speedMultiplier(20f)
                    )

                    // start turn-by-turn guidance along the current route.
                    mNavigator!!.startGuidance()

                    try {
                        startLocationTracking()
                    } catch (e: SecurityException) {
                        displayErrorActivity(
                            getString(R.string.general_missing_perms_error)
                        )
                    }

                    //simulate deviation notification at the beginning of the route

                    /*
                    mNavigator?.simulator?.setUserLocation(LatLng(
                         37.421, -122.076
                    ))
                    mNavigator?.simulator?.setUserLocation(LatLng(
                         37.44, -122.079
                    ))
                    */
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
        mLocationPermissionGranted = false
        when (requestCode) {
            PERMISSIONS_REQUEST_ACCESS_FINE_LOCATION -> {
                // If request is canceled, the result arrays are empty.
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    mLocationPermissionGranted = true
                }
            }
        }
    }

    /**
     * Shows a message on screen and in the log. Used when something goes wrong.
     *
     * @param errorMessage The message to display.
     */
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
            //are you sure popup?
            //then destroy everything
            //this is where we stop tracking users location!!
            stopLocationTracking()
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
        private var lastNotificationTimeMs: Long = 0

        // Set fields for requesting location permission.
        private const val PERMISSIONS_REQUEST_ACCESS_FINE_LOCATION = 1
    }
}