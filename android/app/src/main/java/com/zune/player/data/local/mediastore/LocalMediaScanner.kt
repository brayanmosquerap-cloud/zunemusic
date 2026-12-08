package com.zune.player.data.local.mediastore

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.zune.player.domain.model.AudioFormatInfo
import com.zune.player.domain.model.AudioSource
import com.zune.player.domain.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Escáner nativo de MediaStore compatible con API 26 a API 35.
 * Indexa MP3, FLAC, WAV, M4A, OGG, Opus y ALAC con soporte de carátula embebida.
 */
class LocalMediaScanner(
    private val context: Context
) {
    private val supportedMimeTypes = setOf(
        "audio/mpeg",       // MP3
        "audio/flac",       // FLAC
        "audio/x-flac",
        "audio/wav",        // WAV
        "audio/x-wav",
        "audio/mp4",        // M4A / AAC / ALAC
        "audio/aac",
        "audio/ogg",        // OGG Vorbis / Opus
        "audio/opus",
        "audio/alac"
    )

    suspend fun scanAudioLibrary(): List<Track> = withContext(Dispatchers.IO) {
        val tracks = mutableListOf<Track>()
        val contentResolver: ContentResolver = context.contentResolver

        val collectionUri: Uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.YEAR)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.MIME_TYPE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(MediaStore.Audio.Media.BITRATE)
            }
        }.toTypedArray()

        // Filtra clips muy cortos (< 10 s como tonos o notificaciones)
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= ?"
        val selectionArgs = arrayOf("10000")
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"

        contentResolver.query(
            collectionUri,
            projection,
            selection,
            selectionArgs,
            sortOrder
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val yearCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            val bitrateCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                cursor.getColumnIndex(MediaStore.Audio.Media.BITRATE)
            } else -1

            while (cursor.moveToNext()) {
                val mimeType = cursor.getString(mimeCol).orEmpty().lowercase()
                if (mimeType.isNotBlank() && mimeType !in supportedMimeTypes) continue

                val id = cursor.getLong(idCol)
                val albumId = cursor.getLong(albumIdCol)
                val contentUri = ContentUris.withAppendedId(collectionUri, id)
                val artworkUri = ContentUris.withAppendedId(
                    Uri.parse("content://media/external/audio/albumart"),
                    albumId
                )

                val rawBitrate = if (bitrateCol >= 0) cursor.getInt(bitrateCol) else 0
                val bitrateKbps = if (rawBitrate > 1000) rawBitrate / 1000 else rawBitrate
                val year = cursor.getInt(yearCol).takeIf { it > 0 }

                tracks += Track(
                    id = "local:$id",
                    title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Sin título",
                    artist = cursor.getString(artistCol)
                        ?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Artista desconocido",
                    album = cursor.getString(albumCol)
                        ?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Álbum desconocido",
                    albumId = "local_album:$albumId",
                    year = year,
                    durationMs = cursor.getLong(durationCol),
                    artworkUri = artworkUri.toString(),
                    contentUri = contentUri.toString(),
                    source = AudioSource.LOCAL,
                    formatInfo = AudioFormatInfo(
                        mimeType = mimeType.ifBlank { "audio/*" },
                        codecLabel = mimeToCodecLabel(mimeType),
                        bitrateKbps = bitrateKbps
                    ),
                    isDownloadedOffline = true
                )
            }
        }

        tracks
    }

    private fun mimeToCodecLabel(mimeType: String): String = when {
        mimeType.contains("flac") -> "FLAC"
        mimeType.contains("opus") -> "Opus"
        mimeType.contains("ogg") -> "OGG"
        mimeType.contains("wav") -> "WAV"
        mimeType.contains("alac") -> "ALAC"
        mimeType.contains("mp4") || mimeType.contains("aac") -> "M4A"
        mimeType.contains("mpeg") -> "MP3"
        else -> "AUDIO"
    }
}
