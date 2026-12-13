package com.movielover.cloudstreamapp

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class ResolvedStream(
    val streamUrl: String,
    val sourceName: String,
    val qualityLabel: String
)

object ExtensionStorage {
    private const val PREFS_NAME = "cloudstream_ext_prefs"
    private const val KEY_INSTALLED = "installed_extensions"
    private const val KEY_SOURCE_MAP = "extension_source_map"

    fun getInstalledNames(context: Context): Set<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getStringSet(KEY_INSTALLED, emptySet())?.toSet() ?: emptySet()
    }

    fun setInstalled(context: Context, name: String, installed: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = prefs.getStringSet(KEY_INSTALLED, emptySet())?.toMutableSet() ?: mutableSetOf()
        if (installed) {
            current.add(name)
        } else {
            current.remove(name)
        }
        prefs.edit().putStringSet(KEY_INSTALLED, current).apply()
    }

    fun isInstalled(context: Context, name: String): Boolean {
        return getInstalledNames(context).contains(name)
    }

    /**
     * Saves optional stream mappings per extension from loaded repository JSON:
     * Example in JSON plugin object:
     * "streams": { "Thor": "https://.../thor.mp4", "default": "https://.../fallback.mp4" }
     */
    fun saveExtensionStreams(context: Context, extName: String, streamsObj: JSONObject?) {
        if (streamsObj == null || streamsObj.length() == 0) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rootJson = runCatching {
            JSONObject(prefs.getString(KEY_SOURCE_MAP, "{}") ?: "{}")
        }.getOrElse { JSONObject() }

        rootJson.put(extName, streamsObj)
        prefs.edit().putString(KEY_SOURCE_MAP, rootJson.toString()).apply()
    }

    fun resolveStreamForTitle(
        context: Context,
        title: String,
        fallbackUrl: String
    ): ResolvedStream {
        val installed = getInstalledNames(context).toList()
        if (installed.isEmpty()) {
            return ResolvedStream(
                streamUrl = fallbackUrl,
                sourceName = "Default Stream",
                qualityLabel = "1080p"
            )
        }

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rootJson = runCatching {
            JSONObject(prefs.getString(KEY_SOURCE_MAP, "{}") ?: "{}")
        }.getOrElse { JSONObject() }

        val cleanTitle = title.trim().lowercase()

        for (extName in installed) {
            val extStreams = rootJson.optJSONObject(extName)
            if (extStreams != null) {
                // 1. Exact or partial match on movie title
                val keys = extStreams.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val cleanKey = k.trim().lowercase()
                    if (cleanKey != "default" && (cleanTitle.contains(cleanKey) || cleanKey.contains(cleanTitle))) {
                        val url = extStreams.optString(k, "").trim()
                        if (url.isNotEmpty()) {
                            return ResolvedStream(
                                streamUrl = url,
                                sourceName = extName,
                                qualityLabel = "1080p · Auto Matched"
                            )
                        }
                    }
                }
                // 2. Extension default stream if title-specific match isn't found
                val defaultUrl = extStreams.optString("default", "").trim()
                if (defaultUrl.isNotEmpty()) {
                    return ResolvedStream(
                        streamUrl = defaultUrl,
                        sourceName = extName,
                        qualityLabel = "1080p · Extension Source"
                    )
                }
            }
        }

        // Fallback when extension is installed without custom stream map entry
        return ResolvedStream(
            streamUrl = fallbackUrl,
            sourceName = installed.first(),
            qualityLabel = "1080p · ${installed.first()}"
        )
    }

    fun parseStreamsArrayIfPresent(obj: JSONObject): JSONObject? {
        val streamsObj = obj.optJSONObject("streams")
        if (streamsObj != null) return streamsObj

        val streamsArr: JSONArray? = obj.optJSONArray("streams")
        if (streamsArr != null) {
            val converted = JSONObject()
            for (i in 0 until streamsArr.length()) {
                val item = streamsArr.optJSONObject(i) ?: continue
                val key = item.optString("title", item.optString("name", "default"))
                val url = item.optString("url", item.optString("streamUrl", ""))
                if (url.isNotBlank()) {
                    converted.put(key, url)
                }
            }
            if (converted.length() > 0) return converted
        }
        return null
    }
}
