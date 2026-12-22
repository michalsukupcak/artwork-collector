package io.github.michalsukupcak.artworkcollector.data

import java.text.Normalizer

enum class ArtistOrder(val label: String) {
    Born("Birth year"), Surname("Surname"), Movement("Movement"), Nationality("Nationality")
}

enum class WorkOrder(val label: String) {
    Year("Year, oldest first"), Title("Title, A to Z"), Artist("Artist")
}

enum class RequestKind(val label: String, val firstLine: String) {
    Gallery("Move to Gallery", "Artwork Collector: move to Gallery (follow claude/procedures/add-artwork-to-gallery.md)"),
    Hide("Hide", "Artwork Collector: hide (follow claude/procedures/hide-artwork.md)"),
}

data class ArtistGroup(val title: String?, val artists: List<Artist>)

/** Everything the screens ask about the collection. No Android code, so it can be tested directly. */
class ArtCollection(file: CollectionFile) {
    val noun = file.settings.noun
    val artists: List<Artist>
    private val byArtist: Map<String, List<Work>>
    private val works: Map<String, Work>

    init {
        val entries = file.artists.map { e ->
            val artist = Artist(e.id, e.artist)
            artist to e.works.map { (slug, record) -> Work(artist, slug, record) }
        }
        artists = entries.map { it.first }.sortedWith(byBirth)
        byArtist = entries.associate { it.first.id to it.second }
        works = entries.flatMap { it.second }.associateBy { it.id }
    }

    val thumbUrls get() = works.values.mapNotNull { it.thumb?.url }

    fun artist(id: String) = artists.find { it.id == id }
    fun work(id: String) = works[id]
    fun visible(artist: String) = byArtist[artist].orEmpty().filter { it.status != Status.Hidden }
    fun works(artist: String, status: Status) = when (status) {
        Status.Browsing -> visible(artist) // Gallery works stay in Browsing, with a badge
        else -> byArtist[artist].orEmpty().filter { it.status == status }
    }
    val gallery get() = works.values.filter { it.status == Status.Gallery }

    fun cover(artist: Artist): Work? {
        val shown = visible(artist.id).filter { it.thumb != null }
        return shown.find { it.slug == artist.coverSlug } ?: shown.minByOrNull { it.rank }
    }

    /** First birth and last death. */
    val span: IntRange
        get() {
            val born = artists.mapNotNull { it.born }
            val died = artists.mapNotNull { it.died }
            return if (born.isEmpty()) 1775..1966 else born.min()..(born + died).max()
        }

    fun grouped(order: ArtistOrder): List<ArtistGroup> = when (order) {
        ArtistOrder.Born -> listOf(ArtistGroup(null, artists))
        ArtistOrder.Surname -> listOf(ArtistGroup(null, artists.sortedBy { fold(it.sortName) }))
        ArtistOrder.Movement -> groups { it.movements.ifEmpty { listOf("Unknown movement") } }
        ArtistOrder.Nationality -> groups { listOf(it.nationality.ifBlank { "Unknown nationality" }) }
    }

    private fun groups(keys: (Artist) -> List<String>) = artists
        .flatMap { a -> keys(a).map { it to a } }
        .groupBy({ it.first }, { it.second })
        .toSortedMap()
        .map { (title, list) -> ArtistGroup(title, list) }

    fun searchArtists(query: String): List<Artist> {
        val q = fold(query.trim())
        return if (q.isEmpty()) emptyList() else artists.filter { q in fold(it.name + " " + it.sortName) }
    }

    fun searchWorks(query: String): List<Work> {
        val q = fold(query.trim())
        if (q.isEmpty()) return emptyList()
        return works.values
            .filter { it.status != Status.Hidden && q in fold(it.title + " " + it.originalTitle.orEmpty()) }
            .sorted(WorkOrder.Artist)
    }

    /** Works with a year, in the order the artist's timeline steps through them. */
    fun dated(artist: String) =
        visible(artist).filter { it.sortYear != null }.sortedWith(compareBy({ it.sortYear }, { it.rank }))
}

private val byBirth = compareBy<Artist>({ it.born ?: 9999 }, { it.name })

fun fold(s: String) =
    Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase()

private fun titleKey(w: Work) = fold(w.title).replace(Regex("^(the|a|an)\\s+"), "")

fun Collection<Work>.sorted(order: WorkOrder): List<Work> {
    val year = compareBy<Work>({ it.sortYear ?: 9999 }, ::titleKey)
    return sortedWith(
        when (order) {
            WorkOrder.Year -> year
            WorkOrder.Title -> compareBy(::titleKey)
            WorkOrder.Artist -> compareBy<Work> { it.artist.born ?: 0 }.then(compareBy { it.artist.id }).then(year)
        },
    )
}

/** Neighbouring years joined: 1812, 1813, 1816 becomes 1812..1813 and 1816..1816. */
fun yearRuns(years: Collection<Int>): List<IntRange> =
    years.distinct().sorted().fold(emptyList()) { runs, y ->
        val last = runs.lastOrNull()
        if (last != null && y == last.last + 1) runs.dropLast(1) + listOf(last.first..y) else runs + listOf(y..y)
    }

/** Gives each position the first lane where it is at least [gap] after the one before it. Positions must be in order. */
fun lanes(positions: List<Float>, gap: Float): List<Int> {
    val ends = mutableListOf<Float>()
    return positions.map { p ->
        val lane = ends.indexOfFirst { p - it >= gap }
        if (lane >= 0) lane.also { ends[it] = p } else ends.size.also { ends += p }
    }
}

/** The request the owner pastes into a chat with Claude. The procedures rely on this format. */
fun requestText(kind: RequestKind, works: Collection<Work>) =
    kind.firstLine + "\n" + works.joinToString("\n") { "- ${it.id} | ${it.title} (${it.year})" }
