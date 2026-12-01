package com.example.setupformaps.user

import com.google.android.gms.maps.model.LatLng

abstract class User(code: String) {
    public var pairingCode = code
        private set
    public abstract fun getCommuterNote() : String;
    public abstract fun setCommuterNote(note: String);
    public abstract fun getCommuterRoute() : List<LatLng>?;
    public abstract fun getCommuterLocation() : LatLng?;
    public abstract fun getCommuterLocation(func: (LatLng?) -> Unit);
    //get commuter location (probably asynchronously), then do something with it
    abstract fun setCommuterDestinationId(destinationId: String)
    abstract fun getCommuterDestinationId(): String
    abstract fun setCommuterDestinationName(destinationName: String)
    abstract fun getCommuterDestinationName(): String
}