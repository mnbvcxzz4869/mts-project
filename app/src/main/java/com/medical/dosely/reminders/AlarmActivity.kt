package com.medical.dosely.reminders

import android.app.KeyguardManager
import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.medical.dosely.ui.components.DoselyButton
import com.medical.dosely.ui.components.DoselyButtonType
import com.medical.dosely.ui.components.DoselyCard
import com.medical.dosely.ui.theme.DoselyColors
import com.medical.dosely.ui.theme.DoselyDimens
import com.medical.dosely.ui.theme.DoselyTheme

class AlarmActivity : ComponentActivity() {
    private var mediaPlayer: MediaPlayer? = null
    private var fallbackRingtone: Ringtone? = null
    private var vibrator: Vibrator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            getSystemService(KeyguardManager::class.java)?.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }

        val id = intent.getStringExtra(EXTRA_ID).orEmpty()
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Time for your medicine"
        val text = intent.getStringExtra(EXTRA_TEXT) ?: "Open Dosely to confirm your dose"

        startAlarmSoundAndVibration()

        setContent {
            DoselyTheme {
                AlarmScreen(
                    title = title,
                    medicineText = text,
                    onTaken = {
                        stopAlarmSoundAndVibration()
                        if (id.isNotBlank() && id != "test-reminder") {
                            TakenQueue.add(applicationContext, id)
                            Reminders.cancel(applicationContext, id)
                        } else {
                            Reminders.cancelNotificationOnly(applicationContext, id)
                        }
                        finish()
                    },
                    onSnooze = {
                        stopAlarmSoundAndVibration()
                        if (id.isNotBlank() && id != "test-reminder") {
                            Reminders.snooze(applicationContext, id)
                        } else {
                            Reminders.cancelNotificationOnly(applicationContext, id)
                        }
                        finish()
                    }
                )
            }
        }
    }

    private fun startAlarmSoundAndVibration() {
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val uris = listOfNotNull(
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE),
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        ).distinct()

        var started = false
        for (uri in uris) {
            try {
                val player = MediaPlayer().apply {
                    setDataSource(applicationContext, uri)
                    setAudioAttributes(audioAttrs)
                    isLooping = true
                    prepare()
                    start()
                }
                mediaPlayer = player
                started = true
                break
            } catch (e: Exception) {
                Log.w("AlarmActivity", "MediaPlayer failed for $uri", e)
            }
        }
        if (!started) {
            for (uri in uris) {
                try {
                    val ringtone = RingtoneManager.getRingtone(applicationContext, uri) ?: continue
                    ringtone.audioAttributes = audioAttrs
                    ringtone.play()
                    fallbackRingtone = ringtone
                    started = true
                    break
                } catch (e: Exception) {
                    Log.e("AlarmActivity", "Ringtone fallback failed for $uri", e)
                }
            }
        }
        if (!started) {
            Log.e("AlarmActivity", "No playable alarm/ringtone/notification sound found on device")
        }

        try {
            val vib = if (Build.VERSION.SDK_INT >= 31) {
                getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            vibrator = vib
            val pattern = longArrayOf(0, 600, 400)
            if (Build.VERSION.SDK_INT >= 26) {
                vib?.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vib?.vibrate(pattern, 0)
            }
        } catch (e: Exception) {
            Log.e("AlarmActivity", "Vibration failed", e)
        }
    }

    private fun stopAlarmSoundAndVibration() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        runCatching { fallbackRingtone?.stop() }
        fallbackRingtone = null
        runCatching { vibrator?.cancel() }
        vibrator = null
    }

    override fun onDestroy() {
        stopAlarmSoundAndVibration()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_ID = "alarm_id"
        const val EXTRA_TITLE = "alarm_title"
        const val EXTRA_TEXT = "alarm_text"
    }
}

@Composable
private fun AlarmScreen(
    title: String,
    medicineText: String,
    onTaken: () -> Unit,
    onSnooze: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DoselyColors.SecondaryText)
            .padding(DoselyDimens.screenHorizontal),
        contentAlignment = Alignment.Center
    ) {
        DoselyCard(contentPadding = 24.dp, shadowElevation = 4.dp) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Alarm,
                    contentDescription = "Medicine alarm",
                    tint = DoselyColors.Secondary,
                    modifier = Modifier.size(64.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = DoselyColors.PrimaryText,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = medicineText,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = DoselyColors.PrimaryText,
                    textAlign = TextAlign.Center
                )
                DoselyButton(
                    text = "CONFIRM DOSE TAKEN",
                    type = DoselyButtonType.Ping,
                    onClick = onTaken
                )
                DoselyButton(
                    text = "SNOOZE 15 MINUTES",
                    type = DoselyButtonType.Outline,
                    onClick = onSnooze
                )
            }
        }
    }
}
