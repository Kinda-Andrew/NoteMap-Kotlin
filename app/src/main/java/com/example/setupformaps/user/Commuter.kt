package com.example.setupformaps.user

import android.Manifest
import android.content.Context
import android.location.Location
import androidx.annotation.RequiresPermission
import com.example.setupformaps.application.Notifications
import com.example.setupformaps.location.Route
import com.example.setupformaps.user
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.model.LatLng
import java.util.PriorityQueue
import org.locationtech.jts.geom.Coordinate
import util.CoordinateMath

class Commuter(context: Context) : User() {
    private val UPDATE_FREQUENCY = 1000L; // milliseconds
    private val IDLE_TIMEOUT = 10; // seconds
    private val IDLE_RADIUS = 25; // meters
    private val DEVIATION_DISTANCE = 25; // meters
    private val DEVIATION_NOTIFICATION_FREQUENCY = 10; //seconds

    private var client =  LocationServices.getFusedLocationProviderClient(context);
    @Volatile private var lastLocation : LatLng? = null;
    private var locationSnapshots = PriorityQueue<Location> { o1, o2 -> // sorted oldest to newest
        o1.time.compareTo(o2.time)
    } // Snapshots older than `IDLE_TIMEOUT` should be discarded using `poll()`

    private var destinationId : String = ""

    private var destinationName : String = ""

    private var shareableCode : String = "";
     private var note : String = "";


    override fun getCommuterNote(): String { return note; }

    override fun setCommuterNote(note: String) { this.note = note; }


    override fun setCommuterDestinationId(destinationId: String) { this.destinationId = destinationId; }

    override fun getCommuterDestinationId(): String { return destinationId; }

    override fun setCommuterDestinationName(destinationName: String) { this.destinationName = destinationName; }

    override fun getCommuterDestinationName(): String { return destinationName; }


    /**
     * Immediately returns the commuter's last known location.
     *
     * @return The commuter's last known location
     * */
    override fun getCommuterLocation(): LatLng? {
        return lastLocation;
    }

    /**
     * Asynchronously requests the user's current location. When location becomes available, it is
     * passed to a function provided by the caller.
     *
     * @param func The function to be called when location becomes available
     * */
    @RequiresPermission(allOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
    override fun getCommuterLocation(func: (LatLng?) -> Unit) {
        client.getCurrentLocation(
            Priority.PRIORITY_HIGH_ACCURACY,
            null
        ).addOnSuccessListener {
            location ->
                if (location == null) func(null)
                else func(LatLng(location.latitude, location.longitude))
        };
    }


 }