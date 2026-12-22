package com.example

import android.app.Application
import android.content.Context
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import java.io.File

class ZixgramApp : Application(), ImageLoaderFactory {
    override fun onCreate() {
        super.onCreate()
        // 6.2 automatic crash reporting (uploaded next launch).
        com.example.data.features.CrashReporter.install(this)
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(cacheDir, "coil_image_cache"))
                    .maxSizeBytes(64L * 1024L * 1024L)
                    .build()
            }
            .respectCacheHeaders(false)
            .crossfade(120)
            .allowHardware(true)
            .build()
    }
}

object ZixImageRequests {
    fun thumbnail(context: Context, path: String, maxSizePx: Int): ImageRequest {
        return ImageRequest.Builder(context)
            .data(File(path))
            .size(maxSizePx)
            .precision(Precision.INEXACT)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .allowHardware(true)
            .build()
    }
}
