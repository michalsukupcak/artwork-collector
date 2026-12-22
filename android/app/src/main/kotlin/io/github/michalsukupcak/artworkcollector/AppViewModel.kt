package io.github.michalsukupcak.artworkcollector

import android.app.Application
import android.net.ConnectivityManager
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import coil3.SingletonImageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import io.github.michalsukupcak.artworkcollector.data.ArtCollection
import io.github.michalsukupcak.artworkcollector.data.RequestKind
import io.github.michalsukupcak.artworkcollector.data.Status
import io.github.michalsukupcak.artworkcollector.data.Work
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = (app as App).repository

    var collection by mutableStateOf<ArtCollection?>(null)
        private set
    var refreshing by mutableStateOf(false)
        private set
    var failed by mutableStateOf(false)
        private set

    /** Ids of the works ticked in Browsing. They last while the app is open. */
    val selection = mutableStateListOf<String>()
    var requestKind by mutableStateOf(RequestKind.Gallery)

    /** The list the viewer steps through: whatever was on screen when it opened. */
    var viewerIds by mutableStateOf<List<String>>(emptyList())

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
        failed = try {
            repository.fetch(haveSaved = collection != null)?.let { show(it) }
            fetchedAt = SystemClock.elapsedRealtime()
            false
        } catch (_: IOException) {
            true
        }
        refreshing = false
        if (!failed) savePictures()
    }

    private fun show(new: ArtCollection) {
        collection = new
        selection.removeAll { new.work(it)?.status != Status.Browsing }
    }

    /** On Wi-Fi, downloads the thumbnails not seen yet, so the whole collection opens offline. */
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

    fun toggle(work: Work) {
        if (work.status != Status.Browsing) return
        if (!selection.remove(work.id)) selection += work.id
    }

    private companion object {
        const val REFRESH_AFTER_MS = 60 * 60 * 1000L
    }
}
