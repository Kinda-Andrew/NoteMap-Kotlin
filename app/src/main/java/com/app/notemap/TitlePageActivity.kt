package com.app.notemap

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.notemap.R

/**
 * displays the first screen the user will see when opening the app,
 * consisting of the app name, icon, and continue button
 * A few other activities also direct here when restarting the app
 */
class TitlePageActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_title_page)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        /**
         * sets the button to send to the permission activity
         */
        val sendPermissionButton: Button = findViewById(R.id.sendToMainMenu)
        sendPermissionButton.setOnClickListener {
            val intent = Intent(this, PermissionReminderActivity::class.java)
            startActivity(intent)
        }

    }
}
