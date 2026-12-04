package com.app.notemap.application

/**
 * some general constants, for easy access
 * and adjustment for testing
 */
object Constants {

    /**
     * notification constants
     * different ids means different notifications
     * if a notification sends twice with the same id,
     * the second one replaces the first, so only one notification displays
     **/
    const val NOTIFICATION_IDLE_ID = 1
    const val NOTIFICATION_DEVIATION_ID = 2
    const val NOTIFICATION_ARRIVAL_ID = 3


    /**
     * how often the idle and deviation checks happen
     * in milliseconds
     */
    const val UPDATE_LOOP_FREQUENCY_MS = 2000L

    /**
     * idle user constants
     * in milliseconds, so 1000 = 1s, 60000 = 1min, 300000 = 5 mins
     * how long a user has to walk IDLE_RADIUS_M before receiving a notification
     */
    const val IDLE_TIMEOUT_MS = 300000
    /**
     * in meters
     * how far a user must walk before the idle timeout resets to 0
     */
    const val IDLE_RADIUS_M = 25


}