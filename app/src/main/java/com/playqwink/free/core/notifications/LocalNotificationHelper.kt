package com.playqwink.free.core.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.playqwink.free.MainActivity
import com.playqwink.free.R
import com.playqwink.free.core.common.Constants
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalNotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun createChannels() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val rewards = NotificationChannel(
            Constants.NOTIF_CHANNEL_REWARDS,
            "Rewards & Withdrawals",
            NotificationManager.IMPORTANCE_HIGH
        )
        val updates = NotificationChannel(
            Constants.NOTIF_CHANNEL_UPDATES,
            "Announcements",
            NotificationManager.IMPORTANCE_DEFAULT
        )
        manager.createNotificationChannel(rewards)
        manager.createNotificationChannel(updates)
    }

    fun showNotification(id: Int, title: String, body: String, isReward: Boolean = true) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val channel = if (isReward) Constants.NOTIF_CHANNEL_REWARDS else Constants.NOTIF_CHANNEL_UPDATES
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        NotificationManagerCompat.from(context).notify(id, notification)
    }
}
