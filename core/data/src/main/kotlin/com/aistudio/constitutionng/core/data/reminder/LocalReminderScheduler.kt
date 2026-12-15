package com.aistudio.constitutionng.core.data.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

class WeeklyRightsReminderWorker(
  appContext: Context,
  workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

  override suspend fun doWork(): Result {
    val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel = NotificationChannel(
        CHANNEL_ID,
        "Know Your Rights Study Reminders",
        NotificationManager.IMPORTANCE_DEFAULT,
      ).apply {
        description = "Local-only weekly reminders to review a constitutional right offline."
      }
      nm.createNotificationChannel(channel)
    }

    val launchIntent = applicationContext.packageManager.getLaunchIntentForPackage(applicationContext.packageName)
    val pendingIntent =
      if (launchIntent != null) {
        PendingIntent.getActivity(
          applicationContext,
          1001,
          launchIntent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
      } else null

    val tips = listOf(
      "Section 35(2): You have the right to remain silent until you consult a lawyer.",
      "Section 35(3): You must be informed in writing within 24 hours of the reason for arrest.",
      "Section 36(5): Every person charged with an offence is presumed innocent until proved guilty.",
      "Section 37: The privacy of citizens, homes, and telephone communications is protected.",
      "Section 43: Every Nigerian citizen has the right to acquire and own immovable property anywhere in Nigeria.",
    )
    val weekSlot = ((System.currentTimeMillis() / TimeUnit.DAYS.toMillis(7)) % tips.size).toInt()

    val notification =
      NotificationCompat.Builder(applicationContext, CHANNEL_ID)
        .setSmallIcon(android.R.drawable.ic_dialog_info)
        .setContentTitle("Weekly Know Your Right (Offline)")
        .setContentText(tips[weekSlot])
        .setStyle(NotificationCompat.BigTextStyle().bigText(tips[weekSlot]))
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .setAutoCancel(true)
        .apply { if (pendingIntent != null) setContentIntent(pendingIntent) }
        .build()

    runCatching {
      NotificationManagerCompat.from(applicationContext).notify(2001, notification)
    }
    return Result.success()
  }

  companion object {
    const val CHANNEL_ID = "rights_study_reminders"
  }
}

@Singleton
class LocalReminderScheduler @Inject constructor(
  @ApplicationContext private val context: Context,
) {
  fun setWeeklyRightsReminder(enabled: Boolean) {
    val workManager = WorkManager.getInstance(context)
    if (enabled) {
      val request = PeriodicWorkRequestBuilder<WeeklyRightsReminderWorker>(7, TimeUnit.DAYS).build()
      workManager.enqueueUniquePeriodicWork(
        WORK_NAME,
        ExistingPeriodicWorkPolicy.UPDATE,
        request,
      )
    } else {
      workManager.cancelUniqueWork(WORK_NAME)
    }
  }

  companion object {
    private const val WORK_NAME = "local_weekly_rights_reminder"
  }
}
