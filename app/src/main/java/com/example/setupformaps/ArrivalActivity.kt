package com.example.setupformaps

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.activity.addCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/**
 * shown when user reaches destination and offers 2 options of going to home page or back
 * to the navigation activity
 */
class ArrivalActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_arrival)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val name = user!!.getCommuterDestinationName()
        val note = user!!.getCommuterNote()

        findViewById<TextView>(R.id.arrivedDestinationText).text =
            if (name.isBlank()) getString(R.string.no_destination_name) else name
        findViewById<TextView>(R.id.arrivedNoteText).text =
            if (note.isBlank()) getString(R.string.no_note_saved) else note

        findViewById<Button>(R.id.returnToNavigationButton).setOnClickListener {
            // returns to nav and starts the acivity again
            startActivity(Intent(this, NavigationActivity::class.java))
            finish()
        }

        findViewById<Button>(R.id.arrivedHomeButton).setOnClickListener { goHome() }

        // goes back to home page
        onBackPressedDispatcher.addCallback(this) { goHome() }
    }

    private fun goHome() {
        val intent = Intent(this, HomePageActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        startActivity(intent)
        finish()
    }
}