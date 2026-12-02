package com.example.setupformaps

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/**
 * reminds the user of the permissions the app requires, as android doesn't let apps
 * force a popup every time the app starts. Just text and a button leading to the main menu
 * trigger permissions here too
 */
class PermissionReminderActivity : AppCompatActivity() {

    /**
     * displays text and button, explaining why permissions are necessary.
     * Clicking on the button will send the user to MainMenuActivity.
     * Once the Activity is loaded, popup dialogs will appear asking for permissions
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_permission_reminder)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val permissionTextDisplay: TextView = findViewById(R.id.permissionsMessage)
        permissionTextDisplay.text = getString(R.string.permissionsMessage)

        val continueButton: Button = findViewById(R.id.continueToMain)
        continueButton.setOnClickListener {
            val intent = Intent(this, MainMenuActivity::class.java)
            startActivity(intent)
        }

        checkAndRequestPermissions()
    }

    /**
     * checks and requests location and notification permissions from the user
     * Android handle the actual request through its own dialog popup
     */
    private fun checkAndRequestPermissions() {
        val permissionsToRequest = mutableListOf<String>()

        // Check Location permissions
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED
        ) {
            permissionsToRequest.add(Manifest.permission.ACCESS_FINE_LOCATION)
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
            != PackageManager.PERMISSION_GRANTED
        ) {
            permissionsToRequest.add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }

        // Check Notification permission (Android 13+ only)
        //older versions just give it on install
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        if (permissionsToRequest.isNotEmpty()) {
            // Launches system dialogs sequentially for the missing permissions
            requestMultiplePermissionsLauncher.launch(permissionsToRequest.toTypedArray())
        } else {
            // All required permissions are already granted
        }
    }

    /**
     * launches the request for multiple permissions
     * if not granted permissions, the user is sent to an error page
     * asking them to go to settings and enable permissions
     */
    private val requestMultiplePermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineLocationGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        val coarseLocationGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] ?: false
        val notificationsGranted =
            // Granted at install time below Android 13
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                    || permissions[Manifest.permission.POST_NOTIFICATIONS] ?: false

        if ((fineLocationGranted || coarseLocationGranted) && notificationsGranted) {
            //all permissions necessary received
        } else {
            //send to error activity
            displayErrorActivity(getString(R.string.general_missing_perms_error))
        }
    }

    /**
     * send the user to the error activity, along with an error message
     * @param errorMessage the message to display to the user in ErrorActivity
     */
    private fun displayErrorActivity(errorMessage: String) {
        val intent = Intent(this, ErrorPageActivity::class.java).apply {
            putExtra("ERROR_MESSAGE", errorMessage)
        }
        startActivity(intent)
        finish()
    }
}


