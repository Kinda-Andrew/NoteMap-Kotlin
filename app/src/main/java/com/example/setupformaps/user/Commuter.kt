package com.example.setupformaps.user

import android.Manifest
import android.content.Context
import android.location.Location
import androidx.annotation.RequiresPermission
import com.example.setupformaps.application.DatabaseManager
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.model.LatLng
import com.google.android.libraries.navigation.RouteSegment
import util.CoordinateMath

class Commuter(context: Context) : User() {
    private var client = LocationServices.getFusedLocationProviderClient(context)
    @Volatile private var lastLocation: LatLng? = null

    private var destinationId: String = ""
    private var destinationName: String = ""

    private var shareableCode: String = "placeholder" //used as the key to your data in the database
    @Volatile private var note: String = ""
    private var route: List<LatLng>? = null

    init { //sets up the DatabaseManager
        DatabaseManager.initialize(
            shareableCode,
            this::onNoteChanged,
            this::onDestinationChanged,
            null, // The caretaker is not able to change the route. They can do it indirectly by changing `destination` instead.
            null // The caretaker also cannot change `lastLocation`
        )
    }

    /**
     * Returns the locally stored commuter's note.
     *
     * @return Commuter's note
     * */
    override fun getCommuterNote(): String { return note }

    /**
     * Updates the `note` field in the database.
     *
     * @param note The new note
     * */
    override fun setCommuterNote(note: String) {
        DatabaseManager.setNote(note)
    }


    /**
     * Function to be called when the `note` field in the database changes.
     *
     * Updates `this.note`.
     *
     * @param note The new value of `note` in the database
     * */
    private fun onNoteChanged(note: String?) { // update local `note` only when database is updated
        if (note != null) this.note = note
        else this.note = ""
    }

    override fun setCommuterDestinationId(destinationId: String) {
        DatabaseManager.setDestination(destinationId)
    }

    /**
     * Returns the commuter's route.
     *
     * @return The commuter's route as a list of latitude and longitude coordinates.
     * */
    override fun getCommuterDestinationId(): String { return destinationId }

    private fun onDestinationChanged(destinationId: String?) {
        this.destinationId = destinationId ?: ""
    }

    override fun setCommuterDestinationName(destinationName: String) { this.destinationName = destinationName }

    override fun getCommuterDestinationName(): String { return destinationName }

    override fun getCommuterLocation(): LatLng? {
        return lastLocation
    }

    @RequiresPermission(allOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
    override fun getCommuterLocation(func: (LatLng?) -> Unit) {
        client.getCurrentLocation(
            Priority.PRIORITY_HIGH_ACCURACY,
            null
        ).addOnSuccessListener { location ->
            if (location == null) func(null)
            else func(LatLng(location.latitude, location.longitude))
        }
    }

    fun setRoute(segment: RouteSegment?) {
        route = segment?.latLngs
        DatabaseManager.setRoute(segment)
    }

    fun publishRoute(segment: RouteSegment?) {
        DatabaseManager.setRoute(segment)
    }

    fun clearRoute() {
        route = null
        DatabaseManager.setRoute(null)
    }

    fun updateLocation(location: Location) {
        lastLocation = LatLng(location.latitude, location.longitude)
        DatabaseManager.setLastLocation(lastLocation)
    }

    fun distanceFromRoute(): Double {
        val points = route
        val reference = lastLocation
        if (points == null || points.size < 2 || reference == null) return Double.NaN // `Double.NaN` fails any comparison

        var min = Double.POSITIVE_INFINITY
        var start = CoordinateMath.toCoordinate(points[0], reference)
        for (i in 1 until points.size) {
            val end = CoordinateMath.toCoordinate(points[i], reference)
            val dist = CoordinateMath.lineSegmentDistanceFromOrigin(start, end) // `reference` (`lastLocation`) becomes origin in this coordinate system

            if (dist < min) min = dist
            start = end
        }
        return min
    }
}