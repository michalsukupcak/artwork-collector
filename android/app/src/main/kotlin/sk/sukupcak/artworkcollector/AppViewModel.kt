package sk.sukupcak.artworkcollector

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import coil3.SingletonImageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import sk.sukupcak.artworkcollector.data.ArtCollection
import sk.sukupcak.artworkcollector.data.ArtistOrder
import sk.sukupcak.artworkcollector.data.Status
import sk.sukupcak.artworkcollector.data.Work
import sk.sukupcak.artworkcollector.data.WorkOrder
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AppViewModel(app: Application, private val saved: SavedStateHandle) : AndroidViewModel(app) {
    private val repository = (app as App).repository
    private val settings = app.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var collection by mutableStateOf<ArtCollection?>(null)
        private set
    var refreshing by mutableStateOf(false)
        private set

    /** How often in a row the collection could not be loaded. */
    var failures by mutableIntStateOf(0)
        private set

    /** Ids of the works chosen in one artist's Browsing. They survive when Android closes the app in the background. */
    var selection by mutableStateOf<List<String>>(saved.get<ArrayList<String>>(SELECTION).orEmpty())
        private set

    var artistOrder by mutableStateOf(setting(ARTIST_ORDER, ArtistOrder.Born))
        private set
    var workOrder by mutableStateOf(setting(WORK_ORDER, WorkOrder.Year))
        private set
    var galleryOrder by mutableStateOf(setting(GALLERY_ORDER, WorkOrder.Year))
        private set

    private var fetchedAt = 0L
    private var pictures: Job? = null

    init {
        viewModelScope.launch {
            repository.saved()?.let { show(it) }
            load()
        }
    }

    fun refresh() {
        if (!refreshing) viewModelScope.launch { load() }
    }

    /** New works can be published while the app sits in the background. */
    fun refreshIfOld() {
        if (fetchedAt > 0 && SystemClock.elapsedRealtime() - fetchedAt > REFRESH_AFTER_MS) refresh()
    }

    private suspend fun load() {
        refreshing = true
        try {
            repository.fetch(haveSaved = collection != null)?.let { show(it) }
            fetchedAt = SystemClock.elapsedRealtime()
            failures = 0
            savePictures()
        } catch (_: IOException) {
            failures++
        }
        refreshing = false
    }

    private fun show(new: ArtCollection) {
        collection = new
        select(selection.filter { new.work(it)?.status == Status.Browsing })
    }

    /** On Wi-Fi, downloads the small copies not seen yet, so the whole collection opens offline. */
    private fun savePictures() {
        val app = getApplication<Application>()
        val urls = collection?.thumbUrls ?: return
        if (app.getSystemService(ConnectivityManager::class.java).isActiveNetworkMetered) return
        pictures?.cancel()
        pictures = viewModelScope.launch {
            val loader = SingletonImageLoader.get(app)
            for (url in urls) {
                val have = withContext(Dispatchers.IO) { loader.diskCache?.openSnapshot(url)?.use { true } ?: false }
                if (!have) loader.execute(ImageRequest.Builder(app).data(url).size(1).memoryCachePolicy(CachePolicy.DISABLED).build())
            }
        }
    }

    /** Chooses or unchooses a work. All chosen works are by one artist, because the request is sent from their page. */
    fun toggle(work: Work) {
        if (work.status != Status.Browsing) return
        val chosen = selection.filter { it.startsWith(work.artist.id + "/") }
        select(if (work.id in chosen) chosen - work.id else chosen + work.id)
    }

    fun clearSelection() = select(emptyList())

    private fun select(ids: List<String>) {
        selection = ids
        saved[SELECTION] = ArrayList(ids)
    }

    /** Remembers the works the viewer steps through, and returns the number to open them with. */
    fun keepList(works: List<Work>): Int {
        val number = (saved.get<Int>(LISTS) ?: 0) + 1
        saved[LISTS] = number
        saved[LIST + number] = ArrayList(works.map { it.id })
        return number
    }

    fun list(number: Int): List<String> = saved.get<ArrayList<String>>(LIST + number).orEmpty()

    fun sortArtists(order: ArtistOrder) { artistOrder = order; settings.edit { putString(ARTIST_ORDER, order.name) } }
    fun sortWorks(order: WorkOrder) { workOrder = order; settings.edit { putString(WORK_ORDER, order.name) } }
    fun sortGallery(order: WorkOrder) { galleryOrder = order; settings.edit { putString(GALLERY_ORDER, order.name) } }

    private inline fun <reified T : Enum<T>> setting(key: String, default: T) =
        enumValues<T>().find { it.name == settings.getString(key, null) } ?: default

    private companion object {
        const val REFRESH_AFTER_MS = 60 * 60 * 1000L
        const val SELECTION = "selection"
        const val LISTS = "lists"
        const val LIST = "list-"
        const val ARTIST_ORDER = "artist-order"
        const val WORK_ORDER = "work-order"
        const val GALLERY_ORDER = "gallery-order"
    }
}
