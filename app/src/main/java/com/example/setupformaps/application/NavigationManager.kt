package com.example.setupformaps.application

import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.setupformaps.APPLICATION
import com.example.setupformaps.CONTEXT
import com.example.setupformaps.NavigationActivity
import com.google.android.datatransport.BuildConfig
import com.google.android.libraries.navigation.AudioGuidanceSettings
import com.google.android.libraries.navigation.NavigationApi
import com.google.android.libraries.navigation.Navigator
import com.google.android.libraries.navigation.RouteSegment
import com.google.android.libraries.navigation.RoutingOptions
import com.google.android.libraries.navigation.SimulationOptions
import com.google.android.libraries.navigation.Waypoint

class NavigationManager {
    companion object {
        private var mNavigator: Navigator? = null
        private val mRoutingOptions: RoutingOptions = RoutingOptions().travelMode(RoutingOptions.TravelMode.WALKING);


        /**
         * Checks if the user as accepted the Navigation API's terms of service.
         * */
        public fun isTermsAccepted(): Boolean {
            return NavigationApi.areTermsAccepted(APPLICATION);
        }

        /**
         * Opens the Navigation SDK's Terms of Service popup.
         *
         * @param onResult The function to be called given the result of the user's acceptance
         * */
        public fun requestTermsAcceptance(activity: AppCompatActivity, onResult: (Boolean) -> Unit) {
            if (isTermsAccepted()) {
                onResult(true);
                return;
            }

            NavigationApi.showTermsAndConditionsDialog(
                activity,
                null,
                null,
                NavigationApi.OnTermsResponseListener { accepted ->
                    onResult(accepted)
                }
            )
        }

        /**
         * Starts the Navigation SDK and sets the camera to follow the device's location.
         *
         * Executes a function provided by the caller on success.
         * Executes a function provided by the caller on failure.
         *
         * @param onSuccess The function to be called if initialization succeeds
         * @param onFailure The function to be called if initialization fails
         */
        public fun initializeNavigationSdk(onSuccess: () -> Unit, onFailure: () -> Unit) {
            // Get a navigator.
            NavigationApi.getNavigator(
                APPLICATION,
                object : NavigationApi.NavigatorListener {
                    /** Sets up the navigation UI when the navigator is ready for use.  */
                    public override fun onNavigatorReady(navigator: Navigator) {
                        displayMessage("Navigator ready.")
                        mNavigator = navigator
                        onSuccess();
                    }

                    /**
                     * Handles errors from the Navigation SDK.
                     *
                     * @param errorCode The error code returned by the navigator.
                     */
                    public override fun onError(@NavigationApi.ErrorCode errorCode: Int) {
                        when (errorCode) {
                            NavigationApi.ErrorCode.NOT_AUTHORIZED -> displayMessage(
                                "Error loading Navigation SDK: Your API key is "
                                        + "invalid or not authorized to use the Navigation SDK."
                            )

                            NavigationApi.ErrorCode.TERMS_NOT_ACCEPTED -> displayMessage(
                                "Error loading Navigation SDK: User did not accept "
                                        + "the Navigation Terms of Use."
                            )

                            NavigationApi.ErrorCode.NETWORK_ERROR -> displayMessage("Error loading Navigation SDK: Network error.")
                            NavigationApi.ErrorCode.LOCATION_PERMISSION_MISSING -> displayMessage(
                                "Error loading Navigation SDK: Location permission " + "is missing."
                            )

                            else -> displayMessage("Error loading Navigation SDK: $errorCode")
                        }

                        onFailure();
                    }
                })
        }

        /**
         * Requests directions from the user's current location to a specific place.
         *
         * Executes a function provided by the caller on success.
         * Executes a function provided by the caller on failure.
         *
         * @param placeId The Google Places API place ID of the destination
         * @param onSuccess The function to be called when a route is successfully calculated
         * @param onFailure The function to be called when route calculation fails
         */
        public fun calculateRoute(placeId: String, onSuccess: () -> Unit, onFailure: () -> Unit) {
            if (mNavigator == null) return;

            if (placeId == ""){
                onFailure();
                return
            };

            val destination: Waypoint?
            try {
                destination = Waypoint.builder().setPlaceIdString(placeId).build()
            } catch (e: Waypoint.UnsupportedPlaceIdException) {
                displayMessage("Error starting navigation: Place ID is not supported.")
                onFailure();
                return
            }

            // Create a future to await the result of the asynchronous navigator task.
            mNavigator?.setDestination(destination, mRoutingOptions) { routeDescription ->
                if (routeDescription.routeStatus == Navigator.RouteStatus.OK) {
                    // Enable voice audio guidance (through the device speaker).
                    val audioSettings = AudioGuidanceSettings.builder()
                        .setGuidanceMode(
                            AudioGuidanceSettings.GuidanceMode.VOICE_ALERTS_AND_GUIDANCE
                        )
                        .build()
                    mNavigator?.setAudioGuidanceSettings(audioSettings)

                    // Simulate vehicle progress along the route for demo/debug builds.
                    if (BuildConfig.DEBUG) {
                        mNavigator?.simulator?.simulateLocationsAlongExistingRoute(
                            SimulationOptions().speedMultiplier(5f)
                        )
                    }

                    onSuccess(); // e.g., start guidance
                } else {
                    when (routeDescription.routeStatus) {
                        Navigator.RouteStatus.NO_ROUTE_FOUND -> displayMessage("Error starting navigation: No route found.")
                        Navigator.RouteStatus.NETWORK_ERROR -> displayMessage("Error starting navigation: Network error.")
                        Navigator.RouteStatus.ROUTE_CANCELED -> displayMessage("Error starting navigation: Route canceled.")
                        Navigator.RouteStatus.ROUTING_TIMEOUT -> displayMessage("Error starting navigation: Routing timed out.")
                        else -> displayMessage("Error starting navigation: ${routeDescription.routeStatus}")
                    }
                    onFailure();
                }
            }
        }

        /**
         * Returns the navigator's current route segment.
         *
         * @return The navigator's current route segment
         * */
        public fun getCurrentRouteSegment() : RouteSegment?{
            return mNavigator?.currentRouteSegment;
        }

        /**
         * Starts turn-by-turn guidance on the navigator.
         * */
        public fun startGuidance(){
            mNavigator?.startGuidance()
        }

        /**
         * Stops guidance and clears destinations on the navigator.
         * */
        public fun stopGuidance(){
            mNavigator?.stopGuidance()
            mNavigator?.clearDestinations()
        }

        /**
         * Shows a message on screen and in the log. Used when something goes wrong.
         *
         * @param errorMessage The message to display.
         */
        private fun displayMessage(errorMessage: String) {
            Toast.makeText(CONTEXT, errorMessage, Toast.LENGTH_LONG).show()
            Log.d(TAG, errorMessage)
        }
        private val TAG: String = NavigationActivity::class.java.getSimpleName()

        //ChIJm7NJkla3j4AR8vR-HWRxgOo computer history museum
        //ChIJpUEO1irYhVQRuIGaYe40bQQ surrey central
    }
}