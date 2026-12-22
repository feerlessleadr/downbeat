package com.feerlessleadr.downbeat.local

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

/** Throwaway spike: `adb shell am start -n .../.local.SpikePlayActivity --es url <url>`. */
class SpikePlayActivity : Activity() {
    private var player: ExoPlayer? = null
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = intent.getStringExtra("url") ?: return finish()
        val p = ExoPlayer.Builder(this).build()
        player = p
        p.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                Log.i("SpikePlay", "state=$state duration=${p.duration}")
            }
            override fun onPlayerError(error: PlaybackException) {
                Log.e("SpikePlay", "error ${error.errorCodeName}: ${error.message}")
            }
        })
        p.setMediaItem(MediaItem.fromUri(url))
        p.prepare()
        p.play()
        val tick = object : Runnable {
            override fun run() {
                Log.i("SpikePlay", "pos=${p.currentPosition} playing=${p.isPlaying}")
                handler.postDelayed(this, 2000)
            }
        }
        handler.post(tick)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        player?.release()
        super.onDestroy()
    }
}
