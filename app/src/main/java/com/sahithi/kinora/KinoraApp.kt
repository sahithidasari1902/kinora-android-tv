package com.sahithi.kinora

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.sahithi.kinora.data.remote.TmdbClient

class KinoraApp : Application(), ImageLoaderFactory {
    lateinit var services: ServiceLocator
        private set

    override fun onCreate() {
        super.onCreate()
        services = ServiceLocator(this)
    }

    /** Posters and backdrops use the same safe-DNS HTTP client as the TMDB API. */
    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .okHttpClient { TmdbClient.sharedHttp }
            .crossfade(true)
            .build()
}
