package com.movielover.cloudstreamapp

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil.load

data class SimpleMedia(
    val title: String,
    val posterUrl: String,
    val meta: String = "1080p · Stream Ready",
    val description: String = "Watch high-quality streaming media or save for offline viewing.",
    val streamUrl: String = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4"
)

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val btnOpenExtensions = findViewById<Button>(R.id.btnOpenExtensions)
        btnOpenExtensions.setOnClickListener {
            startActivity(Intent(this, ExtensionsActivity::class.java))
        }

        val rvContinue = findViewById<RecyclerView>(R.id.rvContinueWatching)
        val rvCatalog = findViewById<RecyclerView>(R.id.rvCatalog)

        rvContinue.layoutManager =
            LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        rvCatalog.layoutManager =
            LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)

        val continueItems = listOf(
            SimpleMedia(
                title = "Mirzapur",
                posterUrl = "https://placehold.co/300x450/1b1b26/ffffff?text=Mirzapur",
                meta = "Series · S1:E1 · 1080p",
                description = "Resume watching from where you left off."
            ),
            SimpleMedia(
                title = "Harry Potter 2",
                posterUrl = "https://placehold.co/300x450/1b1b26/ffffff?text=HP+2",
                meta = "Movie · Blu-Ray · 1080p",
                description = "Adventure and fantasy movie ready to play."
            )
        )

        val catalogItems = listOf(
            SimpleMedia(
                title = "Classroom of the Elite",
                posterUrl = "https://placehold.co/300x450/23192d/ffffff?text=Anime+1",
                meta = "Anime · 1080p",
                description = "High school anime series available in your catalog."
            ),
            SimpleMedia(
                title = "Forgotten Island",
                posterUrl = "https://placehold.co/300x450/16262e/ffffff?text=Cartoon+1",
                meta = "Cartoon · 2026",
                description = "Animated adventure title in the catalog."
            ),
            SimpleMedia(
                title = "Steps (2026)",
                posterUrl = "https://placehold.co/300x450/1f1b33/ffffff?text=Steps",
                meta = "Cartoon · 2026",
                description = "Featured title in your media collection."
            )
        )

        val openDetails: (SimpleMedia) -> Unit = { item ->
            val intent = Intent(this, DetailsActivity::class.java).apply {
                putExtra("EXTRA_TITLE", item.title)
                putExtra("EXTRA_POSTER", item.posterUrl)
                putExtra("EXTRA_META", item.meta)
                putExtra("EXTRA_DESC", item.description)
                putExtra("EXTRA_STREAM_URL", item.streamUrl)
            }
            startActivity(intent)
        }

        rvContinue.adapter = PosterAdapter(continueItems, openDetails)
        rvCatalog.adapter = PosterAdapter(catalogItems, openDetails)
    }

    private class PosterAdapter(
        private val items: List<SimpleMedia>,
        private val onClick: (SimpleMedia) -> Unit
    ) : RecyclerView.Adapter<PosterAdapter.PosterViewHolder>() {

        class PosterViewHolder(parent: ViewGroup) : RecyclerView.ViewHolder(
            LayoutInflater.from(parent.context)
                .inflate(R.layout.item_media_card, parent, false)
        ) {
            val poster: ImageView = itemView.findViewById(R.id.ivPoster)
            val title: TextView = itemView.findViewById(R.id.tvTitle)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PosterViewHolder {
            return PosterViewHolder(parent)
        }

        override fun onBindViewHolder(holder: PosterViewHolder, position: Int) {
            val item = items[position]
            holder.title.text = item.title
            holder.poster.load(item.posterUrl)
            holder.itemView.setOnClickListener { onClick(item) }
        }

        override fun getItemCount(): Int = items.size
    }
}
