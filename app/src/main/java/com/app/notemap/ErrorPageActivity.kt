package com.app.notemap

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.notemap.R
import com.app.notemap.application.Notifications

/**
 * takes a string ERROR_MESSAGE, displays it, and offers the user a button
 * to reset the app. Ideally, ERROR_MESSAGE includes a way to fix the error,
 * but not always
 */
class ErrorPageActivity : AppCompatActivity() {
    /**
     * sets the text onscreen to the ERROR_MESSAGE, or a default
     * message if nothing was passed.
     * Also sets up a button to reset the app
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_error_page)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val errorMsg = intent.getStringExtra("ERROR_MESSAGE")

        val errorTextDisplay: TextView = findViewById(R.id.errorMessage)

        //if no error message was included, print misc error message
        if (errorMsg == null) {
            errorTextDisplay.text = getString(R.string.misc_error)
        } else {
            errorTextDisplay.text = errorMsg
        }


        val resetButton: Button = findViewById(R.id.resetApp)

        //resets the app, including user note, destination
        //and any other information
        resetButton.setOnClickListener {
            val context = applicationContext
            val notificationManager = Notifications(context)

            notificationManager.clearNotifications(context)

            val packageManager = context.packageManager
            val intent = packageManager.getLaunchIntentForPackage(context.packageName)
            val componentName = intent?.component
            val mainIntent = Intent.makeRestartActivityTask(componentName)
            context.startActivity(mainIntent)
            Runtime.getRuntime().exit(0)
        }
    }
}