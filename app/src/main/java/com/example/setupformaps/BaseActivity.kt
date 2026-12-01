package com.example.setupformaps

import androidx.appcompat.app.AppCompatActivity

/**
 * Parent class for all of our Activities
 * Used to automatically track which activity is open
 * */
abstract class BaseActivity : AppCompatActivity() {
    override fun onResume() {
        super.onResume();
        currentActivity = this;
    }
}