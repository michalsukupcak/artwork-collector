package io.github.michalsukupcak.artworkcollector

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import io.github.michalsukupcak.artworkcollector.data.CollectionRepository
import okhttp3.OkHttpClient

open class App : Application(), SingletonImageLoader.Factory {
    protected open val http by lazy { OkHttpClient() }
    val repository by lazy { CollectionRepository(filesDir, http) }

    /** Pictures live in filesDir, because Android may empty the cache folder and they are needed offline. */
    override fun newImageLoader(context: PlatformContext) = ImageLoader.Builder(context)
        .components { add(OkHttpNetworkFetcherFactory(callFactory = { http })) }
        .diskCache { DiskCache.Builder().directory(filesDir.resolve("pictures")).maxSizeBytes(512L * 1024 * 1024).build() }
        .crossfade(true)
        .build()
}
