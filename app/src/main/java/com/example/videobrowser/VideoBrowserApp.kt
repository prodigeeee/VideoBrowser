package com.example.videobrowser

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import okio.Path.Companion.toOkioPath
import java.io.File

/**
 * Application class for VideoBrowser.
 * No yt-dlp/FFmpeg/aria2c — this app is purely a local media browser and player.
 */
class VideoBrowserApp : Application(), SingletonImageLoader.Factory {
    override fun onCreate() {
        super.onCreate()
        // No download engine to initialize
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader {
        return ImageLoader.Builder(context)
            // NO VideoFrameDecoder: avoids hardware MediaCodec competition with ExoPlayer
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, 0.15)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(context.cacheDir, "coil_thumbnails").toOkioPath())
                    .maxSizeBytes(150L * 1024 * 1024)
                    .build()
            }
            .fetcherCoroutineContext(kotlinx.coroutines.Dispatchers.IO.limitedParallelism(2))
            .decoderCoroutineContext(kotlinx.coroutines.Dispatchers.IO.limitedParallelism(2))
            .build()
    }
}
