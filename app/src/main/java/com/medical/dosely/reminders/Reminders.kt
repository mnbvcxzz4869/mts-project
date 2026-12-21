package com.medical.dosely.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.medical.dosely.MainActivity
import com.medical.dosely.data.remote.SupabaseClientProvider
import com.medical.dosely.data.remote.SupabaseRepositoryProvider
import com.medical.dosely.data.repository.HomeRepository
import com.medical.dosely.domain.DoseScheduler
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.CancellationException
import org.json.JSONObject
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

private const val ALARM = "dosely.ALARM"
private const val TAKEN = "dosely.TAKEN"
private const val SNOOZE = "dosely.SNOOZE"

data class Reminder(val id: String, val at: Long, val text: String)

object Reminders {
    private fun prefs(context: Context) = context.getSharedPreferences("reminders", Context.MODE_PRIVATE)

    private fun load(context: Context): Map<String, Reminder> =
        prefs(context).all.mapValues { (id, value) ->
            val json = JSONObject(value as String)
            Reminder(id, json.getLong("at"), json.getString("text"))
        }

    private fun pending(context: Context, action: String, id: String): PendingIntent =
        PendingIntent.getBroadcast(
            context, "${action}_$id".hashCode(),
            Intent(context, ReminderReceiver::class.java).setAction(action)
                .setData(Uri.parse("dosely://dose/$id")),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    fun schedule(context: Context, reminder: Reminder) {
        prefs(context).edit().putString(
            reminder.id, JSONObject().put("at", reminder.at).put("text", reminder.text).toString()
        ).apply()
        val alarms = context.getSystemService(AlarmManager::class.java)
        val intent = pending(context, ALARM, reminder.id)
        if (Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()) {
            val showApp = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarms.setAlarmClock(AlarmManager.AlarmClockInfo(reminder.at, showApp), intent)
            Log.d("Reminders", "Scheduled AlarmClock for ${reminder.id} at ${reminder.at}")
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.at, intent)
            Log.d("Reminders", "Scheduled inexact alarm for ${reminder.id} at ${reminder.at}")
        }
    }

    fun cancel(context: Context, id: String) {
        context.getSystemService(AlarmManager::class.java).cancel(pending(context, ALARM, id))
        context.getSystemService(NotificationManager::class.java).cancel(id.hashCode())
        prefs(context).edit().remove(id).apply()
        context.getSharedPreferences("snoozed", Context.MODE_PRIVATE).edit().remove(id).apply()
    }

    fun cancelNotificationOnly(context: Context, id: String) {
        context.getSystemService(NotificationManager::class.java).cancel(id.hashCode())
    }

    fun snoozedTimes(context: Context): Map<String, Long> {
        val now = System.currentTimeMillis()
        return context.getSharedPreferences("snoozed", Context.MODE_PRIVATE).all
            .mapNotNull { (id, v) -> (v as? Long)?.takeIf { it > now }?.let { id to it } }
            .toMap()
    }

    fun schedulePeriodicSync(context: Context) {
        val request = PeriodicWorkRequestBuilder<ReminderSyncWorker>(12, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniquePeriodicWork("dosely_reminder_sync", ExistingPeriodicWorkPolicy.KEEP, request)
    }

    /** Used when signing out, so reminders don't keep appearing for a signed-out account. */
    fun cancelAll(context: Context) = load(context).keys.forEach { cancel(context, it) }

    fun restore(context: Context) = load(context).values
        .filter { it.at > System.currentTimeMillis() }
        .forEach { schedule(context, it) }

    suspend fun sync(context: Context, repository: HomeRepository, profileId: String) {
        TakenQueue.upload(context)
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        for (i in 0L..6L) repository.generateDoses(profileId, today.plusDays(i), zone)

        val logs = repository.getDoseLogsForDay(
            profileId,
            today.atStartOfDay(zone).toInstant(),
            today.plusDays(7).atStartOfDay(zone).toInstant()
        )
        val saved = load(context)
        val now = System.currentTimeMillis()
        val queued = TakenQueue.all(context).keys
        val activePending = logs.filter {
            it.status == "pending" && it.id !in queued && !it.medications.isPrn && it.medications.isActive
        }
        val wanted = activePending.mapNotNull { log ->
            val due = OffsetDateTime.parse(log.scheduledAt).toInstant().toEpochMilli()
            val at = maxOf(due, saved[log.id]?.at ?: due)
            val med = log.medications
            if (at > now) Reminder(log.id, at, "${med.name} ${med.dosage}") else null
        }
        val keep = wanted.map { it.id }.toSet()
        val stillPending = activePending.map { it.id }.toSet()
        (saved.keys - keep - stillPending).forEach { cancel(context, it) }
        wanted.forEach { schedule(context, it) }
        checkStock(context, repository, profileId)
    }

    fun snooze(context: Context, id: String) {
        val text = load(context)[id]?.text ?: "Your medicine"
        val at = System.currentTimeMillis() + 15 * 60_000
        context.getSystemService(NotificationManager::class.java).cancel(id.hashCode())
        context.getSharedPreferences("snoozed", Context.MODE_PRIVATE).edit().putLong(id, at).apply()
        schedule(context, Reminder(id, at, text))
    }

    private suspend fun checkStock(context: Context, repository: HomeRepository, profileId: String) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val manager = context.getSystemService(NotificationManager::class.java)
        val warned = context.getSharedPreferences("stock_warnings", Context.MODE_PRIVATE)
        val today = LocalDate.now().toString()
        repository.getStock(profileId).forEach { med ->
            if (!med.isActive || med.isPrn) return@forEach
            val limit = med.refillAlertDays ?: return@forEach
            val count = med.pillCount ?: return@forEach
            val daysLeft = DoseScheduler.calculateDaysLeft(
                pillCount = count,
                pillsPerDose = med.pillsPerDose,
                schedules = med.schedules,
                isPrn = false,
                isActive = true
            ) ?: return@forEach
            if (daysLeft > limit || warned.getString(med.id, null) == today) return@forEach
            manager.createNotificationChannel(
                NotificationChannel("stock", "Low stock", NotificationManager.IMPORTANCE_DEFAULT))
            manager.notify(med.id.hashCode(), NotificationCompat.Builder(context, "stock")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("Running low: ${med.name}")
                .setContentText("About $daysLeft days left")
                .build())
            warned.edit().putString(med.id, today).apply()
        }
    }

