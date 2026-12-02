package com.example.setupformaps

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.setupformaps.application.Notifications

/**
 * reminds the user of the permissions the app requires, as android doesnt let apps
 * force a popup every time the app starts. Just text and a button leading to the main menu
 * trigger permissions here too
 */
class PermissionReminderActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_permission_reminder)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }


        val permissionTextDisplay : TextView = findViewById(R.id.permissionsMessage)

        permissionTextDisplay.text = getString(R.string.permissionsMessage)


        val continueButton : Button = findViewById(R.id.continueToMain)

        continueButton.setOnClickListener {
            val intent = Intent(this, MainMenuActivity::class.java)
            startActivity(intent)
        }
    }
}
