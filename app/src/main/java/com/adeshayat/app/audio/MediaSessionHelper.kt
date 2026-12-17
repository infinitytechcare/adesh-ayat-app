package com.adeshayat.app.audio

import android.app.Application
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.media.app.NotificationCompat.MediaStyle
import com.adeshayat.app.MainActivity
import com.adeshayat.app.R

/**
 * অ্যাপের তেলাওয়াতকে ফোনের সিস্টেম মিডিয়া কন্ট্রোলের সাথে যুক্ত রাখে:
 * কুইক সেটিংস/নোটিফিকেশনের প্লেয়ার, লক স্ক্রিন, ব্লুটুথ হেডফোনের বাটন।
 * যেদিক থেকেই প্লে/পজ করা হোক, দুই জায়গায় একই অবস্থা দেখায়।
 * সাথে অডিও ফোকাস (অন্য অ্যাপ বা কল এলে থামা) আর হেডফোন খুললে থামা।
 */
class MediaSessionHelper(
    private val app: Application,
    private val controls: Controls,
) {
    interface Controls {
        fun play()
        fun pause()
        fun next()
        fun previous()
        fun stop()
    }

    /** সিস্টেমকে দেখানোর জন্য বর্তমান অবস্থা */
    data class State(
        val active: Boolean,
        val playing: Boolean,
        val loading: Boolean,
        val title: String,
        val subtitle: String,
        val positionMs: Long,
        val durationMs: Long,
    )

    private val nm = app.getSystemService(NotificationManager::class.java)
    private val audioManager = app.getSystemService(AudioManager::class.java)

    val session = MediaSessionCompat(app, "AdeshAyat").apply {
        setCallback(object : MediaSessionCompat.Callback() {
            override fun onPlay() = controls.play()
            override fun onPause() = controls.pause()
            override fun onSkipToNext() = controls.next()
            override fun onSkipToPrevious() = controls.previous()
            override fun onStop() = controls.stop()
        })
        setSessionActivity(openAppIntent())
    }

    private var last: State? = null

    init {
        PlaybackBridge.helper = this
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "তেলাওয়াত চলছে", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "তেলাওয়াত চলার সময় প্লে/পজ নিয়ন্ত্রণ"
                    setShowBadge(false)
                }
            )
        }
    }

    fun update(state: State) {
        if (state == last) return
        val prev = last
        last = state

        if (!state.active) {
            session.setPlaybackState(
                PlaybackStateCompat.Builder()
                    .setState(PlaybackStateCompat.STATE_STOPPED, 0, 0f)
                    .setActions(ACTIONS)
                    .build()
            )
            session.isActive = false
            abandonFocus()
            setNoisyReceiver(false)
            PlaybackBridge.foreground = false
            PlaybackBridge.notification = null
            app.stopService(Intent(app, PlaybackService::class.java))
            nm.cancel(NOTIFICATION_ID)
            return
        }

        session.isActive = true
        if (prev?.title != state.title || prev.subtitle != state.subtitle || prev.durationMs != state.durationMs) {
            session.setMetadata(
                MediaMetadataCompat.Builder()
                    .putString(MediaMetadataCompat.METADATA_KEY_TITLE, state.title)
                    .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, state.subtitle)
                    .putString(MediaMetadataCompat.METADATA_KEY_ALBUM, APP_TITLE)
                    .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, state.durationMs.coerceAtLeast(0))
                    .build()
            )
        }
        val ps = when {
            state.loading -> PlaybackStateCompat.STATE_BUFFERING
            state.playing -> PlaybackStateCompat.STATE_PLAYING
            else -> PlaybackStateCompat.STATE_PAUSED
        }
        session.setPlaybackState(
            PlaybackStateCompat.Builder()
                .setState(ps, state.positionMs, if (state.playing) 1f else 0f)
                .setActions(ACTIONS)
                .build()
        )

        val wantsSound = state.playing || state.loading
        if (wantsSound) requestFocus()
        setNoisyReceiver(wantsSound)

        val notification = buildNotification(state)
        PlaybackBridge.notification = notification
        PlaybackBridge.foreground = wantsSound
        val service = PlaybackBridge.service
        if (wantsSound && service == null) {
            try {
                ContextCompat.startForegroundService(app, Intent(app, PlaybackService::class.java))
            } catch (e: Exception) {
                // অ্যাপ পেছনে থাকা অবস্থায় Android সার্ভিস চালু করতে না দিলে অন্তত নোটিফিকেশন দেখাই
                post(notification)
            }
        } else if (service != null) {
            service.refresh()
        } else {
            post(notification)
        }
    }

    private fun post(n: Notification) {
        try {
            nm.notify(NOTIFICATION_ID, n)
        } catch (ignored: SecurityException) {
            // Android 13+ এ নোটিফিকেশনের অনুমতি না থাকলে — সিস্টেম মিডিয়া কন্ট্রোল তবুও কাজ করে
        }
    }

    private fun buildNotification(s: State): Notification {
        val playPause = if (s.playing || s.loading) {
            NotificationCompat.Action(android.R.drawable.ic_media_pause, "থামান", serviceIntent(PlaybackService.ACTION_PAUSE))
        } else {
            NotificationCompat.Action(android.R.drawable.ic_media_play, "চালান", serviceIntent(PlaybackService.ACTION_PLAY))
        }
        return NotificationCompat.Builder(app, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_quran)
            .setContentTitle(s.title)
            .setContentText(s.subtitle)
            .setSubText(APP_TITLE)
            .setContentIntent(openAppIntent())
            .setDeleteIntent(serviceIntent(PlaybackService.ACTION_STOP))
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setOngoing(s.playing || s.loading)
            .addAction(android.R.drawable.ic_media_previous, "আগের", serviceIntent(PlaybackService.ACTION_PREV))
            .addAction(playPause)
            .addAction(android.R.drawable.ic_media_next, "পরের", serviceIntent(PlaybackService.ACTION_NEXT))
            .setStyle(
                MediaStyle()
                    .setMediaSession(session.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2)
            )
            .build()
    }

    private fun openAppIntent(): PendingIntent = PendingIntent.getActivity(
        app, 0,
        Intent(app, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun serviceIntent(action: String): PendingIntent = PendingIntent.getForegroundService(
        app, action.hashCode(),
        Intent(app, PlaybackService::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** নোটিফিকেশন বা সার্ভিস থেকে আসা বোতাম চাপা */
    fun handleAction(action: String?) {
        when (action) {
            PlaybackService.ACTION_PLAY -> controls.play()
            PlaybackService.ACTION_PAUSE -> controls.pause()
            PlaybackService.ACTION_NEXT -> controls.next()
            PlaybackService.ACTION_PREV -> controls.previous()
            PlaybackService.ACTION_STOP -> controls.stop()
        }
    }

    // ------------------------------------------------------------ audio focus

    private var hasFocus = false
    private var resumeOnGain = false

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                hasFocus = false
                resumeOnGain = false
                controls.pause()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                // ফোন কল বা অল্প সময়ের জন্য অন্য অডিও — পরে আবার চালু হবে
                resumeOnGain = last?.playing == true
                controls.pause()
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                hasFocus = true
                if (resumeOnGain) {
                    resumeOnGain = false
                    controls.play()
                }
            }
        }
    }

    private val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )
        .setOnAudioFocusChangeListener(focusListener)
        .setWillPauseWhenDucked(false)
        .build()

    private fun requestFocus() {
        if (hasFocus) return
        hasFocus = audioManager.requestAudioFocus(focusRequest) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    private fun abandonFocus() {
        if (!hasFocus) return
        audioManager.abandonAudioFocusRequest(focusRequest)
        hasFocus = false
        resumeOnGain = false
    }

    // ------------------------------------------------------------ headphones unplugged

    private var noisyRegistered = false
    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) controls.pause()
        }
    }

    private fun setNoisyReceiver(on: Boolean) {
        if (on == noisyRegistered) return
        if (on) {
            ContextCompat.registerReceiver(
                app, noisyReceiver, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        } else {
            try {
                app.unregisterReceiver(noisyReceiver)
            } catch (ignored: IllegalArgumentException) {
            }
        }
        noisyRegistered = on
    }

    fun release() {
        update(State(false, false, false, "", "", 0, 0))
        session.release()
        if (PlaybackBridge.helper === this) PlaybackBridge.helper = null
    }

    companion object {
        const val CHANNEL = "playback"
        const val NOTIFICATION_ID = 7
        const val APP_TITLE = "আদেশ ও নিষেধের আয়াত"
        private const val ACTIONS =
            PlaybackStateCompat.ACTION_PLAY or PlaybackStateCompat.ACTION_PAUSE or
                PlaybackStateCompat.ACTION_PLAY_PAUSE or PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
                PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or PlaybackStateCompat.ACTION_STOP
    }
}

/** ভিউমডেল, সার্ভিস আর নোটিফিকেশনের মধ্যে যোগাযোগ */
object PlaybackBridge {
    var helper: MediaSessionHelper? = null
    var service: PlaybackService? = null
    var notification: Notification? = null
    /** এখন তেলাওয়াত চলছে কিনা (চললে সার্ভিস ফোরগ্রাউন্ডে থাকে) */
    var foreground: Boolean = false
}
