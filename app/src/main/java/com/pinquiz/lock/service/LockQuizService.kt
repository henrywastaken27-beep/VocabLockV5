package com.pinquiz.lock.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import androidx.core.app.NotificationCompat
import com.pinquiz.lock.LockQuizActivity
import com.pinquiz.lock.R

/**
 * Foreground Service lắng nghe sự kiện bật màn hình / mở khóa (ACTION_SCREEN_ON, ACTION_USER_PRESENT)
 * và giữ màn hình trắc nghiệm luôn được đưa lại lên trên cùng nếu người dùng chưa trả lời đúng.
 */
class LockQuizService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private val relaunchGuard = object : Runnable {
        override fun run() {
            if (isQuizCurrentlyLocked && Settings.canDrawOverlays(this@LockQuizService)) {
                launchLockQuiz()
            }
            handler.postDelayed(this, 1200L)
        }
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_ON ||
                intent.action == Intent.ACTION_USER_PRESENT
            ) {
                if (Settings.canDrawOverlays(context)) {
                    isQuizCurrentlyLocked = true
                    launchLockQuiz()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification())

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(screenReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(screenReceiver, filter)
        }
        handler.post(relaunchGuard)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(relaunchGuard)
        isQuizCurrentlyLocked = false
        runCatching { unregisterReceiver(screenReceiver) }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun launchLockQuiz() {
        val launchIntent = Intent(this, LockQuizActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        }
        runCatching { startActivity(launchIntent) }
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        )
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(getString(R.string.notification_text))
            .setOngoing(true)
            .build()
    }

    companion object {
        @Volatile
        var isQuizCurrentlyLocked: Boolean = false
        private const val CHANNEL_ID = "pinquiz_lock_channel"
        private const val NOTIFICATION_ID = 1001
    }
}
