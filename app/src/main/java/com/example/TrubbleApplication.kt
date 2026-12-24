package com.example

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.CachePolicy
import com.example.data.provider.TrubbleNetwork
import com.example.data.provider.ytmusic.InnerTubeClient
import com.example.integrations.TrubbleFirebase
import com.example.notifications.TrubbleReminderNotifications
import com.example.util.CrashHandler
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Application entry point configuring crash logging, a single shared Coil [ImageLoader] backed
 * by [TrubbleNetwork.sharedClient], Firebase, notification channels, and non-blocking background
 * warm-up of InnerTube, NewPipe, and DNS/TLS connection pools for fast first-song playback.
 */
class TrubbleApplication : Application(), ImageLoaderFactory {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        CrashHandler.install(this)
        InnerTubeClient.initPersistence(this)
        runCatching { TrubbleFirebase.initialize(this) }
        runCatching { TrubbleReminderNotifications.ensureChannel(this) }

        // Non-blocking startup warm-up and one-time cleanups
        appScope.launch {
            runCatching { com.example.data.local.TrubblePreferencesStore(this@TrubbleApplication).runOneTimeLegacyCleanup() }
            runCatching { com.example.integrations.TrubbleDownloadEngine.getInstance(this@TrubbleApplication).cleanupOrphanFilesOnStartup() }
            runCatching { TrubbleNetwork.warmUpConnections() }
            runCatching { InnerTubeClient().warmUp(this@TrubbleApplication) }
        }
    }

    override fun newImageLoader(): ImageLoader {
        val imageHttpClient = TrubbleNetwork.buildMobileHardenedClient(
            connectTimeoutSec = 15L,
            readTimeoutSec = 15L,
            writeTimeoutSec = 15L,
            retryOnFailure = true
        )

        return ImageLoader.Builder(this)
            .okHttpClient(imageHttpClient)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(cacheDir, "trubble_album_art_cache"))
                    .maxSizeBytes(120L * 1024L * 1024L) // 120 MB persistent album art cache
                    .build()
            }
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .respectCacheHeaders(false)
            .crossfade(true)
            .crossfade(180)
            .build()
    }
}
