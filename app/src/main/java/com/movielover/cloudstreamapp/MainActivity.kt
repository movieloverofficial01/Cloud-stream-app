package com.movielover.cloudstreamapp

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil.load

data class SimpleMedia(
    val title: String,
    val posterUrl: String
)

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val rvContinue = findViewById<RecyclerView>(R.id.rvContinueWatching)
        val rvCatalog = findViewById<RecyclerView>(R.id.rvCatalog)

        rvContinue.layoutManager =
            LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        rvCatalog.layoutManager =
            LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)

        val continueItems = listOf(
            SimpleMedia("Mirzapur", "https://placehold.co/300x450/1b1b26/ffffff?text=Mirzapur"),
            SimpleMedia("Harry Potter 2", "https://placehold.co/300x450/1b1b26/ffffff?text=HP+2")
        )

        val catalogItems = listOf(
            SimpleMedia("Classroom of the Elite", "https://placehold.co/300x450/23192d/ffffff?text=Anime+1"),
            SimpleMedia("Forgotten Island", "https://placehold.co/300x450/16262e/ffffff?text=Cartoon+1"),
            SimpleMedia("Steps (2026)", "https://placehold.co/300x450/1f1b33/ffffff?text=Steps")
        )

        rvContinue.adapter = PosterAdapter(continueItems) { item ->
            Toast.makeText(this, "Selected: ${item.title}", Toast.LENGTH_SHORT).show()
        }

        rvCatalog.adapter = PosterAdapter(catalogItems) { item ->
            Toast.makeText(this, "Selected: ${item.title}", Toast.LENGTH_SHORT).show()
        }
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
