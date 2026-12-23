package com.bluffsy.game.util

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.bluffsy.game.R

enum class Sfx { PAPER, TICK, DING, SNEAKY, WIN, LOSE, BUZZ }

/** Short sounds and vibration. Every call is safe even if the phone has no vibrator or audio fails. */
class Feedback(ctx: Context) {
    var soundOn = true
    var vibrationOn = true

    private val pool: SoundPool? = try {
        SoundPool.Builder().setMaxStreams(4).setAudioAttributes(
            AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
        ).build()
    } catch (e: Exception) {
        null
    }

    private val ids: Map<Sfx, Int> = pool?.let { p ->
        mapOf(
            Sfx.PAPER to p.load(ctx, R.raw.paper, 1),
            Sfx.TICK to p.load(ctx, R.raw.tick, 1),
            Sfx.DING to p.load(ctx, R.raw.ding, 1),
            Sfx.SNEAKY to p.load(ctx, R.raw.sneaky, 1),
            Sfx.WIN to p.load(ctx, R.raw.win, 1),
            Sfx.LOSE to p.load(ctx, R.raw.lose, 1),
            Sfx.BUZZ to p.load(ctx, R.raw.buzz, 1),
        )
    } ?: emptyMap()

    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= 31) {
            (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (e: Exception) {
        null
    }

    fun play(s: Sfx, volume: Float = 1f) {
        if (!soundOn) return
        val id = ids[s] ?: return
        try { pool?.play(id, volume, volume, 1, 0, 1f) } catch (_: Exception) { }
    }

    fun buzz(ms: Long = 20) {
        if (!vibrationOn) return
        val v = vibrator ?: return
        try {
            if (!v.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= 26) {
                v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(ms)
            }
        } catch (_: Exception) { }
    }

    fun release() {
        try { pool?.release() } catch (_: Exception) { }
    }
}
