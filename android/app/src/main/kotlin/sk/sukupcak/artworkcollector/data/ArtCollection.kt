package sk.sukupcak.artworkcollector.data

import java.text.Normalizer

enum class ArtistOrder { Born, Surname, Movement, Nationality }

enum class WorkOrder { Year, Title, Artist }

enum class RequestKind(val firstLine: String) {
    Gallery("Artwork Collector: move to Gallery (follow claude/procedures/add-artwork-to-gallery.md)"),
    Hide("Artwork Collector: hide (follow claude/procedures/hide-artwork.md)"),
}

/** [title] is null for a list without groups, and empty for artists whose movement or nationality is unknown. */
data class ArtistGroup(val title: String?, val artists: List<Artist>)

/** Everything the screens ask about the collection. No Android code, so it can be tested directly. */
class ArtCollection(file: CollectionFile) {
    val noun = file.settings.noun
    val artists: List<Artist>
    val gallery: List<Work>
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
        gallery = works.values.filter { it.status == Status.Gallery }
    }

    val thumbUrls get() = works.values.mapNotNull { it.thumb?.url }

    fun artist(id: String) = artists.find { it.id == id }
    fun work(id: String) = works[id]
    fun visible(artist: String) = byArtist[artist].orEmpty().filter { it.status != Status.Hidden }
    fun works(artist: String, status: Status) = when (status) {
        Status.Browsing -> visible(artist) // Gallery works stay in Browsing, with a badge
        else -> byArtist[artist].orEmpty().filter { it.status == status }
    }

    fun cover(artist: Artist): Work? {
        val shown = visible(artist.id).filter { it.thumb != null }
        return shown.find { it.slug == artist.coverSlug } ?: shown.minByOrNull { it.rank }
    }

    /** First birth and last death. */
    val span: IntRange
        get() {
            val born = artists.mapNotNull { it.born }
            val died = artists.mapNotNull { it.died }
            return if (born.isEmpty()) 1700..1900 else born.min()..(born + died).max()
        }

    fun grouped(order: ArtistOrder): List<ArtistGroup> = when (order) {
        ArtistOrder.Born -> listOf(ArtistGroup(null, artists))
        ArtistOrder.Surname -> listOf(ArtistGroup(null, artists.sortedBy { fold(it.sortName) }))
        ArtistOrder.Movement -> groups { it.movements.ifEmpty { listOf("") } }
        ArtistOrder.Nationality -> groups { listOf(it.nationality) }
    }

    private fun groups(keys: (Artist) -> List<String>) = artists
        .flatMap { a -> keys(a).map { it to a } }
        .groupBy({ it.first }, { it.second })
        .toSortedMap(compareBy({ it.isEmpty() }, { it }))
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

    /** The artist's works by decade, oldest first, with the undated ones last under null. */
    fun decades(artist: String): List<Pair<Int?, List<Work>>> {
        val (dated, undated) = visible(artist).partition { it.knownYear != null }
        return dated.sortedWith(compareBy({ it.knownYear }, { it.rank })).groupBy { Math.floorDiv(it.knownYear!!, 10) * 10 }.toList() +
            listOf(null to undated.sortedBy { it.rank }).filter { it.second.isNotEmpty() }
    }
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

/** The request the owner pastes into a chat with Claude. The procedures rely on this format. */
fun requestText(kind: RequestKind, works: Collection<Work>) =
    kind.firstLine + "\n" + works.joinToString("\n") { "- ${it.id} | ${it.title} (${it.year})" }
