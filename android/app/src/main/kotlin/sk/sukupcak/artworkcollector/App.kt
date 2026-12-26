package sk.sukupcak.artworkcollector

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import sk.sukupcak.artworkcollector.data.CollectionRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import okhttp3.OkHttpClient

open class App : Application(), SingletonImageLoader.Factory {
    protected open val http by lazy { OkHttpClient() }
    protected open val decoding: CoroutineDispatcher = Dispatchers.IO
    val repository by lazy { CollectionRepository(filesDir, http) }

    /** Pictures live in filesDir, because Android may empty the cache folder and they are needed offline. */
    override fun newImageLoader(context: PlatformContext) = ImageLoader.Builder(context)
        .components { add(OkHttpNetworkFetcherFactory(callFactory = { http })) }
        .diskCache { DiskCache.Builder().directory(filesDir.resolve("pictures")).maxSizeBytes(PICTURES_MAX_BYTES).build() }
        .decoderCoroutineContext(decoding)
        .crossfade(true)
        .build()

    private companion object {
        /** Room for the small copy of every painting and the large ones looked at most recently. */
        const val PICTURES_MAX_BYTES = 2L * 1024 * 1024 * 1024
    }
}
