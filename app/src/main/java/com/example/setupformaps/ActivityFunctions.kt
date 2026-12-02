package com.example.setupformaps

import android.app.Activity
import android.content.Context
import android.content.Intent

/**
 * general error function for all activities to use
 * @param errorMessage error message to be displayed to in
 * ErrorPageActivity
 */
 fun Activity.displayErrorActivity(errorMessage: String, context: Context) {
    val intent = Intent(context, ErrorPageActivity::class.java).apply {
        putExtra("ERROR_MESSAGE", errorMessage)
    }
    startActivity(intent)
    finish()
}