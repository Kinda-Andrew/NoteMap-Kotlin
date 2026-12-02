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
            startActivity(Intent(this, NavigationActivity::class.java))
            finish()
        }

        findViewById<Button>(R.id.arrivedHomeButton).setOnClickListener { goToMainMenu() }

        onBackPressedDispatcher.addCallback(this) { goToMainMenu() }
    }

    private fun goToMainMenu() {
        val intent = Intent(this, MainMenuActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        startActivity(intent)
        finish()
    }
}