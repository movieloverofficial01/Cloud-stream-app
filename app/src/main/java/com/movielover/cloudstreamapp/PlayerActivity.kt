package com.movielover.cloudstreamapp

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

class PlayerActivity : AppCompatActivity() {

    private var player: ExoPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_player)

        val playerView = findViewById<PlayerView>(R.id.playerView)
        val streamUrl = intent.getStringExtra("STREAM_URL")?.trim().orEmpty()
        val title = intent.getStringExtra("TITLE") ?: "Playing Media"

        if (streamUrl.isEmpty() || (!streamUrl.startsWith("http://") && !streamUrl.startsWith("https://"))) {
            Toast.makeText(
                this,
                "Invalid stream link for $title. Add a direct .mp4 or .m3u8 URL.",
                Toast.LENGTH_LONG
            ).show()
            finish()
            return
        }

        val exoPlayer = ExoPlayer.Builder(this).build().also { exo ->
            player = exo
            playerView.player = exo

            exo.addListener(object : Player.Listener {
                override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                    val reason = error.message ?: "Playback error code ${error.errorCode}"
                    Toast.makeText(
                        this@PlayerActivity,
                        "Cannot play: $reason",
                        Toast.LENGTH_LONG
                    ).show()
                }
            })

            val mediaItem = MediaItem.fromUri(Uri.parse(streamUrl))
            exo.setMediaItem(mediaItem)
            exo.prepare()
            exo.playWhenReady = true
        }
    }

    override fun onStop() {
        super.onStop()
        player?.playWhenReady = false
    }

    override fun onDestroy() {
        super.onDestroy()
        player?.release()
        player = null
    }
}
