package com.example.setupformaps.application

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Trace.isEnabled
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class Permissions {
    companion object {
        public const val MAP_STARTUP_REQUEST_CODE = 1;
        fun isEnabled(permission: String,context: Context): Boolean {
            return ContextCompat.checkSelfPermission(
                context,
                permission,
            ) == PackageManager.PERMISSION_GRANTED;
        }

        fun request(permission : String, requestCode: Int, activity: Activity,context: Context) : Boolean {
            if (!isEnabled(permission,context)) {
                ActivityCompat.requestPermissions(
                    activity,
                    arrayOf(permission),
                    requestCode
                )
                return false;
            }
            return true;
        }

        //app can function without notification permissions
        //app cannot function without location permissions
        //sends to page asking users to go to settings to
        //enable location/notification for this app
        fun handleDeniedPermissions(){

        }
    }
}