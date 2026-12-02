package com.example.setupformaps.application

import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

/**
 * consistent way to check and request permissions, as a safety measure in case the
 * user turns off location or notification permissions while using the app
 */
class Permissions {
    companion object {
        const val MAP_STARTUP_REQUEST_CODE = 1

        /**
         * checks if the passed permission is enabled, and returns a boolean
         * if it is or isn't
         */
        fun isEnabled(permission: String, context: Context): Boolean {
            return ContextCompat.checkSelfPermission(
                context,
                permission,
            ) == PackageManager.PERMISSION_GRANTED
        }

        /**
         * requests a specific permission. Android itself displays the
         * request, and then returns the answer. In this case, we only
         * care about enabled or disabled
         */
        fun request(
            permission: String,
            requestCode: Int,
            activity: Activity,
            context: Context
        ): Boolean {
            if (!isEnabled(permission, context)) {
                ActivityCompat.requestPermissions(
                    activity,
                    arrayOf(permission),
                    requestCode
                )
                return false
            }
            return true
        }
    }
}


