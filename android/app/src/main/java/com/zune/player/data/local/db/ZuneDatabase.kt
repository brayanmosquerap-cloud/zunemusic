package com.zune.player.data.local.db

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.Junction
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.RoomDatabase
import androidx.room.Transaction
import com.zune.player.domain.model.AudioFormatInfo
import com.zune.player.domain.model.AudioSource
import com.zune.player.domain.model.Track
import kotlinx.coroutines.flow.Flow

// ─────────────────────────────────────────────────────────────
// 1. ENTIDADES ROOM
// ─────────────────────────────────────────────────────────────

@Entity(tableName = "tracks")
data class TrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: String?,
    val year: Int?,
    val durationMs: Long,
    val artworkUri: String?,
    val contentUri: String,
    val source: String,           // "LOCAL" | "YOUTUBE_MUSIC"
    val mimeType: String,
    val codecLabel: String,
    val bitrateKbps: Int,
    val sampleRateHz: Int,
    val bitDepth: Int,
    val isFavorite: Boolean = false,
    val isDownloadedOffline: Boolean = false,
    val cachedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "play_history",
    foreignKeys = [
        ForeignKey(
            entity = TrackEntity::class,
            parentColumns = ["id"],
            childColumns = ["trackId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["playedAt"])]
)
data class PlayHistoryEntity(
    @PrimaryKey val trackId: String,
    val playedAt: Long,
    val playCount: Int = 1
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val artworkUri: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_track_cross_ref",
    primaryKeys = ["playlistId", "trackId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = TrackEntity::class,
            parentColumns = ["id"],
            childColumns = ["trackId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("trackId")]
)
data class PlaylistTrackCrossRef(
    val playlistId: String,
    val trackId: String,
    val addedAt: Long = System.currentTimeMillis()
)

data class RecentTrackRow(
    @Embedded val track: TrackEntity,
    val playedAt: Long,
    val playCount: Int
)

data class PlaylistWithTracks(
    @Embedded val playlist: PlaylistEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = PlaylistTrackCrossRef::class,
            parentColumn = "playlistId",
            entityColumn = "trackId"
        )
    )
    val tracks: List<TrackEntity>
)

// ─────────────────────────────────────────────────────────────
// 2. MAPPERS ENTITY <-> DOMAIN
// ─────────────────────────────────────────────────────────────

fun TrackEntity.toDomain(lastPlayedAt: Long? = null): Track = Track(
    id = id,
    title = title,
    artist = artist,
    album = album,
    albumId = albumId,
    year = year,
    durationMs = durationMs,
    artworkUri = artworkUri,
    contentUri = contentUri,
    source = runCatching { AudioSource.valueOf(source) }.getOrDefault(AudioSource.LOCAL),
    formatInfo = AudioFormatInfo(
        mimeType = mimeType,
        codecLabel = codecLabel,
        bitrateKbps = bitrateKbps,
        sampleRateHz = sampleRateHz,
        bitDepth = bitDepth
    ),
    isFavorite = isFavorite,
    isDownloadedOffline = isDownloadedOffline,
    lastPlayedAt = lastPlayedAt
)

fun Track.toEntity(): TrackEntity = TrackEntity(
    id = id,
    title = title,
    artist = artist,
    album = album,
    albumId = albumId,
    year = year,
    durationMs = durationMs,
    artworkUri = artworkUri,
    contentUri = contentUri,
    source = source.name,
    mimeType = formatInfo.mimeType,
    codecLabel = formatInfo.codecLabel,
    bitrateKbps = formatInfo.bitrateKbps,
    sampleRateHz = formatInfo.sampleRateHz,
    bitDepth = formatInfo.bitDepth,
    isFavorite = isFavorite,
    isDownloadedOffline = isDownloadedOffline
)

// ─────────────────────────────────────────────────────────────
// 3. DAOs
// ─────────────────────────────────────────────────────────────

@Dao
interface TrackDao {
    @Query("SELECT * FROM tracks WHERE source = 'LOCAL' ORDER BY title COLLATE NOCASE ASC")
    fun observeLocalTracks(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE isFavorite = 1 ORDER BY cachedAt DESC")
    fun observeFavorites(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE id = :trackId LIMIT 1")
    suspend fun getById(trackId: String): TrackEntity?

    @Query(
        """
        SELECT * FROM tracks
        WHERE title LIKE '%' || :query || '%'
           OR artist LIKE '%' || :query || '%'
           OR album LIKE '%' || :query || '%'
        ORDER BY title COLLATE NOCASE ASC
        """
    )
    suspend fun searchCached(query: String): List<TrackEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tracks: List<TrackEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(track: TrackEntity)

    @Query("UPDATE tracks SET isFavorite = NOT isFavorite WHERE id = :trackId")
    suspend fun toggleFavorite(trackId: String)

    @Query("UPDATE tracks SET isDownloadedOffline = :downloaded WHERE id = :trackId")
    suspend fun updateDownloadState(trackId: String, downloaded: Boolean)

    @Query("DELETE FROM tracks WHERE source = 'LOCAL' AND id NOT IN (:activeIds)")
    suspend fun pruneRemovedLocalTracks(activeIds: List<String>)
}

@Dao
interface HistoryDao {
    @Query(
        """
        SELECT t.*, h.playedAt, h.playCount
        FROM tracks t
        INNER JOIN play_history h ON t.id = h.trackId
        ORDER BY h.playedAt DESC
        LIMIT :limit
        """
    )
    fun observeRecentlyPlayed(limit: Int = 30): Flow<List<RecentTrackRow>>

    @Query("SELECT playCount FROM play_history WHERE trackId = :trackId LIMIT 1")
    suspend fun getPlayCount(trackId: String): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistory(entry: PlayHistoryEntity)

    @Transaction
    suspend fun recordPlay(trackId: String, timestamp: Long = System.currentTimeMillis()) {
        val currentCount = getPlayCount(trackId) ?: 0
        upsertHistory(PlayHistoryEntity(trackId = trackId, playedAt = timestamp, playCount = currentCount + 1))
    }
}

@Dao
interface PlaylistDao {
    @Transaction
    @Query("SELECT * FROM playlists ORDER BY updatedAt DESC")
    fun observePlaylistsWithTracks(): Flow<List<PlaylistWithTracks>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylist(playlist: PlaylistEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCrossRef(ref: PlaylistTrackCrossRef)

    @Query("DELETE FROM playlist_track_cross_ref WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun removeTrackFromPlaylist(playlistId: String, trackId: String)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: String)
}

// ─────────────────────────────────────────────────────────────
// 4. DATABASE
// ─────────────────────────────────────────────────────────────

@Database(
    entities = [
        TrackEntity::class,
        PlayHistoryEntity::class,
        PlaylistEntity::class,
        PlaylistTrackCrossRef::class
    ],
    version = 1,
    exportSchema = true
)
abstract class ZuneDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
    abstract fun historyDao(): HistoryDao
    abstract fun playlistDao(): PlaylistDao
}
