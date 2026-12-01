package com.example.setupformaps

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import androidx.activity.enableEdgeToEdge
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.example.setupformaps.databinding.ActivityMapsBinding
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.setupformaps.application.Permissions
import com.google.android.gms.maps.model.Circle
import com.google.android.gms.maps.model.CircleOptions
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Polyline
import com.google.android.gms.maps.model.PolylineOptions

/**
 * This activity is responsible for displaying the map,
 * as well as routing the user to note input and destination input.
 * */
class MapsActivity : BaseActivity(), OnMapReadyCallback {
    public lateinit var mMap: GoogleMap
    private lateinit var binding: ActivityMapsBinding
    private var polyline : Polyline? = null;
    private var circle : Circle? = null;

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.getInsetsController(window, window.decorView).apply { //hide the navigation bar at the bottom of the screen
            hide(WindowInsetsCompat.Type.navigationBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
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
            val intent = Intent(this, HomePageActivity::class.java)
            startActivity(intent)
        }

        //assigns button to send to note activity
        val sendNoteButton: Button = findViewById(R.id.note_button_id)
        sendNoteButton.setOnClickListener {
            val intent = Intent(this, NoteWriteActivity::class.java)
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
        mMap.uiSettings.isZoomControlsEnabled = true; // here for navigational ease, adds the + and - options onto the bottom right of the map

        if (Permissions.request(Manifest.permission.ACCESS_FINE_LOCATION, MAP_STARTUP_REQUEST_CODE, this)) tryShowUserOnMap();
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray){
        super.onRequestPermissionsResult(requestCode,  permissions, grantResults) //optional

        if (requestCode == MAP_STARTUP_REQUEST_CODE){
            if (grantResults[0] == PackageManager.PERMISSION_GRANTED){
                tryShowUserOnMap();
            }
        }
    }

    fun tryShowUserOnMap(){
        try {
            mMap.isMyLocationEnabled = true //enables the blue dot on the map that shows the user's location. If permissions are not enabled, this will throw an exception
            user!!.getCommuterLocation { pos ->
                if (pos != null)  mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(pos, 16f))
                    // changed to animateCamera so zoom could be added, the higher the zoom the closer it zooms in
            } //requests commuter location, then moves the camera to that location when it becomes available
        } catch (e: SecurityException){}
    }

    fun drawRoute(latLngs: List<LatLng>?){
        polyline?.remove()
        polyline = null

        if (latLngs == null) return;

        polyline = mMap.addPolyline(
        PolylineOptions()
            .addAll(latLngs)
            .color(Color.BLUE)
            .width(10f)
        )
    }

    fun drawLocation(loc: LatLng?){
        if (loc == null){
            if (circle != null){
                circle?.remove()
                circle = null;
            }
        }
        else if (circle != null){
            circle?.center = loc;
        }
        else{
            circle = mMap.addCircle(
            CircleOptions()
                .center(loc)
                .radius(8.0)
                .fillColor(Color.BLUE)
                .strokeColor(Color.WHITE)
                .strokeWidth(3f)
            )
        }
    }

    companion object{
        private val MAP_STARTUP_REQUEST_CODE = 1;
    }
}