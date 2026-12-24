package com.recordmusic.app.service

import android.app.PendingIntent
import android.content.Intent
import android.media.audiofx.Equalizer
import android.os.Bundle
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.recordmusic.app.MainActivity
import com.recordmusic.app.data.EqPreset

class PlaybackService : MediaSessionService() {

    private var player: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    private var equalizer: Equalizer? = null
    private var currentPreset: EqPreset = EqPreset.WARM_VINYL

    private val sessionCallback = object : MediaSession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo
        ): MediaSession.ConnectionResult {
            val commands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
                .buildUpon()
                .add(COMMAND_SET_EQ_PRESET)
                .build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(commands)
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle
        ): ListenableFuture<SessionResult> {
            if (customCommand.customAction == ACTION_SET_EQ_PRESET) {
                val presetId = args.getString(EXTRA_EQ_PRESET_ID)
                val preset = EqPreset.entries.firstOrNull { it.id == presetId } ?: EqPreset.FLAT
                currentPreset = preset
                applyEqualizerPreset(preset)
                return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }
            return super.onCustomCommand(session, controller, customCommand, args)
        }
    }

    override fun onCreate() {
        super.onCreate()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val exoPlayer = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        exoPlayer.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                setupEqualizer(audioSessionId)
            }
        })

        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        player = exoPlayer
        mediaSession = MediaSession.Builder(this, exoPlayer)
            .setSessionActivity(sessionActivityPendingIntent)
            .setCallback(sessionCallback)
            .build()

        if (exoPlayer.audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
            setupEqualizer(exoPlayer.audioSessionId)
        }
    }

    private fun setupEqualizer(audioSessionId: Int) {
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId == 0) return
        try {
            equalizer?.release()
            equalizer = Equalizer(0, audioSessionId).apply {
                enabled = true
            }
            applyEqualizerPreset(currentPreset)
        } catch (_: Exception) {
            equalizer = null
        }
    }

    private fun applyEqualizerPreset(preset: EqPreset) {
        val eq = equalizer ?: return
        try {
            val bands = eq.numberOfBands.toInt()
            val minMb = eq.bandLevelRange[0].toInt()
            val maxMb = eq.bandLevelRange[1].toInt()
            val halfRange = (maxMb - minMb) / 2
            val curve = curveForPreset(preset)

            for (i in 0 until bands) {
                val ratio = if (bands == 1) 0f else i.toFloat() / (bands - 1).toFloat()
                val idx = (ratio * (curve.size - 1)).toInt().coerceIn(0, curve.size - 1)
                val targetMb = (curve[idx] * halfRange * 0.45f).toInt().coerceIn(minMb, maxMb)
                eq.setBandLevel(i.toShort(), targetMb.toShort())
            }
            eq.enabled = true
        } catch (_: Exception) {
            // Device may not support Equalizer modifications
        }
    }

    private fun curveForPreset(preset: EqPreset): FloatArray = when (preset) {
        EqPreset.FLAT -> floatArrayOf(0f, 0f, 0f, 0f, 0f)
        EqPreset.WARM_VINYL -> floatArrayOf(0.55f, 0.35f, 0.10f, -0.15f, -0.35f)
        EqPreset.BASS_BOOST -> floatArrayOf(0.90f, 0.55f, 0.0f, 0.0f, 0.10f)
        EqPreset.VOCAL -> floatArrayOf(-0.20f, 0.15f, 0.65f, 0.45f, 0.10f)
        EqPreset.ROCK -> floatArrayOf(0.65f, 0.25f, -0.20f, 0.35f, 0.70f)
        EqPreset.JAZZ -> floatArrayOf(0.45f, 0.20f, -0.10f, 0.25f, 0.45f)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val currentPlayer = mediaSession?.player
        if (currentPlayer == null || !currentPlayer.playWhenReady || currentPlayer.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        try {
            equalizer?.release()
        } catch (_: Exception) {
        }
        equalizer = null
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        player = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_SET_EQ_PRESET = "com.recordmusic.app.ACTION_SET_EQ_PRESET"
        const val EXTRA_EQ_PRESET_ID = "extra_eq_preset_id"
        val COMMAND_SET_EQ_PRESET = SessionCommand(ACTION_SET_EQ_PRESET, Bundle.EMPTY)
    }
}
