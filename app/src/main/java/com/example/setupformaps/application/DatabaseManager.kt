package com.example.setupformaps.application

import android.util.Log
import com.example.setupformaps.user.Commuter
import com.example.setupformaps.user.User
import com.google.android.gms.maps.model.LatLng
import com.google.android.libraries.navigation.RouteSegment
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import org.jetbrains.annotations.Debug

/**
 * This class is used to manage the database. Data is stored in the following format:
 *
 * "PAIRING_CODE": {
 *   "note": "note for commuter",
 *   "destination": "place ID",
 *   "route": {
 *      0: {
 *          "lat": Double,
 *          "lng": Double
 *      }, ...
 *   },
 *   "lastLocation": {
 *     "lat": Double,
 *     "lng": Double
 *   }
 * }
 *
 * Intended usage:
 *  - `note` can be set by both the caretaker and commuter
 *  - `destination` can be set by both the caretaker and commuter; the caretaker can use this to indirectly set the route
 *  - `route` is calculated and written by the commuter and read by the caretaker
 *  - `lastLocation` is set by the commuter and read by the caretaker
 * */
class DatabaseManager{
    companion object{
        /**
         * Sets up the callbacks and key.
         *
         * @param user The user object (either `Commuter` or `Caretaker`)
         * @param onNoteChanged The function to be called when the `note` field in the database changes
         * @param onDestinationChanged The function to be called when the `destination` field in the database changes
         * @param onRouteChanged The function to be called when the `route` field in the database changes
         * @param onLastLocationChanged The function to be called when the `lastLocation` field in the database changes
         * */
        public fun initialize(
            user : User,
            onNoteChanged: ((String?) -> Unit) ?,
            onDestinationChanged: ((String?) -> Unit)?,
            onRouteChanged : ((List<LatLng>?) -> Unit)?,
            onLastLocationChanged : ((LatLng?) -> Unit)?
        ){
            val codeRef = ref.child(user.pairingCode);
            if (user is Commuter) codeRef.setValue(true);
            // make sure the key exists in the database so that the caretaker can connect right away

            noteField = codeRef.child("note");
            destinationField = codeRef.child("destination")
            routeField = codeRef.child("route")
            lastLocationField = codeRef.child("lastLocation");


            // setup listeners for when data changes
            // for most of these im currently assuming there is no malformed data

            noteListener?.let { noteField.removeEventListener(it) } //remove previously registered listener
            noteListener = null;
            if (onNoteChanged != null) {
                noteListener = object : ValueEventListener {
                    override fun onDataChange(data: DataSnapshot) {
                        onNoteChanged((data.value as String?));
                    }

                    override fun onCancelled(e: DatabaseError) {}
                }

                noteField.addValueEventListener(noteListener!!); //register listener on `note` field
            }

            destinationListener?.let { destinationField.removeEventListener(it) }
            destinationListener = null;
            if (onDestinationChanged != null) {
                destinationListener = object : ValueEventListener {
                    override fun onDataChange(data: DataSnapshot) {
                        onDestinationChanged((data.value as String?));
                    }

                    override fun onCancelled(e: DatabaseError) {}
                }

                destinationField.addValueEventListener(destinationListener!!);
            }

            routeListener?.let { routeField.removeEventListener(it) }
            routeListener = null;
            if (onRouteChanged != null) {
                routeListener = object : ValueEventListener {
                    override fun onDataChange(data: DataSnapshot) {
                        var list : ArrayList<LatLng> = ArrayList();
                        for (latLng in data.children) {
                            val lat = latLng.child("lat").value as Double?;
                            val lng = latLng.child("lng").value as Double?;
                            if (lat != null && lng != null) {
                                list.add(LatLng(lat, lng));
                            }
                            else{
                                onRouteChanged(null); //found malformed data
                                return;
                            }
                        }

                        onRouteChanged(list);
                    }

                    override fun onCancelled(e: DatabaseError) {}
                }

                routeField.addValueEventListener(routeListener!!)
            }

            locationListener?.let { lastLocationField.removeEventListener(it) }
            locationListener = null;
            if (onLastLocationChanged != null) {
                locationListener = object : ValueEventListener {
                    override fun onDataChange(data: DataSnapshot) {
                        val lat = data.child("lat").value as Double?;
                        val lng = data.child("lng").value as Double?;
                        if (lat != null && lng != null) {
                            onLastLocationChanged(
                                LatLng(lat, lng)
                            );
                        }
                        else onLastLocationChanged(null);
                    }

                    override fun onCancelled(e: DatabaseError) {}
                }

                lastLocationField.addValueEventListener(locationListener!!)
            }
        }

        public fun setNote(note: String?){
            noteField.setValue(note);
        }

        public fun setDestination(placeID: String?){
            destinationField.setValue(placeID)
        }

        public fun setRoute(route : RouteSegment?){
            if (route != null) {
                routeField.setValue(route.latLngs.map {
                    mapOf("lat" to it.latitude, "lng" to it.longitude)
                })
            }
            else routeField.setValue(null);
        }

        public fun setLastLocation(loc : LatLng?){
            if (loc == null) lastLocationField.setValue(null);
            else lastLocationField.setValue(
                mapOf(
                    "lat" to loc.latitude,
                    "lng" to loc.longitude
                )
            );
        }
        public fun getLastLocation(func: (LatLng?) -> Unit){
            lastLocationField.addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(data: DataSnapshot) {
                    val lat = data.child("lat").value as Double?;
                    val lng = data.child("lng").value as Double?;
                    if (lat != null && lng != null) {
                        func(LatLng(lat,lng));
                    }
                    else func(null);

                    Log.d("DatabaseDebug", "retrieved location!");
                }

                override fun onCancelled(error: DatabaseError) {}
            })
        }
        private val URL = "https://notemap-database-default-rtdb.firebaseio.com/";

        private var ref = FirebaseDatabase.getInstance(URL).reference;
        private lateinit var noteField : DatabaseReference;
        private lateinit var destinationField : DatabaseReference;
        private lateinit var routeField : DatabaseReference;
        private lateinit var lastLocationField : DatabaseReference;

        private var noteListener: ValueEventListener? = null;
        private var destinationListener: ValueEventListener? = null;
        private var routeListener: ValueEventListener? = null;
        private var locationListener: ValueEventListener? = null;

        public fun generateCode() : String{
            return "placeholder";
        }

        public fun ifKeyExists(key: String, onSuccess: () -> Unit, onFailure: () -> Unit){
            Log.d("DatabaseDebug", "ifKeyExists()");
            ref.child(key).addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (snapshot.exists()) onSuccess();
                    else onFailure()
                }

                override fun onCancelled(error: DatabaseError) {}
            })
        }
    }
}