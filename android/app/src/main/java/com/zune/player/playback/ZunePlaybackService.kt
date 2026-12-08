package com.zune.player.playback

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.zune.player.MainActivity
import com.zune.player.data.local.mediastore.LocalMediaScanner
import com.zune.player.data.remote.ytmusic.YouTubeMusicClient
import com.zune.player.domain.model.Track
import com.zune.player.playback.audio.ZuneFftAudioProcessor
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.guava.future
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject

/**
 * Servicio central Media3 que unifica:
 * 1. Motor ExoPlayer con soporte gapless y formatos Hi-Res (FLAC, WAV, Opus, ALAC, MP3).
 * 2. ZuneFftAudioProcessor inyectado en el AudioSink (visualizador reactivo sin RECORD_AUDIO).
 * 3. Resolución on-demand de streams de YouTube Music sin anuncios.
 * 4. Árbol de navegación nativo y búsqueda por voz híbrida para Android Auto.
 */
@AndroidEntryPoint
class ZunePlaybackService : MediaLibraryService() {

    companion object {
        const val ROOT_ID = "zune_root"
        const val NODE_IN_ROTATION = "zune_in_rotation"
        const val NODE_RECENTLY_PLAYED = "zune_recently_played"
        const val NODE_LOCAL_LIBRARY = "zune_local_library"
        const val NODE_PLAYLISTS = "zune_playlists"
    }

    @Inject lateinit var fftAudioProcessor: ZuneFftAudioProcessor
    @Inject lateinit var localMediaScanner: LocalMediaScanner
    @Inject lateinit var ytMusicClient: YouTubeMusicClient

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val searchResultsCache = ConcurrentHashMap<String, List<MediaItem>>()

    private var player: ExoPlayer? = null
    private var mediaLibrarySession: MediaLibrarySession? = null

    override fun onCreate() {
        super.onCreate()

        // Inyecta ZuneFftAudioProcessor directo en el DefaultAudioSink de ExoPlayer
        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(arrayOf(fftAudioProcessor))
                    .build()
            }
        }.setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val exoPlayer = ExoPlayer.Builder(this, renderersFactory)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        player = exoPlayer

        val sessionActivityIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        mediaLibrarySession = MediaLibrarySession.Builder(
            this,
            exoPlayer,
            ZuneLibrarySessionCallback()
        )
            .setSessionActivity(sessionActivityIntent)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? {
        return mediaLibrarySession
    }

    override fun onDestroy() {
        mediaLibrarySession?.release()
        player?.release()
        mediaLibrarySession = null
        player = null
        serviceScope.cancel()
        super.onDestroy()
    }

    /**
     * Callback de MediaLibrarySession: resuelve streams de YouTube Music y sirve Android Auto.
     */
    private inner class ZuneLibrarySessionCallback : MediaLibrarySession.Callback {

        /**
         * Intercepta cualquier pista `ytm://<videoId>` antes de reproducirla para resolver
         * su URL directa de audio sin anuncios y pasarla a ExoPlayer sin bloquear la UI.
         */
        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>
        ): ListenableFuture<MutableList<MediaItem>> = serviceScope.future {
            mediaItems.map { item ->
                val uriStr = item.localConfiguration?.uri?.toString().orEmpty()
                if (uriStr.startsWith("ytm://")) {
                    val videoId = uriStr.removePrefix("ytm://")
                    val resolved = ytMusicClient.resolveAudioStream(videoId)
                    item.buildUpon().setUri(resolved.url).build()
                } else {
                    item
                }
            }.toMutableList()
        }

        // --- Árbol de navegación (Browse Tree) para Android Auto ---

        override fun onGetLibraryRoot(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<MediaItem>> {
            val rootItem = buildBrowsableNode(ROOT_ID, "Zune")
            return Futures.immediateFuture(LibraryResult.ofItem(rootItem, params))
        }

        override fun onGetChildren(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            parentId: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> = serviceScope.future {
            val items: List<MediaItem> = when (parentId) {
                ROOT_ID -> listOf(
                    buildBrowsableNode(NODE_IN_ROTATION, "En rotación"),
                    buildBrowsableNode(NODE_RECENTLY_PLAYED, "Escuchado recientemente"),
                    buildBrowsableNode(NODE_LOCAL_LIBRARY, "Biblioteca Local"),
                    buildBrowsableNode(NODE_PLAYLISTS, "Playlists")
                )

                NODE_LOCAL_LIBRARY,
                NODE_IN_ROTATION,
                NODE_RECENTLY_PLAYED -> {
                    // En el Paso 3 se conectará aquí el HybridMusicRepositoryImpl (Room + YT Music)
                    localMediaScanner.scanAudioLibrary().map(Track::toMediaItem)
                }

                NODE_PLAYLISTS -> emptyList()
                else -> emptyList()
            }
            LibraryResult.ofItemList(ImmutableList.copyOf(items), params)
        }

        // --- Búsqueda por voz híbrida en Android Auto ("Reproduce Pulso Solar en Zune") ---

        override fun onSearch(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            query: String,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<Void>> = serviceScope.future {
            val localMatches = localMediaScanner.scanAudioLibrary()
                .filter {
                    it.title.contains(query, ignoreCase = true) ||
                        it.artist.contains(query, ignoreCase = true) ||
                        it.album.contains(query, ignoreCase = true)
                }

            val combined = if (localMatches.isNotEmpty()) {
                localMatches
            } else {
                // Fallback automático a YouTube Music si no existe en local
                ytMusicClient.searchSongs(query, limit = 15)
            }

            val mediaItems = combined.map(Track::toMediaItem)
            searchResultsCache[query] = mediaItems
            session.notifySearchResultChanged(browser, query, mediaItems.size, params)
            LibraryResult.ofVoid(params)
        }

        override fun onGetSearchResult(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            query: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
            val cached = searchResultsCache[query].orEmpty()
            return Futures.immediateFuture(
                LibraryResult.ofItemList(ImmutableList.copyOf(cached), params)
            )
        }

        private fun buildBrowsableNode(id: String, title: String): MediaItem {
            return MediaItem.Builder()
                .setMediaId(id)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(title)
                        .setIsBrowsable(true)
                        .setIsPlayable(false)
                        .build()
                )
                .build()
        }
    }
}
