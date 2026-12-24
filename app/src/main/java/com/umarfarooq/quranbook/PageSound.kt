package com.umarfarooq.quranbook

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.media.AudioAttributes
import android.media.SoundPool

/** Short paper sound played when a page turns. */
class PageSound(ctx: Context) {
    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(2)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
    private var soundId = 0
    private var ready = false

    init {
        pool.setOnLoadCompleteListener { _, _, status -> ready = status == 0 }
        soundId = pool.load(ctx.applicationContext, R.raw.page_flip, 1)
    }

    fun play() {
        if (ready) pool.play(soundId, 0.8f, 0.8f, 1, 0, 1f)
    }

    fun release() {
        pool.release()
    }
}

fun Context.findActivity(): Activity? {
    var c: Context = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}
