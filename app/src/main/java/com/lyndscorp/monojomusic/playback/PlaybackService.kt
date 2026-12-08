package com.lyndscorp.monojomusic.playback

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.common.util.UnstableApi
import com.lyndscorp.monojomusic.R

/**
 * El reproductor vive en este servicio, no en la Activity. Así continúa funcionando
 * al bloquear el móvil, cambiar de aplicación o cerrar la pantalla principal.
 */
@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {
    private lateinit var player: ExoPlayer
    private lateinit var mediaSession: MediaSession
    private lateinit var audioManager: AudioManager
    private var deviceCallback: AudioDeviceCallback? = null
    private var outputFingerprint: Set<String> = emptySet()

    override fun onCreate() {
        super.onCreate()

        val notificationProvider = DefaultMediaNotificationProvider.Builder(this).build()
        notificationProvider.setSmallIcon(R.drawable.media3_notification_small_icon)
        setMediaNotificationProvider(notificationProvider)

        val attributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        player = ExoPlayer.Builder(this)
            .setAudioAttributes(attributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        mediaSession = MediaSession.Builder(this, player).build()
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        outputFingerprint = currentOutputFingerprint()
        registerAudioDeviceWatcher()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession = mediaSession

    private fun registerAudioDeviceWatcher() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return

        deviceCallback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
                onOutputDevicesChanged()
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
                onOutputDevicesChanged()
            }
        }
        audioManager.registerAudioDeviceCallback(deviceCallback, Handler(Looper.getMainLooper()))
    }

    private fun currentOutputFingerprint(): Set<String> =
        audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            .map { "${it.id}:${it.type}" }
            .toSet()

    private fun onOutputDevicesChanged() {
        val current = currentOutputFingerprint()
        if (current != outputFingerprint) {
            outputFingerprint = current
            val pauseOnChange = getSharedPreferences("monojo_settings", Context.MODE_PRIVATE)
                .getBoolean("pause_on_output_change", true)
            if (pauseOnChange && player.isPlaying) {
                player.pause()
            }
        }
    }

    override fun onDestroy() {
        deviceCallback?.let { callback ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                audioManager.unregisterAudioDeviceCallback(callback)
            }
        }
        mediaSession.release()
        player.release()
        super.onDestroy()
    }
}
