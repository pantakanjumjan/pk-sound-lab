package com.pksoundlab.dsp

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat

class DspAudioService : Service() {

    companion object {
        const val CHANNEL_ID = "pk_sound_lab_dsp"
        const val NOTIF_ID = 1001
        const val ACTION_START = "com.pksoundlab.dsp.START"
        const val ACTION_STOP = "com.pksoundlab.dsp.STOP"

        fun start(context: Context) {
            val intent = Intent(context, DspAudioService::class.java).setAction(ACTION_START)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, DspAudioService::class.java))
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            DspEngine.release()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        startForeground(NOTIF_ID, buildNotification())
        DspEngine.attachGlobal()
        return START_STICKY
    }

    override fun onDestroy() {
        DspEngine.release()
        super.onDestroy()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = getSystemService(NotificationManager::class.java)
            val ch = NotificationChannel(
                CHANNEL_ID,
                "PK SOUND LAB Live DSP",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "30-Band EQ + 3-Way Crossover ทำงานเบื้องหลังสำหรับ YouTube และทุกแอป"
            }
            mgr.createNotificationChannel(ch)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this, 1,
            Intent(this, DspAudioService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("PK SOUND LAB — LIVE DSP ON")
            .setContentText("30-Band EQ + 3-Way Crossover กำลังปรับเสียง YouTube / ระบบสดๆ")
            .setSmallIcon(R.drawable.ic_launcher_pk)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, "ปิด DSP", stopIntent)
            .build()
    }
}
