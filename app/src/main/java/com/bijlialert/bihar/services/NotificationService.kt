package com.bijlialert.bihar.services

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
import com.bijlialert.bihar.MainActivity
import com.bijlialert.bihar.R
import com.bijlialert.bihar.domain.alerts.AlertNotifier
import java.util.Locale

class NotificationService(private val context: Context) : AlertNotifier {

    fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val alertChannel = NotificationChannel(
                CHANNEL_NEGATIVE_ALERTS,
                "Negative Balance Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "High-priority alerts when SBPDCL smart meter balance goes negative."
            }

            val statusChannel = NotificationChannel(
                CHANNEL_STATUS_UPDATES,
                "Balance Status Updates",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifications when balance updates or alerts clear."
            }

            nm.createNotificationChannel(alertChannel)
            nm.createNotificationChannel(statusChannel)
        }
    }

    private fun canPostNotifications(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun openAppPendingIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            100,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun actionBroadcastIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    override fun showNegativeBalanceNotification(balanceAmount: Double) {
        if (!canPostNotifications()) return
        val formatted = String.format(Locale.US, "₹%.2f", balanceAmount)
        val notification = NotificationCompat.Builder(context, CHANNEL_NEGATIVE_ALERTS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("BIJLI ALERT – SBPDCL")
            .setContentText("आपका बिजली बैलेंस माइनस में है ($formatted)। कृपया रिचार्ज करें।")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "आपका बिजली बैलेंस माइनस में है ($formatted)। कृपया जल्द से जल्द रिचार्ज करें।"
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOngoing(false)
            .setContentIntent(openAppPendingIntent())
            .addAction(
                0,
                "CHUP KAREIN",
                actionBroadcastIntent(NotificationActionReceiver.ACTION_SILENCE_VOICE, 101)
            )
            .addAction(0, "OPEN APP", openAppPendingIntent())
            .addAction(
                0,
                "REFRESH BALANCE",
                actionBroadcastIntent(NotificationActionReceiver.ACTION_REFRESH_BALANCE, 102)
            )
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID_NEGATIVE, notification)
    }

    override fun showAlertClearedNotification(newBalanceAmount: Double) {
        if (!canPostNotifications()) return
        val formatted = String.format(Locale.US, "₹%.2f", newBalanceAmount)
        val notification = NotificationCompat.Builder(context, CHANNEL_STATUS_UPDATES)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("BIJLI ALERT – SBPDCL")
            .setContentText("आपका बिजली बैलेंस अपडेट हो गया है ($formatted)। अब कोई रिचार्ज अलर्ट नहीं है।")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "आपका बिजली बैलेंस अपडेट हो गया है ($formatted)। अब कोई रिचार्ज अलर्ट नहीं है।"
                )
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent())
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID_STATUS, notification)
    }

    override fun showPositiveBalanceUpdatedNotification(newBalanceAmount: Double) {
        if (!canPostNotifications()) return
        val formatted = String.format(Locale.US, "₹%.2f", newBalanceAmount)
        val notification = NotificationCompat.Builder(context, CHANNEL_STATUS_UPDATES)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("BIJLI ALERT – SBPDCL")
            .setContentText("बिजली बैलेंस अपडेट हो गया है ($formatted)।")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent())
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID_STATUS, notification)
    }

    override fun showUnknownBalanceNotification(reasonHindi: String) {
        if (!canPostNotifications()) return
        val notification = NotificationCompat.Builder(context, CHANNEL_STATUS_UPDATES)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("BIJLI ALERT – SBPDCL")
            .setContentText("बिजली बैलेंस अभी अपडेट नहीं हो सका।")
            .setStyle(NotificationCompat.BigTextStyle().bigText(reasonHindi))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent())
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID_STATUS, notification)
    }

    override fun cancelNegativeNotification() {
        NotificationManagerCompat.from(context).cancel(NOTIF_ID_NEGATIVE)
    }

    companion object {
        const val CHANNEL_NEGATIVE_ALERTS = "bijli_negative_alerts"
        const val CHANNEL_STATUS_UPDATES = "bijli_status_updates"
        const val NOTIF_ID_NEGATIVE = 2001
        const val NOTIF_ID_STATUS = 2002
    }
}
