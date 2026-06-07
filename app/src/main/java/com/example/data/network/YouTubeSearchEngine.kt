package com.example.data.network

import android.util.Log
import com.example.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import com.example.BuildConfig

object YouTubeSearchEngine {
    private const val TAG = "YouTubeSearchEngine"

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    // Preseeded songs returned on empty state or network failures
    val PRESEEDED_SONGS = listOf(
        Song("2Vv-BfVoq4g", "Perfect", "Ed Sheeran", "https://img.youtube.com/vi/2Vv-BfVoq4g/hqdefault.jpg", "4:40"),
        Song("yKNxeF4KMsY", "Yellow", "Coldplay", "https://img.youtube.com/vi/yKNxeF4KMsY/hqdefault.jpg", "4:29"),
        Song("gSp8g7mreYc", "Hati-Hati di Jalan", "Tulus", "https://img.youtube.com/vi/gSp8g7mreYc/hqdefault.jpg", "4:02"),
        Song("Z23byP-6XmY", "Tutur Batin", "Yura Yunita", "https://img.youtube.com/vi/Z23byP-6XmY/hqdefault.jpg", "3:55"),
        Song("4xDzrJKXOOY", "Synthwave Radio / Chillwave", "Lofi Girl Synthwave", "https://img.youtube.com/vi/4xDzrJKXOOY/hqdefault.jpg", "2:50:00"),
        Song("UDVtMYqUA_A", "Interstellar Main Theme Soundtrack", "Hans Zimmer", "https://img.youtube.com/vi/UDVtMYqUA_A/hqdefault.jpg", "4:56"),
        Song("jfKfPfyJRdk", "Lofi Hip Hop Radio - Beats to Study/Relax", "Lofi Girl", "https://img.youtube.com/vi/jfKfPfyJRdk/hqdefault.jpg", "Live"),
        Song("U3ASj1L6_sY", "Easy On Me", "Adele", "https://img.youtube.com/vi/U3ASj1L6_sY/hqdefault.jpg", "3:44")
    )

    suspend fun search(query: String): List<Song> = withContext(Dispatchers.IO) {
        if (query.trim().isEmpty()) {
            return@withContext PRESEEDED_SONGS
        }

        try {
            Log.d(TAG, "Attempting Live Scraping Search for: $query")
            val scraped = scrapeYouTube(query)
            if (scraped.isNotEmpty()) {
                Log.d(TAG, "Scraped ${scraped.size} songs successfully")
                return@withContext scraped
            }
        } catch (e: Exception) {
            Log.e(TAG, "Scraping failed: ${e.message}", e)
        }

        // Fallback to Gemini AI Search if scraping yielded empty result / exception
        try {
            Log.d(TAG, "Attempting Fallback Gemini Search for: $query")
            val geminiResults = searchWithGemini(query)
            if (geminiResults.isNotEmpty()) {
                Log.d(TAG, "Gemini returned ${geminiResults.size} search results")
                return@withContext geminiResults
            }
        } catch (e: Exception) {
            Log.e(TAG, "Gemini Search failed: ${e.message}", e)
        }

        // Ultimate Local Fallback
        Log.e(TAG, "All search methods failed. Serving preseeded list filtered by query.")
        return@withContext PRESEEDED_SONGS.filter { 
            it.title.contains(query, ignoreCase = true) || it.channel.contains(query, ignoreCase = true)
        }.ifEmpty { PRESEEDED_SONGS }
    }

