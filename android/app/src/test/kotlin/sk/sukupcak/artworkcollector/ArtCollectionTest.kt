package sk.sukupcak.artworkcollector

import sk.sukupcak.artworkcollector.data.ArtistOrder
import sk.sukupcak.artworkcollector.data.CollectionRepository
import sk.sukupcak.artworkcollector.data.RequestKind
import sk.sukupcak.artworkcollector.data.Status
import sk.sukupcak.artworkcollector.data.WorkOrder
import sk.sukupcak.artworkcollector.data.requestText
import sk.sukupcak.artworkcollector.data.sorted
import sk.sukupcak.artworkcollector.data.subjectLabel
import sk.sukupcak.artworkcollector.data.yearRuns
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ArtCollectionTest {
    private val collection = CollectionRepository.parse(
        """{"settings":{"noun":"painters","new":1},"artists":[
          {"id":"k","artist":{"name":"Julius Klever","sortName":"Klever","born":1850,"died":1924,"nationality":"Russian","movements":["Realism","Romanticism"],"cover":"gone",
            "links":[{"label":"ok","url":"https://a.org"},{"label":"bad","url":"javascript:1"}]},
           "works":{"b":{"title":"The Winter","originalTitle":"Зима","year":1880,"sortYear":1880,"rank":2,"status":"browsing","subject":"winter","thumb":{"path":"k/b/thumb.webp","w":500,"h":250},"display":{"path":"k/b/display.webp"}},
                    "h":{"title":"Hidden one","year":"1890","sortYear":1890,"rank":1,"status":"hidden"},
                    "u":{"title":"Älteste","year":"unknown","sortYear":1899,"rank":3,"status":"gallery","thumb":{"path":"k/u/thumb.webp","w":1,"h":1}}}},
          {"id":"m","artist":{"name":"John Martin","sortName":"Martin","born":1789,"died":1854,"nationality":"English","movements":["Romanticism"]},"works":{}}]}""",
    )

    @Test fun artistsAreOrderedAndGrouped() {
        assertEquals(listOf("m", "k"), collection.artists.map { it.id })
        assertEquals(1789..1924, collection.span)
        assertEquals(listOf("k", "m"), collection.grouped(ArtistOrder.Surname).single().artists.map { it.id })
        assertEquals(listOf("Realism" to 1, "Romanticism" to 2), collection.grouped(ArtistOrder.Movement).map { it.title to it.artists.size })
    }

    @Test fun hiddenWorksStayOutOfSight() {
        assertEquals(listOf("b", "u"), collection.works("k", Status.Browsing).map { it.slug })
        assertEquals(listOf("h"), collection.works("k", Status.Hidden).map { it.slug })
        assertEquals(emptyList<Any>(), collection.searchWorks("hidden"))
        assertEquals("b", collection.cover(collection.artist("k")!!)!!.slug)
        assertNull(collection.cover(collection.artist("m")!!))
    }

    @Test fun searchIgnoresAccentsAndReadsOriginalTitles() {
        assertEquals(listOf("u"), collection.searchWorks("altes").map { it.slug })
        assertEquals(listOf("b"), collection.searchWorks("зима").map { it.slug })
        assertEquals(listOf("m"), collection.searchArtists("MARTIN").map { it.id })
    }

    @Test fun worksSortByYearOrTitle() {
        val works = collection.visible("k")
        assertEquals(listOf("b", "u"), works.sorted(WorkOrder.Year).map { it.slug })
        assertEquals(listOf("u", "b"), works.sorted(WorkOrder.Title).map { it.slug })
    }

    @Test fun onlyHttpsLinksAreKept() = assertEquals(listOf("ok"), collection.artist("k")!!.links.map { it.label })

    @Test fun requestHasTheFormatTheProceduresExpect() = assertEquals(
        "Artwork Collector: hide (follow claude/procedures/hide-artwork.md)\n- k/b | The Winter (1880)",
        requestText(RequestKind.Hide, listOf(collection.work("k/b")!!)),
    )

    @Test fun undatedWorksComeLastOnTheTimeline() =
        assertEquals(listOf(1880 to listOf("b"), null to listOf("u")), collection.decades("k").map { (decade, works) -> decade to works.map { it.slug } })

    @Test fun aWorkWithoutALargerPictureIsMarkedAsSmall() {
        assertEquals(false, collection.work("k/b")!!.small)
        assertEquals(true, collection.work("k/u")!!.small)
        assertEquals(false, collection.work("k/h")!!.small)
    }

    @Test fun timelineHelpers() {
        assertEquals(listOf(1812..1813, 1816..1816), yearRuns(listOf(1816, 1812, 1813, 1812)))
        assertEquals("Biblical / apocalyptic", subjectLabel("biblical/apocalyptic"))
    }
}
