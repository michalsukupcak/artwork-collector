package io.github.michalsukupcak.artworkcollector.data

import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request

/** Reads the collection from the site and keeps the last good copy for offline use. */
class CollectionRepository(private val dir: File, private val http: OkHttpClient, private val url: String = SITE + "data/collection.json") {
    private val copy get() = File(dir, "collection.json")
    private val tag get() = File(dir, "collection.etag")

    suspend fun saved(): ArtCollection? = withContext(Dispatchers.IO) {
        // A copy from an older app version may no longer be readable; the next fetch replaces it.
        runCatching { parse(copy.readText()) }.getOrNull()
    }

    /** The newest collection, or null if the saved copy is already the newest. */
    @Throws(IOException::class)
    suspend fun fetch(haveSaved: Boolean): ArtCollection? = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(url).apply {
            if (haveSaved && tag.exists()) header("If-None-Match", tag.readText())
        }.build()
        http.newCall(request).execute().use { response ->
            if (response.code == 304) return@withContext null
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            val text = response.body.string()
            val collection = try {
                parse(text)
            } catch (e: IllegalArgumentException) {
                throw IOException("The collection can't be read", e)
            }
            tag.delete()
            val part = File(dir, "collection.part").apply { writeText(text) }
            if (part.renameTo(copy)) response.header("ETag")?.let { tag.writeText(it) }
            collection
        }
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true }
        fun parse(text: String) = ArtCollection(json.decodeFromString<CollectionFile>(text))
    }
}
