package com.example.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

data class WebSearchResult(
    val title: String,
    val snippet: String,
    val url: String,
    val source: String
)

/**
 * Fetches live public search snippets and source URLs using key-free DuckDuckGo Instant Answer
 * and Wikipedia Search APIs. Never sends user API keys to search endpoints.
 */
class WebSearchService {

    suspend fun search(query: String, maxResults: Int = 5): Result<List<WebSearchResult>> =
        withContext(Dispatchers.IO) {
            val cleanQuery = query.trim()
            if (cleanQuery.isEmpty()) return@withContext Result.success(emptyList())
            val results = mutableListOf<WebSearchResult>()
            val encoded = URLEncoder.encode(cleanQuery, "UTF-8")

            // 1. DuckDuckGo Instant Answer API
            runCatching {
                val req = Request.Builder()
                    .url("https://api.duckduckgo.com/?q=$encoded&format=json&no_html=1&skip_disambig=1")
                    .addHeader("User-Agent", "JARVIS-Android/1.0")
                    .get()
                    .build()
                JarvisHttp.quickClient.newCall(req).execute().use { res ->
                    if (res.isSuccessful) {
                        val json = JSONObject(res.body?.string().orEmpty())
                        val abstractText = json.optString("AbstractText")
                        val abstractUrl = json.optString("AbstractURL")
                        val heading = json.optString("Heading").ifBlank { cleanQuery }
                        if (abstractText.isNotBlank() && abstractUrl.isNotBlank()) {
                            results.add(
                                WebSearchResult(
                                    title = heading,
                                    snippet = abstractText.take(280),
                                    url = abstractUrl,
                                    source = json.optString("AbstractSource").ifBlank { "DuckDuckGo" }
                                )
                            )
                        }
                        val related = json.optJSONArray("RelatedTopics")
                        if (related != null) {
                            for (i in 0 until related.length()) {
                                if (results.size >= maxResults) break
                                val item = related.optJSONObject(i) ?: continue
                                val text = item.optString("Text")
                                val url = item.optString("FirstURL")
                                if (text.isNotBlank() && url.isNotBlank()) {
                                    results.add(
                                        WebSearchResult(
                                            title = text.substringBefore(" - ").take(72),
                                            snippet = text.take(220),
                                            url = url,
                                            source = "DuckDuckGo"
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Wikipedia OpenSearch API for rich factual results
            if (results.size < maxResults) {
                runCatching {
                    val wikiUrl =
                        "https://en.wikipedia.org/w/api.php?action=query&list=search&srsearch=$encoded&utf8=&format=json&srlimit=${maxResults}"
                    val req = Request.Builder()
                        .url(wikiUrl)
                        .addHeader("User-Agent", "JARVIS-Android/1.0")
                        .get()
                        .build()
                    JarvisHttp.quickClient.newCall(req).execute().use { res ->
                        if (res.isSuccessful) {
                            val json = JSONObject(res.body?.string().orEmpty())
                            val searchArr: JSONArray? = json.optJSONObject("query")?.optJSONArray("search")
                            if (searchArr != null) {
                                for (i in 0 until searchArr.length()) {
                                    if (results.size >= maxResults) break
                                    val entry = searchArr.optJSONObject(i) ?: continue
                                    val title = entry.optString("title")
                                    val rawSnippet = entry.optString("snippet")
                                        .replace(Regex("<[^>]*>"), "")
                                        .replace("&quot;", "\"")
                                        .replace("&amp;", "&")
                                        .replace("&#039;", "'")
                                    val pageUrl =
                                        "https://en.wikipedia.org/wiki/${URLEncoder.encode(title.replace(' ', '_'), "UTF-8")}"
                                    if (results.none { it.url == pageUrl }) {
                                        results.add(
                                            WebSearchResult(
                                                title = title,
                                                snippet = rawSnippet.take(240),
                                                url = pageUrl,
                                                source = "Wikipedia"
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Result.success(results.take(maxResults))
        }
}
