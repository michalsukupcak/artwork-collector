package sk.sukupcak.artworkcollector.data

import java.net.URLEncoder

/** Where the collection and its pictures are read from. The layout is described in claude/architecture.md. */
object Place {
    /** The Firebase bucket. Until it exists, everything comes from the website. */
    private const val BUCKET = ""
    private const val SITE = "https://michalsukupcak.github.io/artwork-collector/"

    val collection = if (BUCKET.isEmpty()) SITE + "data/collection.json" else file("v1/collection.json")
    fun picture(path: String) = if (BUCKET.isEmpty()) SITE + "images/" + path else file(path)

    private fun file(path: String) =
        "https://firebasestorage.googleapis.com/v0/b/$BUCKET/o/${URLEncoder.encode(path, "UTF-8").replace("+", "%20")}?alt=media"
}
