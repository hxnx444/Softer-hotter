package com.example.notifications

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import com.example.R

data class AdhanAudioOption(
    val id: String,
    val label: String,
    val subtitle: String,
    val rawResId: Int
)

val ADHAN_AUDIO_OPTIONS = listOf(
    AdhanAudioOption(
        id = "adhan_makkah",
        label = "Makkah Hijaz Tone",
        subtitle = "Warm Hijaz-inspired melodic prayer call",
        rawResId = R.raw.adhan_makkah
    ),
    AdhanAudioOption(
        id = "adhan_madinah",
        label = "Madinah Bayati Tone",
        subtitle = "Calm Bayati-inspired gentle call",
        rawResId = R.raw.adhan_madinah
    ),
    AdhanAudioOption(
        id = "adhan_fajr",
        label = "Fajr Dawn Cadence",
        subtitle = "Soft, serene dawn melody",
        rawResId = R.raw.adhan_fajr
    ),
    AdhanAudioOption(
        id = "adhan_soft_chime",
        label = "Soft Blossom Chime",
        subtitle = "Delicate warm bell chime",
        rawResId = R.raw.adhan_soft_chime
    )
)

object AdhanUriResolver {
    fun resolveSoundUri(context: Context, soundId: String, customUri: String): Uri {
        if (soundId == "custom" && customUri.isNotBlank()) {
            return Uri.parse(customUri)
        }
        val option = ADHAN_AUDIO_OPTIONS.firstOrNull { it.id == soundId } ?: ADHAN_AUDIO_OPTIONS.first()
        return Uri.parse("android.resource://${context.packageName}/${option.rawResId}")
    }
}

class AdhanAudioPlayer(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null

    fun playPreview(soundId: String, customUri: String, onFinished: () -> Unit = {}) {
        stop()
        try {
            val uri = AdhanUriResolver.resolveSoundUri(context, soundId, customUri)
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(context, uri)
                setOnCompletionListener {
                    stop()
                    onFinished()
                }
                setOnErrorListener { _, _, _ ->
                    stop()
                    onFinished()
                    true
                }
                prepare()
                start()
            }
        } catch (e: Exception) {
            Log.e("AdhanAudioPlayer", "Failed to play Adhan audio", e)
            stop()
            onFinished()
        }
    }

    fun stop() {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        } catch (_: Exception) {
        } finally {
            mediaPlayer = null
        }
    }
}
