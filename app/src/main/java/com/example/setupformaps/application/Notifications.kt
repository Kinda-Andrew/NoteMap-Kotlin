package com.example.setupformaps.application

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.annotation.RequiresPermission
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat.getString
import com.example.setupformaps.NavigationActivity
import com.example.setupformaps.R
import com.example.setupformaps.application.Constants


class Notifications(context: Context) {
    init {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel =
                NotificationChannel(getString(context,R.string.notification_channel_id), getString(context,R.string.notification_channel_name), NotificationManager.IMPORTANCE_HIGH)
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }


    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    fun sendNotification(title: String, message: String, context: Context, notificationId : Int) {

        /**
         * this opens the app when the user clicks on a notification, in the likely event the phone is off or
         * the user is in a different app.
         */
        val intent = Intent(context, NavigationActivity::class.java).apply {
          //  flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }


        val pendingIntent: PendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, getString(context,R.string.notification_channel_id))
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(message)
            .setContentIntent(pendingIntent)
            //thought this was supposed to be high??
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build();

        NotificationManagerCompat.from(context).notify(notificationId, notification);
    }

    //clears notifications left over from a trip that the user has cancelled
    fun clearNotifications(context: Context){
        NotificationManagerCompat.from(context).cancelAll()
    }

}
