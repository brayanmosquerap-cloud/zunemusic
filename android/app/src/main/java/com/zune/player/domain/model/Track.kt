package com.zune.player.domain.model

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import kotlinx.serialization.Serializable

/**
 * Origen del recurso de audio dentro del repositorio híbrido de Zune.
 */
@Serializable
enum class AudioSource {
    LOCAL,
    YOUTUBE_MUSIC
}

/**
 * Metadatos técnicos mostrados en el menú de 3 puntos (formato, bitrate, frecuencia).
 */
@Serializable
data class AudioFormatInfo(
    val mimeType: String,
    val codecLabel: String,       // Ej: "FLAC", "MP3", "Opus", "ALAC", "WAV"
    val bitrateKbps: Int = 0,     // Ej: 1411, 320, 256
    val sampleRateHz: Int = 0,    // Ej: 96000, 48000, 44100
    val bitDepth: Int = 0         // Ej: 24, 16 (para Hi-Res / FLAC)
) {
    val formattedSummary: String
        get() = buildString {
            append(codecLabel)
            if (bitrateKbps > 0) append(" · $bitrateKbps kbps")
            if (sampleRateHz > 0) {
                val khz = sampleRateHz / 1000.0
                val khzStr = if (khz % 1.0 == 0.0) "${khz.toInt()} kHz" else "$khz kHz"
                append(" · $khzStr")
            }
        }
}

/**
 * Modelo de dominio unificado para pistas locales (MediaStore) y remotas (YouTube Music).
 */
@Serializable
data class Track(
    val id: String,               // "local:<mediaStoreId>" o "ytm:<videoId>"
    val title: String,
    val artist: String,
    val album: String,
    val albumId: String? = null,
    val year: Int? = null,
    val durationMs: Long,
    val artworkUri: String? = null,
    val contentUri: String,       // content://... para local o "ytm://<videoId>" (resuelto on-demand)
    val source: AudioSource,
    val formatInfo: AudioFormatInfo,
    val isFavorite: Boolean = false,
    val isDownloadedOffline: Boolean = false,
    val lastPlayedAt: Long? = null
) {
    val isLocal: Boolean get() = source == AudioSource.LOCAL

    /**
     * Convierte la pista al MediaItem estándar de Jetpack Media3 (UI + Android Auto).
     */
    fun toMediaItem(resolvedStreamUri: String? = null): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setRecordingYear(year)
            .setArtworkUri(artworkUri?.let(Uri::parse))
            .setIsBrowsable(false)
            .setIsPlayable(true)
            .build()

        return MediaItem.Builder()
            .setMediaId(id)
            .setUri(resolvedStreamUri ?: contentUri)
            .setMediaMetadata(metadata)
            .build()
    }
}

@Serializable
data class Album(
    val id: String,
    val title: String,
    val artist: String,
    val year: Int?,
    val artworkUri: String?,
    val trackCount: Int,
    val source: AudioSource
)

@Serializable
data class Playlist(
    val id: String,
    val name: String,
    val trackIds: List<String>,
    val artworkUri: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
)
