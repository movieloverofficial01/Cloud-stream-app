package com.movielover.cloudstreamapp

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil.load
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.net.HttpURLConnection
import java.net.URL

data class SimpleMedia(
    val title: String,
    val posterUrl: String,
    val meta: String = "1080p · Stream Ready",
    val description: String = "Watch high-quality streaming media or save for offline viewing.",
    val streamUrl: String = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
    val category: String = "catalog"
)

class MainActivity : AppCompatActivity() {

    private val continueItems = mutableListOf<SimpleMedia>()
    private val catalogItems = mutableListOf<SimpleMedia>()
    private lateinit var continueAdapter: PosterAdapter
    private lateinit var catalogAdapter: PosterAdapter

    // Your Firebase Realtime Database URL
    private val firebaseMoviesUrl =
        "https://movielover-64024-default-rtdb.firebaseio.com/movies.json"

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

        continueAdapter = PosterAdapter(continueItems, openDetails)
        catalogAdapter = PosterAdapter(catalogItems, openDetails)

        rvContinue.adapter = continueAdapter
        rvCatalog.adapter = catalogAdapter

        loadMoviesFromFirebase()
    }

    private fun parseMediaObject(obj: JSONObject): SimpleMedia? {
        val title = obj.optString("title", "").ifBlank {
            obj.optString("name", "")
        }
        if (title.isBlank()) return null

        val poster = obj.optString("poster", "").ifBlank {
            obj.optString("posterUrl", "").ifBlank {
                obj.optString("image", "https://placehold.co/300x450/1b1b26/ffffff?text=Movie")
            }
        }
        val meta = obj.optString("meta", "").ifBlank {
            obj.optString("quality", "1080p · Stream Ready")
        }
        val desc = obj.optString("description", "").ifBlank {
            obj.optString("desc", "Watch high-quality streaming media.")
        }
        val stream = obj.optString("streamUrl", "").ifBlank {
            obj.optString("url", "").ifBlank {
                obj.optString("videoUrl", "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4")
            }
        }
        val category = obj.optString("category", "catalog").lowercase()

        return SimpleMedia(
            title = title,
            posterUrl = poster,
            meta = meta,
            description = desc,
            streamUrl = stream,
            category = category
        )
    }

    private fun loadMoviesFromFirebase() {
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val conn = (URL(firebaseMoviesUrl).openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 15000
                        readTimeout = 15000
                    }
                    val raw = conn.inputStream.bufferedReader().use { it.readText() }
                    val list = mutableListOf<SimpleMedia>()

                    if (raw.isNotBlank() && raw.trim() != "null") {
                        val token = JSONTokener(raw).nextValue()
                        when (token) {
                            is JSONObject -> {
                                val keys = token.keys()
                                while (keys.hasNext()) {
                                    val key = keys.next()
                                    val itemObj = token.optJSONObject(key) ?: continue
                                    parseMediaObject(itemObj)?.let { list.add(it) }
                                }
                            }
                            is JSONArray -> {
                                for (i in 0 until token.length()) {
                                    val itemObj = token.optJSONObject(i) ?: continue
                                    parseMediaObject(itemObj)?.let { list.add(it) }
                                }
                            }
                        }
                    }
                    list
                }
            }

            result.onSuccess { fetched ->
                if (fetched.isEmpty()) {
                    loadFallbackItems()
                    Toast.makeText(
                        this@MainActivity,
                        "No movies found in Firebase /movies",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    continueItems.clear()
                    catalogItems.clear()

                    for (media in fetched) {
                        if (media.category.contains("continue") || media.category.contains("trending")) {
                            continueItems.add(media)
                        } else {
                            catalogItems.add(media)
                        }
                    }

                    // If one section is empty, show all fetched items in catalog so nothing is hidden
                    if (continueItems.isEmpty()) {
                        continueItems.addAll(fetched.take(4))
                    }
                    if (catalogItems.isEmpty()) {
                        catalogItems.addAll(fetched)
                    }

                    continueAdapter.notifyDataSetChanged()
                    catalogAdapter.notifyDataSetChanged()
                }
            }.onFailure { err ->
                loadFallbackItems()
                Toast.makeText(
                    this@MainActivity,
                    "Firebase error: ${err.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun loadFallbackItems() {
        continueItems.clear()
        catalogItems.clear()
        continueItems.add(
            SimpleMedia(
                title = "Sample Movie",
                posterUrl = "https://placehold.co/300x450/1b1b26/ffffff?text=Sample",
                meta = "1080p · Demo",
                description = "Add entries under /movies in Firebase Realtime Database."
            )
        )
        catalogItems.addAll(continueItems)
        continueAdapter.notifyDataSetChanged()
        catalogAdapter.notifyDataSetChanged()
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