    private fun scrapeYouTube(query: String): List<Song> {
        val encodedQuery = URLEncoder.encode(query, "UTF-8")
        // Filter for videos (sp=EgIQAQ%253D%253D) helps prevent playlists or channels in search
        val url = "https://www.youtube.com/results?search_query=$encodedQuery&sp=EgIQAQ%253D%253D"
        
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/115.0.0.0 Safari/537.36")
            .header("Accept-Language", "en-US,en;q=0.9")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return emptyList()
            val html = response.body?.string() ?: return emptyList()

            val startTag = "var ytInitialData = "
            val startIndex = html.indexOf(startTag)
            if (startIndex == -1) return emptyList()

            val jsonStart = startIndex + startTag.length
            val endTag = "};"
            val endIndex = html.indexOf(endTag, jsonStart)
            if (endIndex == -1) return emptyList()

            // Extract the ytInitialData JSON contents
            val jsonStr = html.substring(jsonStart, endIndex + 1)
            
            // Fast, ultra-robust Split and RegExp Parsing to bypass full structural JSON mapping
            val blocks = jsonStr.split("\"videoRenderer\":{")
            if (blocks.size <= 1) return emptyList()

            val songs = mutableListOf<Song>()
            for (i in 1 until blocks.size) {
                val block = blocks[i]

                val videoId = extractValue(block, "\"videoId\":\"", "\"") ?: continue
                if (videoId.length != 11) continue

                var title = extractValue(block, "\"title\":{\"runs\":[{\"text\":\"", "\"")
                if (title == null) {
                    title = extractValue(block, "\"title\":{\"simpleText\":\"", "\"")
                }
                if (title == null) {
                    title = extractValue(block, "\"text\":\"", "\"")
                }
                title = title?.decodeJsonUnicode() ?: "Unknown Track"

                var channel = extractValue(block, "\"longBylineText\":{\"runs\":[{\"text\":\"", "\"")
                if (channel == null) {
                    channel = extractValue(block, "\"ownerText\":{\"runs\":[{\"text\":\"", "\"")
                }
                channel = channel?.decodeJsonUnicode() ?: "Unknown Artist"

                val duration = extractValue(block, "\"lengthText\":{\"simpleText\":\"", "\"") ?: "3:40"
                val thumbnailUrl = "https://img.youtube.com/vi/$videoId/hqdefault.jpg"

                songs.add(
                    Song(
                        id = videoId,
                        title = title,
                        channel = channel,
                        thumbnailUrl = thumbnailUrl,
                        duration = duration
                    )
                )

                if (songs.size >= 12) break
            }
            return songs
        }
    }

    private fun extractValue(text: String, prefix: String, suffix: String): String? {
        val start = text.indexOf(prefix)
        if (start == -1) return null
        val begin = start + prefix.length
        val end = text.indexOf(suffix, begin)
        if (end == -1) return null
        return text.substring(begin, end)
    }

    private fun String.decodeJsonUnicode(): String {
        var result = this
        result = result.replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("\\\"", "\"")

        val regex = "\\\\u([0-9a-fA-F]{4})".toRegex()
        return regex.replace(result) { matchResult ->
            val hexValue = matchResult.groupValues[1]
            try {
                val charVal = hexValue.toInt(16).toChar()
                charVal.toString()
            } catch (e: Exception) {
                matchResult.value
            }
        }
    }

    private fun searchWithGemini(query: String): List<Song> {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.w(TAG, "Gemini API key is not set. Skipping Gemini fallback.")
            return emptyList()
        }

        val prompt = """
            Search for 8 highly popular YouTube music videos matching the user query: "$query".
            You MUST return a JSON array containing up to 8 songs. Each song must have the fields:
            - "id": A valid, real YouTube video ID that matches this exact song (extremely important so playing actually works, e.g. for "Perfect Ed Sheeran", use "2Vv-BfVoq4g").
            - "title": Title of the song.
            - "channel": Channel name or artist.
            - "duration": Duration string (e.g., "4:15").
            - "thumbnailUrl": "https://img.youtube.com/vi/{id}/hqdefault.jpg"

            Format: STRICT JSON list only. No markdown formatting. No ```json.
        """.trimIndent()

        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey"
        val mediaType = "application/json".toMediaType()

        val jsonRequest = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", prompt)
                        })
                    })
                })
            })
            put("generationConfig", JSONObject().apply {
                put("responseMimeType", "application/json")
            })
        }

        val body = jsonRequest.toString().toRequestBody(mediaType)
        val request = Request.Builder()
            .url(url)
            .post(body)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                Log.e(TAG, "Gemini Request failed: ${response.code} / ${response.message}")
                return emptyList()
            }

            val respStr = response.body?.string() ?: return emptyList()
            val jsonResp = JSONObject(respStr)
            val candidates = jsonResp.optJSONArray("candidates") ?: return emptyList()
            if (candidates.length() == 0) return emptyList()
            
            val content = candidates.getJSONObject(0).optJSONObject("content") ?: return emptyList()
            val parts = content.optJSONArray("parts") ?: return emptyList()
            if (parts.length() == 0) return emptyList()

            var textResult = parts.getJSONObject(0).optString("text") ?: return emptyList()
            textResult = textResult.trim()
            if (textResult.startsWith("```json")) {
                textResult = textResult.substringAfter("```json").substringBeforeLast("```").trim()
            } else if (textResult.startsWith("```")) {
                textResult = textResult.substringAfter("```").substringBeforeLast("```").trim()
            }

            val songsArray = JSONArray(textResult)
            val songsList = mutableListOf<Song>()
            for (i in 0 until songsArray.length()) {
                val obj = songsArray.getJSONObject(i)
                val id = obj.optString("id")
                val title = obj.optString("title")
                val channel = obj.optString("channel")
                val duration = obj.optString("duration", "3:30")
                if (id.length == 11) {
                    songsList.add(Song(id = id, title = title, channel = channel, thumbnailUrl = "https://img.youtube.com/vi/$id/hqdefault.jpg", duration = duration))
                }
            }
            return songsList
        }
    }
}
