package com.example.setupformaps

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import android.content.Intent
/**
 * Lets the user write and save a note, and shows the currently saved note
 * underneath the input.
 */
class NoteWriteActivity : AppCompatActivity() {
    lateinit var noteInput: EditText
    lateinit var savedNoteText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_note_write)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        noteInput = findViewById(R.id.noteInput)
        savedNoteText = findViewById(R.id.savedNoteText)

        findViewById<Button>(R.id.saveNote).setOnClickListener {
            val text = noteInput.text.toString()
            user!!.setCommuterNote(text)
            showSavedNote(text) // show what was just saved right away
            Toast.makeText(this, R.string.note_saved, Toast.LENGTH_SHORT).show()
            setResult(RESULT_OK)
        }
        findViewById<Button>(R.id.noteHomeButton).setOnClickListener { goHome() }
    }

    override fun onResume() {
        super.onResume()
        val note = user!!.getCommuterNote()
        noteInput.setText(note)
        showSavedNote(note)
    }


    private fun showSavedNote(note: String) {
        savedNoteText.text = if (note.isBlank()) getString(R.string.no_note_saved) else note
    }

    private fun goHome() {
        setResult(RESULT_OK)
        val intent = Intent(this, HomePageActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        startActivity(intent)
        finish()
    }

}