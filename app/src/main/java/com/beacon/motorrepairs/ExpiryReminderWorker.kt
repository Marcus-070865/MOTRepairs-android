package com.beacon.motorrepairs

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
import androidx.work.*
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit

class ExpiryReminderWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {
    override fun doWork(): Result {
        runExpiryCheck(applicationContext, forceTest = false)
        return Result.success()
    }

    companion object {
        private const val CHANNEL_ID = "motbeacon_reminders"
        private const val WORK_NAME = "motbeacon_daily_expiry_check"
        private val MILESTONES = setOf(30L, 14L, 7L, 3L, 1L, 0L)

        fun scheduleDaily(ctx: Context) {
            val req = PeriodicWorkRequestBuilder<ExpiryReminderWorker>(24, TimeUnit.HOURS).setInitialDelay(15, TimeUnit.MINUTES).build()
            WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, req)
        }
        fun runExpiryCheck(ctx: Context, forceTest: Boolean = false): Int {
            if (Build.VERSION.SDK_INT >= 26) {
                val ch = NotificationChannel(CHANNEL_ID, "MOT, Tax & Insurance Reminders", NotificationManager.IMPORTANCE_HIGH)
                ctx.getSystemService(NotificationManager::class.java)?.createNotificationChannel(ch)
            }
            if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return 0
            val today = LocalDate.now()
            val sent = ctx.getSharedPreferences("motbeacon_notif_log", Context.MODE_PRIVATE)
            var count = 0
            for (v in GarageStore(ctx).loadVehicles()) {
                val checks = listOf(Triple("MOT", v.motExpiry, 100), Triple("Vehicle Tax", v.taxDueDate, 200), Triple("Insurance", v.insuranceRenewal, 300))
                for ((label, dateStr, offset) in checks) {
                    val target = runCatching { LocalDate.parse(dateStr.trim()) }.getOrNull() ?: continue
                    val days = ChronoUnit.DAYS.between(today, target)
                    val key = "${v.vrm}_${label}_${today}_${days}"
                    if ((forceTest || days in MILESTONES || days < 0) && (forceTest || !sent.getBoolean(key, false))) {
                        val msg = when { days < 0 -> "OVERDUE by ${-days} day(s) ($dateStr)"; days == 0L -> "DUE TODAY ($dateStr)"; days == 1L -> "expires TOMORROW ($dateStr)"; else -> "expires in $days days ($dateStr)" }
                        val pi = PendingIntent.getActivity(ctx, v.vrm.hashCode() + offset, Intent(ctx, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP }, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                        val notif = NotificationCompat.Builder(ctx, CHANNEL_ID).setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("🚗 ${v.vrm}: $label Reminder").setContentText("$label $msg").setStyle(NotificationCompat.BigTextStyle().bigText("$label $msg. Tap to view vehicle & garages.")).setPriority(NotificationCompat.PRIORITY_HIGH).setAutoCancel(true).setContentIntent(pi).build()
                        NotificationManagerCompat.from(ctx).notify(v.vrm.hashCode() + offset + count, notif)
                        sent.edit().putBoolean(key, true).apply()
                        count++
                        if (forceTest) return count
                    }
                }
            }
            return count
        }
    }
}