    fun dismissStockAlert(context: Context, medicationId: String) {
        context.getSystemService(NotificationManager::class.java).cancel(medicationId.hashCode())
        context.getSharedPreferences("stock_warnings", Context.MODE_PRIVATE)
            .edit().remove(medicationId).apply()
    }

    fun testNow(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        show(context, "test-reminder", "Test medicine alarm")
        return true
    }

    fun resolveAlarmSoundUri(context: Context): Uri? {
        val candidates = listOf(
            RingtoneManager.TYPE_ALARM,
            RingtoneManager.TYPE_RINGTONE,
            RingtoneManager.TYPE_NOTIFICATION
        )
        for (type in candidates) {
            val uri = RingtoneManager.getDefaultUri(type) ?: continue
            val playable = runCatching {
                context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false
            }.getOrDefault(false)
            if (playable) return uri
        }
        return RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
    }

    fun show(context: Context, id: String, title: String) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            Log.w("Reminders", "POST_NOTIFICATIONS permission not granted")
            return
        }
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.deleteNotificationChannel("doses_alarm")
        val alarmSound = resolveAlarmSoundUri(context)
        val channelId = "doses_alarm_v2"
        val channel = NotificationChannel(channelId, "Medicine alarms", NotificationManager.IMPORTANCE_HIGH).apply {
            enableVibration(true)
            setBypassDnd(true)
            setSound(
                alarmSound,
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
        }
        manager.createNotificationChannel(channel)
        val text = load(context)[id]?.text ?: "Open Dosely"
        val alarmIntent = Intent(context, AlarmActivity::class.java).apply {
            putExtra(AlarmActivity.EXTRA_ID, id)
            putExtra(AlarmActivity.EXTRA_TITLE, title)
            putExtra(AlarmActivity.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val fullScreenIntent = PendingIntent.getActivity(
            context,
            "full_$id".hashCode(),
            alarmIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        manager.notify(id.hashCode(), NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(text)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setSound(alarmSound)
            .setAutoCancel(true)
            .setContentIntent(fullScreenIntent)
            .setFullScreenIntent(fullScreenIntent, true)
            .addAction(0, "Taken", pending(context, TAKEN, id))
            .addAction(0, "Snooze 15 min", pending(context, SNOOZE, id))
            .build())
        runCatching { context.startActivity(alarmIntent) }
            .onFailure { Log.w("Reminders", "Direct AlarmActivity launch blocked; relying on fullScreenIntent", it) }
    }
}

class ReminderSyncWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = try {
        val supabase = SupabaseClientProvider.client
        supabase.auth.awaitInitialization()
        val userId = supabase.auth.currentUserOrNull()?.id ?: return Result.success()
        val profileId = SupabaseRepositoryProvider.getOrFetchProfileId(userId) ?: return Result.success()
        Reminders.sync(applicationContext, SupabaseRepositoryProvider.homeRepository, profileId)
        Result.success()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e("Reminders", "Periodic sync failed", e)
        Result.retry()
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) return Reminders.restore(context)
        val id = intent.data?.lastPathSegment ?: return
        when (intent.action) {
            ALARM -> Reminders.show(context, id, "Time for your medicine")
            SNOOZE -> Reminders.snooze(context, id)
            TAKEN -> {
                TakenQueue.add(context, id)
                Reminders.cancel(context, id)
            }
        }
    }
}