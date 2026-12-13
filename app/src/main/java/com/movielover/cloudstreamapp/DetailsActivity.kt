package com.movielover.cloudstreamapp

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import coil.load

class DetailsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_details)

        val ivPoster = findViewById<ImageView>(R.id.ivDetailPoster)
        val tvTitle = findViewById<TextView>(R.id.tvDetailTitle)
        val tvMeta = findViewById<TextView>(R.id.tvDetailMeta)
        val tvDesc = findViewById<TextView>(R.id.tvDetailDesc)
        val btnPlay = findViewById<Button>(R.id.btnPlay)
        val btnDownload = findViewById<Button>(R.id.btnDownload)

        val title = intent.getStringExtra("EXTRA_TITLE") ?: "Media Title"
        val poster = intent.getStringExtra("EXTRA_POSTER") ?: ""
        val baseMeta = intent.getStringExtra("EXTRA_META") ?: "1080p · Stream Ready"
        val baseDesc = intent.getStringExtra("EXTRA_DESC")
            ?: "High-definition streaming media available to play."
        val fallbackStreamUrl = intent.getStringExtra("EXTRA_STREAM_URL")
            ?: "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4"

        val resolved = ExtensionStorage.resolveStreamForTitle(
            context = this,
            title = title,
            fallbackUrl = fallbackStreamUrl
        )

        tvTitle.text = title
        tvMeta.text = "$baseMeta · Source: ${resolved.sourceName}"
        tvDesc.text = "$baseDesc\n\nActive Source: ${resolved.sourceName} (${resolved.qualityLabel})"

        if (poster.isNotBlank()) {
            ivPoster.load(poster)
        }

        btnPlay.setOnClickListener {
            val intent = Intent(this, PlayerActivity::class.java).apply {
                putExtra("STREAM_URL", resolved.streamUrl)
                putExtra("TITLE", title)
            }
            startActivity(intent)
        }

        btnDownload.setOnClickListener {
            Toast.makeText(
                this,
                "Source (${resolved.sourceName}): ${resolved.streamUrl}",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
