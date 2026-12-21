package com.example.data

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class TaxiAudioManager(private val context: Context) {

    private var player: MediaPlayer? = null

    fun playNewTripAlert() {
        vibrate()
        playRemoteOrFallback(FirebaseConfig.AUDIO_WHISTLE_URL)
    }

    fun playDriverMarkedArrived() {
        playRemoteOrFallback(FirebaseConfig.AUDIO_DRIVER_ARRIVED_URL)
    }

    fun playPassengerTaxiArrived() {
        vibrate()
        playRemoteOrFallback(FirebaseConfig.AUDIO_PASSENGER_ARRIVED_URL)
    }

    private fun playRemoteOrFallback(url: String) {
        try {
            player?.release()
            player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .build()
                )
                setDataSource(url)
                setOnPreparedListener { it.start() }
                setOnCompletionListener {
                    it.release()
                    if (player === it) player = null
                }
                setOnErrorListener { mp, _, _ ->
                    mp.release()
                    if (player === mp) player = null
                    playSystemFallback()
                    true
                }
                prepareAsync()
            }
        } catch (_: Exception) {
            playSystemFallback()
        }
    }

    private fun playSystemFallback() {
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            RingtoneManager.getRingtone(context, uri)?.play()
        } catch (_: Exception) {
        }
    }

    @Suppress("DEPRECATION")
    private fun vibrate() {
        try {
            val pattern = longArrayOf(0, 220, 120, 220)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v?.vibrate(VibrationEffect.createWaveform(pattern, -1))
                } else {
                    v?.vibrate(pattern, -1)
                }
            }
        } catch (_: Exception) {
        }
    }

    fun release() {
        try {
            player?.release()
        } catch (_: Exception) {
        }
        player = null
    }
}
