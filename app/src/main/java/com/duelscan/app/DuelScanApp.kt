package com.duelscan.app

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class DuelScanApp : Application(), ImageLoaderFactory {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        CoroutineScope(Dispatchers.IO).launch {
            val used = container.repository.all().mapNotNull { it.thumbnailPath }.toSet()
            container.images.deleteOrphans(used)
        }
    }

    /** Artwork is downloaded once and then served from disk. */
    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .respectCacheHeaders(false)
        .diskCache {
            DiskCache.Builder().directory(filesDir.resolve("artwork")).maxSizeBytes(250L * 1024 * 1024).build()
        }
        .build()
}
