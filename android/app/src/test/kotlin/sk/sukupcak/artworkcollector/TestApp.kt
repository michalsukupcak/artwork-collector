package sk.sukupcak.artworkcollector

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import sk.sukupcak.artworkcollector.data.Place
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody

/** Answers the app's requests to the site from this repository's own files. */
class TestApp : App() {
    /** Robolectric stops when several pictures are decoded at once. */
    override val decoding = oneByOne

    override val http by lazy {
        OkHttpClient.Builder().addInterceptor { chain ->
            if (offline) throw IOException("offline")
            val url = chain.request().url.toString()
            val path = url.removePrefix(Place.picture(""))
            asked += path
            if (missing.any { it in path }) throw IOException("lost")
            val body = when {
                url == Place.collection -> collection ?: real
                path.startsWith("large/") -> large(path.split("/", limit = 3)[1].toInt(), path.split("/", limit = 3)[2])
                else -> File(root, "site/images/$path").readBytes()
            }
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("OK").body(body.toResponseBody()).build()
        }.build()
    }

    companion object {
        private val oneByOne = Dispatchers.IO.limitedParallelism(1)

        var offline = false

        /** Parts of the paths of pictures that can't be loaded. */
        var missing = emptySet<String>()

        /** Replaces the real collection. */
        var collection: ByteArray? = null

        /** The pictures that were asked for. */
        val asked: MutableSet<String> = ConcurrentHashMap.newKeySet()

        fun reset() { asked.clear(); offline = false; missing = emptySet(); collection = null }

        private val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "collection").isDirectory }

        /** The same file scripts/build.py makes, with some works moved to Gallery and hidden, and some with larger pictures. */
        private val real by lazy {
            fun read(file: File) = Json.parseToJsonElement(file.readText()) as JsonObject
            buildJsonObject {
                put("settings", read(File(root, "collection/settings.json")))
                put("artists", buildJsonArray {
                    for (file in File(root, "collection/artists").listFiles()!!.sorted()) add(buildJsonObject {
                        put("id", JsonPrimitive(file.nameWithoutExtension))
                        for ((key, value) in read(file)) put(key, if (key == "works") changed(file.nameWithoutExtension, value as JsonObject) else value)
                    })
                })
            }.toString().toByteArray()
        }

        private fun changed(artist: String, works: JsonObject): JsonElement {
            if (artist != "john-martin") return works
            return JsonObject(works.mapValues { (slug, value) ->
                val work = value as JsonObject
                when (slug) {
                    in GALLERY -> JsonObject(work + mapOf("status" to JsonPrimitive("gallery"), "medium" to JsonPrimitive("Oil on canvas"), "display" to large(work, 2000), "original" to large(work, 4000)))
                    in HIDDEN -> JsonObject(work - "thumb" + mapOf("status" to JsonPrimitive("hidden")))
                    "the-deluge" -> JsonObject(work + ("display" to large(work, 1600)))
                    else -> work
                }
            })
        }

        private val GALLERY = setOf("the-bard-yale", "pandemonium", "the-plains-of-heaven", "the-great-day-of-his-wrath")
        private val HIDDEN = setOf("an-arcadian-landscape", "hyde-park", "kensington-gardens-1815-16", "landscape-with-a-castle")

        private fun large(work: JsonObject, width: Int): JsonObject {
            val thumb = work["thumb"] as JsonObject
            fun number(key: String) = (thumb[key] as JsonPrimitive).content.toInt()
            return buildJsonObject {
                put("path", JsonPrimitive("large/$width/" + (thumb["path"] as JsonPrimitive).content))
                put("w", JsonPrimitive(width))
                put("h", JsonPrimitive(width * number("h") / number("w")))
            }
        }

        private fun large(width: Int, thumb: String): ByteArray = runBlocking(oneByOne) {
            val bytes = File(root, "site/images/$thumb").readBytes()
            val small = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            val large = Bitmap.createScaledBitmap(small, width, width * small.height / small.width, true)
            ByteArrayOutputStream().also { large.compress(Bitmap.CompressFormat.JPEG, 80, it) }.toByteArray()
        }
    }
}
