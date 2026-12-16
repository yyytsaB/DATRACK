package com.loadpredictor.data.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.loadpredictor.MainActivity
import com.loadpredictor.R
import com.loadpredictor.util.DataFormatter

/**
 * System notification helper registering channels and posting data burn threshold alerts.
 */
class NotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "data_burn_alerts"
        const val CHANNEL_NAME = "Data usage alerts"
        const val NOTIFICATION_ID_THRESHOLD = 1001
        const val NOTIFICATION_ID_PREMATURE = 1002

        // No emoji: screen readers read them out ahead of the words that matter.
        internal fun thresholdTitle(promoName: String, thresholdPercent: Int): String =
            "$thresholdPercent% used: $promoName"

        internal fun thresholdMessage(remainingBytes: Long): String =
            "You have ${DataFormatter.formatBytes(remainingBytes)} left."

        internal fun prematureTitle(promoName: String): String = "Burning fast: $promoName"

        internal fun prematureMessage(hoursEarly: Long, remainingBytes: Long): String {
            val early = if (hoursEarly >= 24) count(hoursEarly / 24, "day") else count(hoursEarly, "hour")
            return "At this pace, your data runs out about $early before the promo expires. " +
                "${DataFormatter.formatBytes(remainingBytes)} left."
        }

        private fun count(value: Long, unit: String): String = "$value $unit${if (value == 1L) "" else "s"}"
    }

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts at 50%, 80% and 90% used, and when your data may run out early."
            enableVibration(true)
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.createNotificationChannel(channel)
    }

    fun canPostNotifications(): Boolean {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val permission = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        return permission && NotificationManagerCompat.from(context).areNotificationsEnabled() &&
            manager.getNotificationChannel(CHANNEL_ID)?.importance != NotificationManager.IMPORTANCE_NONE
    }

    fun showAdvisory(event:com.loadpredictor.domain.model.AdvisoryEvent):Boolean {
        if(!canPostNotifications())return false
        val pending=PendingIntent.getActivity(context,event.notificationId,Intent(context,MainActivity::class.java),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val note=NotificationCompat.Builder(context,CHANNEL_ID).setSmallIcon(android.R.drawable.stat_notify_more)
            .setContentTitle(event.title).setContentText(event.message).setStyle(NotificationCompat.BigTextStyle().bigText(event.message))
            .setContentIntent(pending).setAutoCancel(true).build()
        return try {NotificationManagerCompat.from(context).notify(event.notificationId,note);true}catch(_:SecurityException){false}
    }

    /**
     * Posts an alert when data usage crosses 50%, 80%, or 90% of total allocation.
     */
    fun showThresholdAlert(promoName: String, thresholdPercent: Int, remainingBytes: Long): Boolean {
        if (!canPostNotifications()) return false

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            thresholdPercent,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = thresholdTitle(promoName, thresholdPercent)
        val message = thresholdMessage(remainingBytes)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_error)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_THRESHOLD + thresholdPercent, notification)
            true
        } catch (e: SecurityException) {
            false
        }
    }

    /**
     * Posts an alert when an expiring promo is projected to deplete prematurely.
     */
    fun showPrematureDepletionAlert(promoName: String, hoursEarly: Long, remainingBytes: Long): Boolean {
        if (!canPostNotifications()) return false

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_PREMATURE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = prematureTitle(promoName)
        val message = prematureMessage(hoursEarly, remainingBytes)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_warning)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_PREMATURE, notification)
            true
        } catch (e: SecurityException) {
            false
        }
    }
}

