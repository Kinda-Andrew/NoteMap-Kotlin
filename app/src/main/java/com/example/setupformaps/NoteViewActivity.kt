package com.example.setupformaps

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.io.File

class NoteViewActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_note_view)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val storedNote: TextView = findViewById(R.id.storedNote)


        storedNote.text = user!!.getCommuterNote();

        val returnToNavButton: Button = findViewById(R.id.returnToNav)
        returnToNavButton.setOnClickListener {

            finish()
        }

    }

    override fun onResume() {
        super.onResume()
        val storedNote: TextView = findViewById(R.id.storedNote)
        storedNote.text = user!!.getCommuterNote();


    }

}