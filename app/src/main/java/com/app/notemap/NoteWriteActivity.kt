package com.app.notemap

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.notemap.R
import java.io.File


/**
 * Simple activity, allows user to write and save a note to
 * remind themselves where they are going.
 * Notes are also archived by time, and if there is a saved note,
 * it is displayed to the user as an option to reuse
 * Note input is not required
 * The note input is saved to the user object attribute: commuterNote
 * */
class NoteWriteActivity : AppCompatActivity() {
    private lateinit var noteInput: EditText
    private lateinit var storedNoteView: TextView
    private lateinit var saveStorageNote: Button;

    /**
     * Sets up the screen, containing a text field the user can write in and a button
     * to save the text. Below it, a note is displayed from archive if one exists. It
     * also has a relevant button attached, that uses the saved note instead.
     * Clicking on either button returns to MainMenuActivity
     */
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

        val note = getMostRecentNote()
        if (note != null) storedNoteView.text = note
        else storedNoteView.text = getString(R.string.noSavedNoteMsg)

        val saveNote: Button = findViewById(R.id.saveNote)
        saveNote.setOnClickListener {
            user!!.setCommuterNote(noteInput.getText().toString())
            saveNoteToArchive(noteInput.getText().toString())

            setResult(RESULT_OK)
            finish()
        }

        saveStorageNote = findViewById(R.id.saveStorageNote)
        saveStorageNote.isEnabled = note != null;
        saveStorageNote.setOnClickListener {
            val note = getMostRecentNote()
            if (note != null) {
                saveNoteToArchive(note)
                user!!.setCommuterNote(note)

                setResult(RESULT_OK)
                finish()
            }
            else{ //can happen if the user manually deletes the files
                saveStorageNote.isEnabled = false;
            }
        }
    }

    /**
     * sets the user and saved note, in case the user leaves the app or revisits
     * this activity before it is destroyed
     */
    override fun onResume() {
        super.onResume()
        noteInput.setText(user!!.getCommuterNote())

        val note = getMostRecentNote()
        if (note != null) storedNoteView.text = note
        else storedNoteView.text = getString(R.string.noSavedNoteMsg)
    }

    /**
     * saves a note to an archive, with the file name
     * as the timestamp of when the note was written
     */
    private fun saveNoteToArchive(note: String) {
        // check if a folder called "notes" exists
        val notesDir = File(this.filesDir, "notes")
        if (!notesDir.exists()) {
            notesDir.mkdirs() // Creates the folder if it doesn't exist yet
        }

        // set filename to current time, which makes it unique
        val fileName = "note_${System.currentTimeMillis()}.txt"
        val file = File(notesDir, fileName)

        file.writeText(note)
        saveStorageNote.isEnabled = true;
    }

    /**
     * returns the most recent note from the archive if it exists
     * otherwise, returns "No Saved Note"
     */
    private fun getMostRecentNote(): String? {
        val notesDir = File(this.filesDir, "notes")

        // Return noSavedNoteMsg if the folder doesn't exist/is empty

        if (!notesDir.exists() || !notesDir.isDirectory) {
            return null
        }

        // Find the file with the newest lastModified timestamp
        val latestFile = notesDir.listFiles()
            ?.filter { it.isFile && it.extension == "txt" }
            ?.maxByOrNull { it.lastModified() }

        return latestFile?.readText()
    }
}