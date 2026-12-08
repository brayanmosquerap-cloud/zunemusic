package com.zune.player.data.repository

import com.zune.player.data.local.db.HistoryDao
import com.zune.player.data.local.db.PlaylistDao
import com.zune.player.data.local.db.PlaylistEntity
import com.zune.player.data.local.db.PlaylistTrackCrossRef
import com.zune.player.data.local.db.TrackDao
import com.zune.player.data.local.db.toDomain
import com.zune.player.data.local.db.toEntity
import com.zune.player.data.local.mediastore.LocalMediaScanner
import com.zune.player.data.remote.ytmusic.YouTubeMusicClient
import com.zune.player.domain.model.Album
import com.zune.player.domain.model.AudioSource
import com.zune.player.domain.model.Playlist
import com.zune.player.domain.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

enum class SearchScope {
    HYBRID,
    LOCAL_ONLY,
    YOUTUBE_MUSIC_ONLY
}

/**
 * Repositorio unificado que combina:
 * - Biblioteca local escaneada vía MediaStore
 * - Persistencia reactiva en Room (caché, favoritos, historial, playlists híbridas)
 * - Catálogo online sin anuncios vía YouTubeMusicClient
 */
class HybridMusicRepository(
    private val localMediaScanner: LocalMediaScanner,
    private val ytMusicClient: YouTubeMusicClient,
    private val trackDao: TrackDao,
    private val historyDao: HistoryDao,
    private val playlistDao: PlaylistDao
) {

    /**
     * Biblioteca local reactiva almacenada en Room (sincronizada desde MediaStore).
     */
    fun observeLocalLibrary(): Flow<List<Track>> =
        trackDao.observeLocalTracks().map { entities -> entities.map { it.toDomain() } }

    /**
     * Pistas marcadas como favoritas (locales + YouTube Music).
     */
    fun observeFavorites(): Flow<List<Track>> =
        trackDao.observeFavorites().map { entities -> entities.map { it.toDomain() } }

    /**
     * Lista vertical "Escuchado recientemente" (híbrida, ordenada por último timestamp).
     */
    fun observeRecentlyPlayed(limit: Int = 30): Flow<List<Track>> =
        historyDao.observeRecentlyPlayed(limit).map { rows ->
            rows.map { row -> row.track.toDomain(lastPlayedAt = row.playedAt) }
        }

    /**
     * Carrusel horizontal "en rotación":
     * Prioriza álbumes reproducidos recientemente y completa con la biblioteca local.
     */
    fun observeInRotation(maxAlbums: Int = 12): Flow<List<Album>> =
        combine(
            observeRecentlyPlayed(limit = 40),
            observeLocalLibrary()
        ) { recentTracks, localTracks ->
            val orderedTracks = (recentTracks + localTracks).distinctBy { it.id }
            orderedTracks
                .groupBy { track -> track.albumId ?: "${track.artist}::${track.album}" }
                .values
                .map { albumTracks ->
                    val lead = albumTracks.first()
                    Album(
                        id = lead.albumId ?: "${lead.artist}::${lead.album}",
                        title = lead.album,
                        artist = lead.artist,
                        year = lead.year,
                        artworkUri = albumTracks.firstNotNullOfOrNull { it.artworkUri },
                        trackCount = albumTracks.size,
                        source = lead.source
                    )
                }
                .take(maxAlbums)
        }

    /**
     * Playlists híbridas (pueden mezclar pistas FLAC/MP3 locales con pistas de YouTube Music).
     */
    fun observePlaylists(): Flow<List<Playlist>> =
        playlistDao.observePlaylistsWithTracks().map { list ->
            list.map { item ->
                Playlist(
                    id = item.playlist.id,
                    name = item.playlist.name,
                    trackIds = item.tracks.map { it.id },
                    artworkUri = item.playlist.artworkUri ?: item.tracks.firstOrNull()?.artworkUri,
                    updatedAt = item.playlist.updatedAt
                )
            }
        }

    /**
     * Escanea MediaStore y actualiza Room preservando el estado de favorito de cada pista local.
     */
    suspend fun syncLocalLibrary(): Int = withContext(Dispatchers.IO) {
        val scanned = localMediaScanner.scanAudioLibrary()
        val mergedEntities = scanned.map { track ->
            val existing = trackDao.getById(track.id)
            track.copy(isFavorite = existing?.isFavorite ?: false).toEntity()
        }
        if (mergedEntities.isNotEmpty()) {
            trackDao.upsertAll(mergedEntities)
            trackDao.pruneRemovedLocalTracks(mergedEntities.map { it.id })
        }
        mergedEntities.size
    }

    /**
     * Búsqueda reactiva con selector Local / YouTube Music / Híbrido.
     * En modo HYBRID emite primero resultados locales instantáneos y luego añade los remotos.
     */
    fun search(query: String, scope: SearchScope = SearchScope.HYBRID): Flow<List<Track>> = flow {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            emit(emptyList())
            return@flow
        }

        val localResults = if (scope != SearchScope.YOUTUBE_MUSIC_ONLY) {
            trackDao.searchCached(trimmed)
                .filter { it.source == AudioSource.LOCAL.name }
                .map { it.toDomain() }
        } else {
            emptyList()
        }

        if (scope == SearchScope.LOCAL_ONLY) {
            emit(localResults)
            return@flow
        }

        // Emisión inmediata de coincidencias locales mientras resuelve YouTube Music
        if (localResults.isNotEmpty()) emit(localResults)

        val remoteResults = runCatching {
            ytMusicClient.searchSongs(trimmed, limit = 20)
        }.getOrDefault(emptyList())

        // Enriquecer resultados remotos con el estado favorito/offline guardado en Room
        val enrichedRemote = remoteResults.map { remote ->
            val cached = trackDao.getById(remote.id)
            remote.copy(
                isFavorite = cached?.isFavorite ?: false,
                isDownloadedOffline = cached?.isDownloadedOffline ?: false
            )
        }

        emit((localResults + enrichedRemote).distinctBy { it.id })
    }.flowOn(Dispatchers.IO)

    /**
     * Registra una pista en Room y actualiza el historial de "Escuchado recientemente".
     */
    suspend fun recordTrackPlayed(track: Track) = withContext(Dispatchers.IO) {
        val existing = trackDao.getById(track.id)
        val merged = track.copy(
            isFavorite = existing?.isFavorite ?: track.isFavorite,
            isDownloadedOffline = existing?.isDownloadedOffline ?: track.isDownloadedOffline
        )
        trackDao.upsert(merged.toEntity())
        historyDao.recordPlay(track.id)
    }

    suspend fun toggleFavorite(track: Track) = withContext(Dispatchers.IO) {
        val existing = trackDao.getById(track.id)
        if (existing == null) {
            trackDao.upsert(track.copy(isFavorite = true).toEntity())
        } else {
            trackDao.toggleFavorite(track.id)
        }
    }

    suspend fun markDownloadedOffline(track: Track, downloaded: Boolean) = withContext(Dispatchers.IO) {
        if (trackDao.getById(track.id) == null) {
            trackDao.upsert(track.copy(isDownloadedOffline = downloaded).toEntity())
        } else {
            trackDao.updateDownloadState(track.id, downloaded)
        }
    }

    suspend fun createPlaylist(name: String, initialTrack: Track? = null): String =
        withContext(Dispatchers.IO) {
            val playlistId = "pl_${UUID.randomUUID()}"
            playlistDao.upsertPlaylist(
                PlaylistEntity(
                    id = playlistId,
                    name = name.trim(),
                    artworkUri = initialTrack?.artworkUri
                )
            )
            if (initialTrack != null) {
                addTrackToPlaylist(playlistId, initialTrack)
            }
            playlistId
        }

    suspend fun addTrackToPlaylist(playlistId: String, track: Track) = withContext(Dispatchers.IO) {
        if (trackDao.getById(track.id) == null) {
            trackDao.upsert(track.toEntity())
        }
        playlistDao.insertCrossRef(
            PlaylistTrackCrossRef(playlistId = playlistId, trackId = track.id)
        )
    }
}
