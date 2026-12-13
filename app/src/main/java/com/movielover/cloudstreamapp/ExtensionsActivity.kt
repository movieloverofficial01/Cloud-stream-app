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
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.net.HttpURLConnection
import java.net.URL

data class ExtensionItem(
    val name: String,
    val language: String,
    val version: Int,
    val sizeKb: Int,
    val description: String,
    val pluginUrl: String = "",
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
            val nextState = !ext.installed
            ext.installed = nextState
            ExtensionStorage.setInstalled(this, ext.name, nextState)
            adapter.notifyDataSetChanged()
            val stateText = if (nextState) "Installed" else "Removed"
            Toast.makeText(this, "${ext.name}: $stateText", Toast.LENGTH_SHORT).show()
        }
        rvExtensions.adapter = adapter

        items.addAll(
            listOf(
                ExtensionItem(
                    name = "SampleMovieProvider",
                    language = "English",
                    version = 1,
                    sizeKb = 180,
                    description = "Sample JSON source provider",
                    installed = ExtensionStorage.isInstalled(this, "SampleMovieProvider")
                ),
                ExtensionItem(
                    name = "SampleAnimeSource",
                    language = "Multi",
                    version = 2,
                    sizeKb = 240,
                    description = "Sample anime extension entry",
                    installed = ExtensionStorage.isInstalled(this, "SampleAnimeSource")
                )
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

    private fun fetchText(targetUrl: String): String {
        val connection = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 15000
            setRequestProperty("User-Agent", "CloudStreamApp/1.0")
        }
        return connection.inputStream.bufferedReader().use { it.readText() }
    }

    private fun parsePluginArray(arr: JSONArray, parsed: MutableList<ExtensionItem>) {
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val rawName = obj.optString("name", "").ifBlank {
                obj.optString("title", "Extension ${i + 1}")
            }
            val rawLang = obj.optString("language", "").ifBlank {
                obj.optString("lang", "Multi")
            }
            val version = obj.optInt("version", 1)
            val sizeKb = obj.optInt("fileSize", obj.optInt("sizeKb", 100))
            val desc = obj.optString("description", "").ifBlank {
                obj.optString("desc", "Repository plugin")
            }
            val pluginUrl = obj.optString("url", obj.optString("downloadUrl", ""))

            val streamsObj = ExtensionStorage.parseStreamsArrayIfPresent(obj)
            ExtensionStorage.saveExtensionStreams(this, rawName, streamsObj)

            parsed.add(
                ExtensionItem(
                    name = rawName,
                    language = rawLang,
                    version = version,
                    sizeKb = sizeKb,
                    description = desc,
                    pluginUrl = pluginUrl,
                    installed = ExtensionStorage.isInstalled(this, rawName)
                )
            )
        }
    }

    private fun loadFromJsonUrl(url: String) {
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val raw = fetchText(url)
                    val parsed = mutableListOf<ExtensionItem>()
                    val token = JSONTokener(raw).nextValue()

                    when (token) {
                        is JSONArray -> {
                            parsePluginArray(token, parsed)
                        }
                        is JSONObject -> {
                            val directArray = token.optJSONArray("plugins")
                                ?: token.optJSONArray("extensions")
                                ?: token.optJSONArray("items")

                            if (directArray != null) {
                                parsePluginArray(directArray, parsed)
                            }

                            val pluginLists = token.optJSONArray("pluginLists")
                            if (pluginLists != null) {
                                for (idx in 0 until pluginLists.length()) {
                                    val listUrl = pluginLists.optString(idx, "").trim()
                                    if (listUrl.isNotEmpty()) {
                                        runCatching {
                                            val listRaw = fetchText(listUrl)
                                            val listToken = JSONTokener(listRaw).nextValue()
                                            if (listToken is JSONArray) {
                                                parsePluginArray(listToken, parsed)
                                            } else if (listToken is JSONObject) {
                                                val nested = listToken.optJSONArray("plugins")
                                                    ?: listToken.optJSONArray("extensions")
                                                    ?: listToken.optJSONArray("items")
                                                if (nested != null) {
                                                    parsePluginArray(nested, parsed)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    parsed
                }
            }

            result.onSuccess { loaded ->
                items.clear()
                items.addAll(loaded)
                adapter.notifyDataSetChanged()
                Toast.makeText(
                    this@ExtensionsActivity,
                    "Loaded ${loaded.size} extensions",
                    Toast.LENGTH_SHORT
                ).show()
            }.onFailure { err ->
                Toast.makeText(
                    this@ExtensionsActivity,
                    "Failed: ${err.message}",
                    Toast.LENGTH_SHORT
                ).show()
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
