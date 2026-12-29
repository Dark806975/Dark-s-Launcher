package com.dark.launcher.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.dark.launcher.R

object SoundHelper {
    private var soundPool: SoundPool? = null
    private var tapId: Int = 0
    private var swipeId: Int = 0
    private var openId: Int = 0
    private var loaded = false
    var enabled: Boolean = true

    fun init(context: Context) {
        if (soundPool != null) return
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(4)
            .setAudioAttributes(attrs)
            .build().apply {
                tapId = load(context, R.raw.ui_tap, 1)
                swipeId = load(context, R.raw.ui_swipe, 1)
                openId = load(context, R.raw.ui_open, 1)
                setOnLoadCompleteListener { _, _, status ->
                    if (status == 0) loaded = true
                }
            }
    }

    fun playTap() {
        if (!enabled || !loaded || tapId == 0) return
        soundPool?.play(tapId, 0.45f, 0.45f, 1, 0, 1.0f)
    }

    fun playSwipe() {
        if (!enabled || !loaded || swipeId == 0) return
        soundPool?.play(swipeId, 0.45f, 0.45f, 1, 0, 1.0f)
    }

    fun playOpen() {
        if (!enabled || !loaded || openId == 0) return
        soundPool?.play(openId, 0.50f, 0.50f, 1, 0, 1.0f)
    }

    fun release() {
        soundPool?.release()
        soundPool = null
        loaded = false
    }
}
