package com.app.notemap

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
import com.example.notemap.R

/**
 * reminds the user of the permissions the app requires, as android doesn't let apps
 * force a popup every time the app starts. Just text and a button leading to the main menu
 * trigger permissions here too
 */
class PermissionReminderActivity : BaseActivity() {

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
        val fineLocationGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        val coarseLocationGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        val notificationsGranted =
            // Granted at install time below Android 13
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
            || ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;

        // it is safer to recheck current permission state rather than trusting the callback results,
        // since the user might have changed permissions from settings while the request was pending
        // (however this would only realistically happen if somebody was trying to break our app)

        if ((fineLocationGranted || coarseLocationGranted) && notificationsGranted) {
            //all permissions necessary received
        } else {
            //send to error activity
            val context = applicationContext
            displayErrorActivity(getString(R.string.general_missing_perms_error), context)
        }
    }
}


