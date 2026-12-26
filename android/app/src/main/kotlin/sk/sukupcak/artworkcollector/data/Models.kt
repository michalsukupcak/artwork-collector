package sk.sukupcak.artworkcollector.data

import kotlinx.serialization.Serializable

/** The collection file. Its fields are described in claude/architecture.md. */
@Serializable
data class CollectionFile(val settings: Settings = Settings(), val artists: List<ArtistEntry> = emptyList())

@Serializable
data class Settings(val noun: String = "painters")

@Serializable
data class ArtistEntry(val id: String, val artist: ArtistRecord, val works: Map<String, WorkRecord> = emptyMap())

@Serializable
data class ArtistRecord(
    val name: String,
    val sortName: String = "",
    val born: Int? = null,
    val died: Int? = null,
    val nationality: String = "",
    val movements: List<String> = emptyList(),
    val summary: Summary = Summary(),
    val links: List<Link> = emptyList(),
    val cover: String = "",
)

@Serializable
data class Summary(val life: String = "", val style: String = "")

@Serializable
data class Link(val label: String = "", val url: String = "")

@Serializable
data class WorkRecord(
    val title: String,
    val originalTitle: String = "",
    val attribution: String = "by",
    val rank: Int? = null,
    val year: String = "",
    val sortYear: Double? = null,
    val subject: String = "",
    val status: String = "browsing",
    val source: Source = Source(),
    val thumb: Picture? = null,
    val display: Picture? = null,
    val original: Picture? = null,
    val lowRes: Boolean = false,
    val style: String = "",
    val medium: String = "",
    val dimensions: String = "",
    val location: String = "",
)

@Serializable
data class Source(
    val site: String = "",
    val pageUrl: String = "",
    val imageUrl: String = "",
    val licence: String = "",
    val licenceUrl: String = "",
    val credit: String = "",
)

@Serializable
data class Picture(val path: String, val w: Int = 4, val h: Int = 3) {
    val url get() = Place.picture(path)
    val ratio get() = if (w > 0 && h > 0) w.toFloat() / h else 4f / 3
}

enum class Status { Browsing, Gallery, Hidden }

class Artist(val id: String, private val record: ArtistRecord) {
    val name get() = record.name
    val sortName = record.sortName.ifBlank { name.substringAfterLast(' ') }
    val born get() = record.born
    val died get() = record.died
    val nationality get() = record.nationality
    val movements get() = record.movements
    val life get() = record.summary.life
    val style get() = record.summary.style
    val links = record.links.filter { safe(it.url) }
    val coverSlug get() = record.cover
    val years = "${born ?: "?"}–${died ?: "?"}"
    val initials = "${name.first()}${sortName.first()}".uppercase()
}

class Work(val artist: Artist, val slug: String, val record: WorkRecord) {
    val id = "${artist.id}/$slug"
    val title get() = record.title
    val originalTitle = record.originalTitle.takeIf { it.isNotBlank() && it != title }
    val year = record.year.ifBlank { UNKNOWN }
    val sortYear = record.sortYear?.toInt()

    /** The year for the timeline. An undated work may still have a guessed [sortYear], which only places it in lists. */
    val knownYear = sortYear.takeIf { year != UNKNOWN }
    val rank = record.rank ?: Int.MAX_VALUE
    val subject = record.subject.lowercase()
    val attributed = record.attribution == "attributed"
    val status = when (record.status) {
        "gallery" -> Status.Gallery
        "hidden" -> Status.Hidden
        else -> Status.Browsing
    }
    val thumb get() = record.thumb
    val display get() = record.display
    val original get() = record.original

    /** True when only a small picture can be shown: none better was found, or its licence isn't confirmed. */
    val small get() = thumb != null && (record.lowRes || display == null)
    val source get() = record.source
    val pageUrl = source.pageUrl.takeIf(::safe)
    val imageUrl = source.imageUrl.takeIf(::safe)
    val licenceUrl = source.licenceUrl.takeIf(::safe)
}

private fun safe(url: String) = url.startsWith("https://")

const val UNKNOWN = "unknown"

/** "biblical/apocalyptic" becomes "Biblical / apocalyptic". */
fun subjectLabel(subject: String) =
    subject.replaceFirstChar { it.uppercase() }.replace(Regex("\\s*/\\s*"), " / ")
