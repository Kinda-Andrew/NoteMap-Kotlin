package com.example.setupformaps.user

import android.provider.ContactsContract
import com.example.setupformaps.MapsActivity
import com.example.setupformaps.NoteWriteActivity
import com.example.setupformaps.application.DatabaseManager
import com.example.setupformaps.currentActivity
import com.google.android.gms.maps.model.LatLng

class Caretaker(private val code: String) : User() {
    private var note : String = "";
    private var destinationId : String = "";
    private var route : List<LatLng>? = null;
    private var lastLocation : LatLng? = null;
    init { //sets up the DatabaseManager
        DatabaseManager.initialize(
            code,
            this::onNoteChanged,
            this::onDestinationChanged,
            this::onRouteChanged,
            this::onLastLocationChanged
        )
    }

    override fun getCommuterNote(): String { return note; }
    override fun setCommuterNote(note: String) {
        DatabaseManager.setNote(note); // update database
    }
    private fun onNoteChanged(note: String?){ // update local `note` only when database is updated
        if (note != null) this.note = note;
        else this.note = "";


        val activity = currentActivity;
        if (activity is NoteWriteActivity){
            activity.updateNoteText(this.note);
        }
    }


    override fun getCommuterRoute(): List<LatLng>? {
        return route;
    }
    private fun onRouteChanged(route: List<LatLng>?){
        this.route = route;

        val activity = currentActivity;
        if (activity is MapsActivity){
            activity.drawRoute(route);
        }
    }


    override fun getCommuterLocation(): LatLng? {
        return lastLocation;
    }
    override fun getCommuterLocation(func: (LatLng?) -> Unit) {
        DatabaseManager.getLastLocation(func);
    }

    override fun setCommuterDestinationId(destinationId: String) {
        DatabaseManager.setDestination(destinationId); //update database
    }

    override fun getCommuterDestinationId(): String {
        return destinationId;
    }
    private fun onDestinationChanged(dest: String?){
        if (dest != null) this.destinationId = dest; // update local `destination` only when database is updated
        else this.destinationId = "";
    }

    override fun setCommuterDestinationName(destinationName: String) {

    }
    override fun getCommuterDestinationName(): String {
        return "placeholder";
    }

    private fun onLastLocationChanged(loc: LatLng?){
        lastLocation = loc;

        val activity = currentActivity;
        if (activity is MapsActivity){
            activity.drawLocation(loc);
        }
    }
}