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

        val title = intent.getStringExtra("EXTRA_TITLE") ?: "Untitled"
        val posterUrl = intent.getStringExtra("EXTRA_POSTER") ?: ""
        val meta = intent.getStringExtra("EXTRA_META") ?: "1080p · Stream Ready"
        val desc = intent.getStringExtra("EXTRA_DESC")
            ?: "Select Play to start streaming or Download to save for later."
        val streamUrl = intent.getStringExtra("EXTRA_STREAM_URL")
            ?: "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4"

        val ivPoster = findViewById<ImageView>(R.id.ivDetailPoster)
        val tvTitle = findViewById<TextView>(R.id.tvDetailTitle)
        val tvMeta = findViewById<TextView>(R.id.tvDetailMeta)
        val tvDesc = findViewById<TextView>(R.id.tvDetailDesc)
        val btnPlay = findViewById<Button>(R.id.btnPlay)
        val btnDownload = findViewById<Button>(R.id.btnDownload)

        tvTitle.text = title
        tvMeta.text = meta
        tvDesc.text = desc
        if (posterUrl.isNotEmpty()) {
            ivPoster.load(posterUrl)
        }

        btnPlay.setOnClickListener {
            val intent = Intent(this, PlayerActivity::class.java).apply {
                putExtra("EXTRA_STREAM_URL", streamUrl)
            }
            startActivity(intent)
        }

        btnDownload.setOnClickListener {
            Toast.makeText(this, "Downloading: $title", Toast.LENGTH_SHORT).show()
        }
    }
}
