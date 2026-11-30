package com.example.setupformaps

import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat.enableEdgeToEdge
import androidx.core.view.WindowInsetsCompat
import java.io.File



/**
 * Simple activity, allows user to write and save a note to
 * remind themselves where they are going.
 *
 * The note input is saved to the user object attribute: commuterNote
 * */
class NoteWriteActivity : AppCompatActivity() {
    lateinit var noteInput: EditText;
    lateinit var storedNoteView: TextView;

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
        storedNoteView = findViewById(R.id.storedNote)

        val context = applicationContext

        //put file name into constants?? or into strings.xml?
        val file = File(context.filesDir,"notestorage")
      //  file.writeText("content")
        val savedNote = file.readText()
        storedNoteView.text = savedNote;

        val saveNote: Button = findViewById(R.id.saveNote)
        saveNote.setOnClickListener {

            user!!.setCommuterNote(noteInput.getText().toString());
            file.writeText(noteInput.getText().toString())
            setResult(RESULT_OK)
            finish()
        }

        val saveStorageNote: Button = findViewById(R.id.saveStorageNote)
        saveStorageNote.setOnClickListener {

            user!!.setCommuterNote(file.readText());
            setResult(RESULT_OK)
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        noteInput.setText(user!!.getCommuterNote());

        val context = applicationContext
        val file = File(context.filesDir,"notestorage")
        if(file.exists()){
            storedNoteView.text = file.readText();
        }
        else{
            //file doesn't exist
            storedNoteView.text = getString(R.string.noSavedNoteMsg);
        }

    }
}