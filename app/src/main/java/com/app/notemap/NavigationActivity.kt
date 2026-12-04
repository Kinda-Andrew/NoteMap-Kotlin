package com.app.notemap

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
import com.example.notemap.R
import com.app.notemap.application.Constants
import com.app.notemap.application.Notifications
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.GoogleMap.CameraPerspective
import com.google.android.gms.maps.model.LatLng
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
 * It sends notifications if the user is idle or deviates from their route, and another notification
 * once the user arrives at their destination.
 * Also has multiple ways of disabling tracking from the user's location,
 * so the app never has location information outside of this activity or maps
 * activity
 */
class NavigationActivity : AppCompatActivity() {

    private var mNavigator: Navigator? = null
    private var mNavFragment: NavigationFragment? = null
    private var mRoutingOptions: RoutingOptions? = null


    private var mLocationPermissionGranted = false


    private lateinit var notificationManager: Notifications


    private var isInitialRoute = true

    private var anchorLocation: Location? = null

    private var hasSentIdleNotification = false
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var userArrived = false


    /**
     * callback that is triggered whenever the user's route changes. This is the best way to
     * handle route deviation, as the deviated enough to force navigation to reroute them.
     * The first few notifications may be sent in error, as the navigator sometimes reroutes
     * on startup, as it decides which route is best. As a result, they are suppressed and
     * return early.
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
            try {
                notificationManager.sendNotification(
                    getString(R.string.app_name),
                    getString(R.string.deviation_notification),
                    context,
                    Constants.NOTIFICATION_DEVIATION_ID
                )

            } catch (e: SecurityException) {
                displayErrorActivity(getString(R.string.general_missing_perms_error))
            }


        }
    }

    /**
     * callback from navigation. Takes in the user location,
     * and sends idle notifications if the user is idle.
     * It also resends idle notification if the user stays idle.
     * Idle notifications are not sent if the user has arrived at their destination
     */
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

    /**
     * evaluates if the user is idle.
     * If they are, return true. else, return false.
     * It is calculated by taking an old location of the user, and seeing
     * if it is within a Constants.IDLE_RADIUS_M.
     * If they are within the radius, how long they've been in the radius
     * determines if they are idle or not
     * if they are not in the radius, update the old position with the current
     * position.
     */
    private fun isUserIdle(current: Location): Boolean {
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

    /**
     * listens for the user to arrive at their destination
     * This sends a notification encouraging the user to end their route.
     * This notification only sends once.
     */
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

    /**
     * creates the two buttons on top of the navigation instructions, one which views
     * the user's note, and one which ends the route. It also initializes a number of
     * navigation related objects
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_navigation)

        //   Log.i("navActivity",user!!.getCommuterDestinationId())

        //set the timer for idle notifications, in case of
        //revisiting the activity from a notification
        lastNotificationTimeMs = System.currentTimeMillis()

        //set destinationId. Defaults to computer history museum for now
      //  user?.setCommuterDestinationId("ChIJm7NJkla3j4AR8vR-HWRxgOo")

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

    /**
     * handles opening the app from notifications, and updates values
     * for example, a user opening the app from an idle notification should have
     * the idle timer reset. Navigation is also reinitialized
     */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)

        //set the timer for idle notifications, in case of
        //revisiting the activity from a notification
        lastNotificationTimeMs = System.currentTimeMillis()

        val newPlaceId = intent.getStringExtra("PLACE_ID")
        if (!newPlaceId.isNullOrEmpty()) {
            user?.setCommuterDestinationId(newPlaceId)
            if (mNavigator != null) {
                navigateToPlace(user?.getCommuterDestinationId(), mRoutingOptions)

            }
        }
    }

    /**
     * another way of stopping location tracking, the same code is executed in a few
     * places just to be sure the app never uses location information while a map or
     * navigation isn't open
     *
     */
    override fun onDestroy() {
        stopLocationTracking()
        val context = applicationContext
        notificationManager.clearNotifications(context)
        mNavigator?.removeRouteChangedListener(routeChangedListener)
        mNavigator?.removeArrivalListener(arrivalListener)
        mNavigator?.stopGuidance()
        super.onDestroy()
    }


    /**
     * Starts the Navigation SDK and sets the camera to follow the device's location. Calls the
     * navigateToPlace() method when the navigator is ready.
     * Initializes some of the listeners and callbacks that use the location information,
     * which are safely destroyed later
     * The navigation is also set to walking here, as only walking is supported
     * (instead of driving)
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
                                getString(R.string.general_missing_perms_error)
                            )
                        }

                        //camera settings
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

                    //add listeners for arrival and deviation
                    mNavigator?.addRouteChangedListener(routeChangedListener)
                    mNavigator?.addArrivalListener(arrivalListener)


                    // Navigate to a place, specified by Place ID.
                    navigateToPlace(user?.getCommuterDestinationId(), mRoutingOptions)
                }

                /**
                 * Handles errors from the Navigation SDK.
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
     * This is the ideal place for testing different types of notifications
     * (idle or deviation), as the location of the user can be directly set
     * or simulated here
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


                    // simulate vehicle progress along the route - for debugging in emulator
                    /*mNavigator?.simulator?.simulateLocationsAlongExistingRoute(
                        SimulationOptions().speedMultiplier(20f)
                    )*/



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
                    //debugging or testing only
                    /*
                    mNavigator?.simulator?.setUserLocation(
                        LatLng(
                            37.421, -122.076
                        )
                    )
                    mNavigator?.simulator?.setUserLocation(LatLng(
                         37.44, -122.079
                    ))
                    */
                }

                //handle navigator error codes
                Navigator.RouteStatus.NO_ROUTE_FOUND -> displayErrorActivity(getString(R.string.nav_route_error))
                Navigator.RouteStatus.NETWORK_ERROR -> displayErrorActivity(getString(R.string.nav_network_error))
                Navigator.RouteStatus.ROUTE_CANCELED -> displayErrorActivity(getString(R.string.nav_cancel_error))
                Navigator.RouteStatus.ROUTING_TIMEOUT -> displayErrorActivity(getString(R.string.nav_timeout_error))
                else -> displayErrorActivity(getString(R.string.nav_misc_error))
            }
        }
    }

    /**
     * adds callback and listeners to fusedLocationClient, which provides the location
     * data from the user. Checks happen as often as described in Constants.UPDATE_LOOP_FREQUENCY_MS
     * This is one of the main targets for destruction, so the app no longer tracks the user after
     * the route is over.
     */
    @RequiresPermission(allOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
    private fun startLocationTracking() {
        val locationRequest = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            Constants.UPDATE_LOOP_FREQUENCY_MS
        ).build()

        fusedLocationClient.requestLocationUpdates(
            locationRequest,
            locationCallback,
            Looper.getMainLooper()
        )
    }

    /**
     * stops the callback from listening for routeChanged events
     */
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
     * Includes some user information destruction, and the app is reset once
     * ErrorActivity is complete, erasing anything left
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

    /**
     * simple button for the user to view their note while following the
     * navigation instructions.
     */
    private fun setupNoteButton(sendNoteButton: Button) {
        sendNoteButton.setOnClickListener {
            val intent = Intent(this, NoteViewActivity::class.java)
            startActivity(intent)
        }
    }

    /**
     * sets up the Cancel/End Route button for the end of the activity
     * This includes destroying all the user location data, and resetting
     * the app to guarantee no more information is left.
     */
    private fun setupCancelRouteButton(cancelRouteButton: Button) {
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