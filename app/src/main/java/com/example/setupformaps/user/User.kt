package com.example.setupformaps.user

import com.google.android.gms.maps.model.LatLng

abstract class User {
    abstract fun getCommuterNote() : String
    abstract fun setCommuterNote(note: String)
    abstract fun getCommuterLocation() : LatLng?
    abstract fun getCommuterLocation(func: (LatLng?) -> Unit)
    abstract fun setCommuterDestinationId(destinationId: String)
    abstract fun getCommuterDestinationId(): String
    abstract fun setCommuterDestinationName(destinationName: String)
    abstract fun getCommuterDestinationName(): String
}