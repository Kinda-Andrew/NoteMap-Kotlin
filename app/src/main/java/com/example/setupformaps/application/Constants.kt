package com.example.setupformaps.application

object Constants {

        //notification constants
        public const val NOTIFICATION_CHANNEL_ID = "all_notifications"
        public const val NOTIFICATION_CHANNEL_NAME = "All Notifications"
        public const val NOTIFICATION_TITLE = "NoteMap"

    //different ids means different notifications
    //if a notification sends twice with the same id,
    //the second one replaces the first
        const val NOTIFICATION_IDLE_ID = 1
        const val NOTIFICATION_DEVIATION_ID = 2
        const val NOTIFICATION_ARRIVAL_ID = 3


    const val UPDATE_LOOP_FREQUENCY_MS = 5000L

    //idle user constants
    //in milliseconds, so 1000 = 1s, 60000 = 1min
    // L is just to denote Long
    const val IDLE_TIMEOUT_MS = 30000L
    const val IDLE_REPEAT_MS = 30000L
    const val DEVIATION_REPEAT_MS = 20000L
    //in meters
    const val IDLE_RADIUS_M = 15


    const val DEVIATION_DISTANCE_M = 20

    // turns the simulator which follows the route on and off
    // true turns it on false turns it off
    const val USE_SIMULATOR = false


}