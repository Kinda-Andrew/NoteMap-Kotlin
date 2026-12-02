package com.example.setupformaps

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.Button
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresPermission
import androidx.core.app.ActivityCompat
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.example.setupformaps.databinding.ActivityMapsBinding
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * This activity is responsible for displaying the map,
 * as well as giving the option to view the users note,
 * and a button to return to MainMenuActivity
 * */
class MapsActivity : AppCompatActivity(), OnMapReadyCallback {
    lateinit var mMap: GoogleMap
    private lateinit var binding: ActivityMapsBinding

    /**
     * sets up the map to display with the user's location (pending permission),
     * as well as a button to view their note, and a button to go back to MainMenuActivity
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.getInsetsController(window, window.decorView)
            .apply { //hide the navigation bar at the bottom of the screen
                hide(WindowInsetsCompat.Type.navigationBars())
                systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }

        binding = ActivityMapsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Obtain the SupportMapFragment and get notified when the map is ready to be used.
        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)

        // buttons to navigate to the note making page and back to the home page from the map
        val sendMapButton: Button = findViewById(R.id.home_button_id)
        sendMapButton.setOnClickListener {
            val intent = Intent(this, MainMenuActivity::class.java)
            startActivity(intent)
        }

        //assigns button to send to note activity
        val sendNoteButton: Button = findViewById(R.id.note_button_id)
        sendNoteButton.setOnClickListener {
            val intent = Intent(this, NoteViewActivity::class.java)
            startActivity(intent)
        }
    }

    /**
     * Manipulates the map once available.
     * This callback is triggered when the map is ready to be used.
     * This is where we can add markers or lines, add listeners or move the camera. In this case,
     * we just add a marker near Sydney, Australia.
     * If Google Play services is not installed on the device, the user will be prompted to install
     * it inside the SupportMapFragment. This method will only be triggered once the user has
     * installed Google Play services and returned to the app.
     */
    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap
        // here for navigational ease, adds the + and - options onto the bottom right of the map
        mMap.uiSettings.isZoomControlsEnabled = true

        val context = applicationContext

        /**
         * permissions check
         */
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED || ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            //permissions denied
            displayErrorActivity(getString(R.string.general_missing_perms_error),context)
        }
        //permissions allowed
        tryShowUserOnMap()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults) //optional


                if (ActivityCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_FINE_LOCATION
                    ) != PackageManager.PERMISSION_GRANTED || ActivityCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    val context = applicationContext
                    //no permission, send to error activity
                    displayErrorActivity(getString(R.string.general_missing_perms_error),context)
                }
                else{
                    //permissions granted, safe to continue
                    tryShowUserOnMap()
                }
            }


    /**
     * attempts to display the user's location on the map, as
     * long at they have given location permissions
     */
    @RequiresPermission(allOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
    fun tryShowUserOnMap() {

        mMap.isMyLocationEnabled =
            true //enables the blue dot on the map that shows the user's location.
        user!!.getCommuterLocation { pos ->
            if (pos != null) mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(pos, 16f))
            // changed to animateCamera so zoom could be added, the higher the zoom the closer it zooms in
        } //requests commuter location, then moves the camera to that location when it becomes available
    }
}