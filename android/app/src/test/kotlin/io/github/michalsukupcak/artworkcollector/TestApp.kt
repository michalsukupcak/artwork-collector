package io.github.michalsukupcak.artworkcollector

import io.github.michalsukupcak.artworkcollector.data.SITE
import java.io.File
import java.io.IOException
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
    override val http by lazy {
        OkHttpClient.Builder().addInterceptor { chain ->
            if (offline) throw IOException("offline")
            val path = chain.request().url.toString().removePrefix(SITE)
            val body = if (path == "data/collection.json") collection else File(root, "site/$path").readBytes()
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("OK").body(body.toResponseBody()).build()
        }.build()
    }

    companion object {
        var offline = false
        private val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "collection").isDirectory }

        /** The same file scripts/build.py makes, with two works moved to Gallery and one hidden so those pages have content. */
        private val collection by lazy {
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
            return JsonObject(works.entries.withIndex().associate { (i, entry) ->
                val work = entry.value as JsonObject
                entry.key to when (i) {
                    0, 2 -> JsonObject(work + mapOf("status" to JsonPrimitive("gallery"), "medium" to JsonPrimitive("Oil on canvas")))
                    5 -> JsonObject(work - "thumb" + mapOf("status" to JsonPrimitive("hidden")))
                    else -> work
                }
            })
        }
    }
}
