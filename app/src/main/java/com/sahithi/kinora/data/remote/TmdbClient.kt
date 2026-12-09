package com.sahithi.kinora.data.remote

import com.sahithi.kinora.BuildConfig
import okhttp3.Dispatcher
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object TmdbClient {
    private const val BASE_URL = "https://api.themoviedb.org/3/"
    private const val IMAGE_BASE = "https://image.tmdb.org/t/p/"

    fun poster(path: String?) = path?.let { "${IMAGE_BASE}w342$it" }
    fun backdrop(path: String?) = path?.let { "${IMAGE_BASE}w1280$it" }
    fun still(path: String?) = path?.let { "${IMAGE_BASE}w300$it" }
    fun profile(path: String?) = path?.let { "${IMAGE_BASE}w185$it" }

    val isKeyConfigured: Boolean get() = BuildConfig.TMDB_API_KEY.isNotBlank()

    /**
     * Supports both TMDB key types: a short v3 "API Key" (sent as ?api_key=)
     * and the long v4 "API Read Access Token" (sent as a Bearer header).
     */
    private val authInterceptor = Interceptor { chain ->
        val key = BuildConfig.TMDB_API_KEY
        val original = chain.request()
        val request = if (key.length > 40) {
            original.newBuilder().header("Authorization", "Bearer $key").build()
        } else {
            val url = original.url.newBuilder().addQueryParameter("api_key", key).build()
            original.newBuilder().url(url).build()
        }
        chain.proceed(request.newBuilder().header("Accept", "application/json").build())
    }

    /** Retries a failed request up to 2 more times (slow or unstable Wi-Fi). */
    private val retryInterceptor = Interceptor { chain ->
        var attempt = 0
        var lastError: java.io.IOException? = null
        while (attempt < 3) {
            try {
                return@Interceptor chain.proceed(chain.request())
            } catch (e: java.io.IOException) {
                lastError = e
                attempt++
                if (attempt < 3) Thread.sleep(800L * attempt)
            }
        }
        throw lastError ?: java.io.IOException("Request failed")
    }

    /** Shared HTTP client (safe DNS + timeouts) used for TMDB, images and video. */
    val sharedHttp: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(SafeDns)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .build()
    }

    fun create(): TmdbApi {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
        }
        val client = sharedHttp.newBuilder()
            // Home loads ~13 rows at once; limiting parallel calls keeps slow connections from timing out.
            .dispatcher(Dispatcher().apply { maxRequests = 4; maxRequestsPerHost = 4 })
            .addInterceptor(retryInterceptor)
            .addInterceptor(authInterceptor)
            .addInterceptor(logging)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .callTimeout(120, TimeUnit.SECONDS)
            .build()
        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(TmdbApi::class.java)
    }
}
