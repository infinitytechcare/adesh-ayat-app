package com.adeshayat.app.audio

import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.adeshayat.app.R

/**
 * তেলাওয়াত চলার সময় অ্যাপকে সচল রাখে (স্ক্রিন বন্ধ থাকলেও) এবং
 * নোটিফিকেশনের প্লে/পজ/পরের/আগের বোতাম অ্যাপে পৌঁছে দেয়।
 * অডিও নিজে বাজে PlayerViewModel-এ।
 */
class PlaybackService : Service() {

    override fun onCreate() {
        super.onCreate()
        PlaybackBridge.service = this
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // startForegroundService দিয়ে চালু হলে ৫ সেকেন্ডের মধ্যে startForeground দরকার
        goForeground()
        val helper = PlaybackBridge.helper
        if (helper == null) {
            // অ্যাপ বন্ধ হয়ে গেছে — কিছু করার নেই
            stopEverything()
            return START_NOT_STICKY
        }
        intent?.action?.let { helper.handleAction(it) }
        refresh()
        return START_NOT_STICKY
    }

    private fun goForeground() {
        val n = PlaybackBridge.notification ?: NotificationCompat.Builder(this, MediaSessionHelper.CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_quran)
            .setContentTitle(MediaSessionHelper.APP_TITLE)
            .setSilent(true)
            .build()
        ServiceCompat.startForeground(
            this, MediaSessionHelper.NOTIFICATION_ID, n,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0,
        )
    }

    /** বর্তমান অবস্থা অনুযায়ী নোটিফিকেশন হালনাগাদ; থামানো থাকলে ফোরগ্রাউন্ড ছেড়ে দেয় */
    fun refresh() {
        val n = PlaybackBridge.notification
        if (n == null) {
            stopEverything()
            return
        }
        if (PlaybackBridge.foreground) {
            ServiceCompat.startForeground(
                this, MediaSessionHelper.NOTIFICATION_ID, n,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0,
            )
        } else {
            // পজ অবস্থায় নোটিফিকেশন থাকে, তবে সরিয়ে দেওয়া যায়
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
            try {
                getSystemService(NotificationManager::class.java).notify(MediaSessionHelper.NOTIFICATION_ID, n)
            } catch (ignored: SecurityException) {
            }
        }
    }

    private fun stopEverything() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // রিসেন্ট থেকে অ্যাপ সরিয়ে দিলে তেলাওয়াত থামিয়ে দিই
        PlaybackBridge.helper?.handleAction(ACTION_STOP)
        stopEverything()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        if (PlaybackBridge.service === this) PlaybackBridge.service = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_PLAY = "com.adeshayat.app.PLAY"
        const val ACTION_PAUSE = "com.adeshayat.app.PAUSE"
        const val ACTION_NEXT = "com.adeshayat.app.NEXT"
        const val ACTION_PREV = "com.adeshayat.app.PREV"
        const val ACTION_STOP = "com.adeshayat.app.STOP"
    }
}
