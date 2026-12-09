package com.sahithi.kinora

import android.content.Context
import com.sahithi.kinora.data.local.KinoraDatabase
import com.sahithi.kinora.data.remote.TmdbClient
import com.sahithi.kinora.data.repo.LibraryRepository
import com.sahithi.kinora.data.repo.MediaRepository
import com.sahithi.kinora.data.repo.PlaybackRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Tiny manual dependency container (keeps the project free of DI frameworks). */
class ServiceLocator(context: Context) {
    val media = MediaRepository(TmdbClient.create())
    val library = LibraryRepository(KinoraDatabase.build(context))

    /** App-wide scope for small writes that must finish even if a screen closes (e.g. saving progress). */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Hand-off slot for the player screen (avoids putting long strings in nav routes). */
    var pendingPlayback: PlaybackRequest? = null
}
