package com.movielover.cloudstreamapp

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL

data class ExtensionItem(
    val name: String,
    val language: String,
    val version: Int,
    val sizeKb: Int,
    val description: String,
    var installed: Boolean = false
)

class ExtensionsActivity : AppCompatActivity() {

    private val items = mutableListOf<ExtensionItem>()
    private lateinit var adapter: ExtensionAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_extensions)

        val etRepoUrl = findViewById<EditText>(R.id.etRepoUrl)
        val btnLoadRepo = findViewById<Button>(R.id.btnLoadRepo)
        val rvExtensions = findViewById<RecyclerView>(R.id.rvExtensions)

        rvExtensions.layoutManager = LinearLayoutManager(this)
        adapter = ExtensionAdapter(items) { ext ->
            ext.installed = !ext.installed
            adapter.notifyDataSetChanged()
            val stateText = if (ext.installed) "Installed" else "Removed"
            Toast.makeText(this, "${ext.name}: $stateText", Toast.LENGTH_SHORT).show()
        }
        rvExtensions.adapter = adapter

        // Default sample items so the screen isn't empty on first open
        items.addAll(
            listOf(
                ExtensionItem("SampleMovieProvider", "English", 1, 180, "Sample JSON source provider"),
                ExtensionItem("SampleAnimeSource", "Multi", 2, 240, "Sample anime extension entry")
            )
        )
        adapter.notifyDataSetChanged()

        btnLoadRepo.setOnClickListener {
            val url = etRepoUrl.text.toString().trim()
            if (url.isEmpty()) {
                Toast.makeText(this, "Please enter a repository JSON URL", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            loadFromJsonUrl(url)
        }
    }

    private fun loadFromJsonUrl(url: String) {
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val raw = URL(url).readText()
                    val root = JSONObject(raw)
                    val arr = root.optJSONArray("plugins")
                        ?: root.optJSONArray("extensions")
                        ?: root.optJSONArray("items")

                    val parsed = mutableListOf<ExtensionItem>()
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            parsed.add(
                                ExtensionItem(
                                    name = obj.optString("name", obj.optString("title", "Extension ${i + 1}")),
                                    language = obj.optString("language", obj.optString("lang", "Multi")),
                                    version = obj.optInt("version", 1),
                                    sizeKb = obj.optInt("sizeKb", 100),
                                    description = obj.optString("description", obj.optString("desc", "Custom extension"))
                                )
                            )
                        }
                    }
                    parsed
                }
            }

            result.onSuccess { loaded ->
                items.clear()
                items.addAll(loaded)
                adapter.notifyDataSetChanged()
                Toast.makeText(this@ExtensionsActivity, "Loaded ${loaded.size} extensions", Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                Toast.makeText(this@ExtensionsActivity, "Failed: ${err.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private class ExtensionAdapter(
        private val list: List<ExtensionItem>,
        private val onActionClick: (ExtensionItem) -> Unit
    ) : RecyclerView.Adapter<ExtensionAdapter.ExtViewHolder>() {

        class ExtViewHolder(parent: ViewGroup) : RecyclerView.ViewHolder(
            LayoutInflater.from(parent.context)
                .inflate(R.layout.item_extension_row, parent, false)
        ) {
            val tvName: TextView = itemView.findViewById(R.id.tvExtName)
            val tvMeta: TextView = itemView.findViewById(R.id.tvExtMeta)
            val tvDesc: TextView = itemView.findViewById(R.id.tvExtDesc)
            val btnAction: Button = itemView.findViewById(R.id.btnExtAction)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ExtViewHolder {
            return ExtViewHolder(parent)
        }

        override fun onBindViewHolder(holder: ExtViewHolder, position: Int) {
            val item = list[position]
            holder.tvName.text = item.name
            holder.tvMeta.text = "${item.language} · v${item.version} · ${item.sizeKb} kB"
            holder.tvDesc.text = item.description
            holder.btnAction.text = if (item.installed) "Installed" else "Install"
            holder.btnAction.setOnClickListener { onActionClick(item) }
        }

        override fun getItemCount(): Int = list.size
    }
}
