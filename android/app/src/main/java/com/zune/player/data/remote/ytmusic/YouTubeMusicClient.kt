package com.zune.player.data.remote.ytmusic

import com.zune.player.domain.model.AudioFormatInfo
import com.zune.player.domain.model.AudioSource
import com.zune.player.domain.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Resultado resuelto de audio directo listo para ExoPlayer (con expiración en caché).
 */
data class ResolvedAudioStream(
    val url: String,
    val formatInfo: AudioFormatInfo,
    val expiresAtMs: Long
)

/**
 * Adaptador OkHttp requerido por NewPipeExtractor para peticiones HTTP/InnerTube.
 */
class OkHttpNewPipeDownloader(
    private val client: OkHttpClient
) : Downloader() {

    override fun execute(request: org.schabi.newpipe.extractor.downloader.Request): Response {
        val builder = Request.Builder()
            .url(request.url())
            .header("User-Agent", USER_AGENT)

        request.headers().forEach { (key, values) ->
            values.forEach { value -> builder.addHeader(key, value) }
        }

        val bodyBytes = request.dataToSend()
        when (request.httpMethod()) {
            "POST" -> builder.post((bodyBytes ?: ByteArray(0)).toRequestBody())
            "HEAD" -> builder.head()
            else -> builder.get()
        }

        client.newCall(builder.build()).execute().use { res ->
            if (res.code == 429) {
                throw ReCaptchaException("Rate limited", request.url())
            }
            return Response(
                res.code,
                res.message,
                res.headers.toMultimap(),
                res.body?.string(),
                res.request.url.toString()
            )
        }
    }

    private companion object {
        const val USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    }
}

/**
 * Cliente Online de YouTube Music sin anuncios basado en NewPipeExtractor (InnerTube).
 * - Extrae directamente el stream de audio (Opus/M4A) omitiendo inserción de anuncios.
 * - Mantiene caché temporal de URLs firmadas para cambios instantáneos y reproducción gapless.
 * - Incluye filtrado de elementos promocionales/anuncios en resultados de búsqueda.
 */
class YouTubeMusicClient(
    okHttpClient: OkHttpClient
) {
    private val streamCache = ConcurrentHashMap<String, ResolvedAudioStream>()

    init {
        if (NewPipe.getDownloader() == null) {
            NewPipe.init(OkHttpNewPipeDownloader(okHttpClient), Localization.DEFAULT)
        }
    }

    /**
     * Busca canciones en el catálogo de YouTube Music (filtro music_songs) excluyendo anuncios.
     */
    suspend fun searchSongs(query: String, limit: Int = 20): List<Track> =
        withContext(Dispatchers.IO) {
            if (query.isBlank()) return@withContext emptyList()

            val ytService = ServiceList.YouTube
            val handler = ytService.searchQHFactory.fromQuery(
                query,
                listOf(YoutubeSearchQueryHandlerFactory.MUSIC_SONGS),
                ""
            )
            val extractor = ytService.getSearchExtractor(handler)
            extractor.fetchPage()

            extractor.initialPage.items
                .filterIsInstance<StreamInfoItem>()
                .filterNot { isPromotionalOrAd(it) }
                .take(limit)
                .map { item ->
                    val videoId = extractVideoId(item.url)
                    val bestThumb = item.thumbnails.maxByOrNull { it.width }?.url
                    Track(
                        id = "ytm:$videoId",
                        title = item.name.orEmpty().ifBlank { "Sin título" },
                        artist = item.uploaderName.orEmpty().ifBlank { "YouTube Music" },
                        album = "YouTube Music",
                        durationMs = (item.duration.coerceAtLeast(0L)) * 1000L,
                        artworkUri = bestThumb,
                        contentUri = "ytm://$videoId",
                        source = AudioSource.YOUTUBE_MUSIC,
                        formatInfo = AudioFormatInfo(
                            mimeType = "audio/webm",
                            codecLabel = "Opus",
                            bitrateKbps = 160,
                            sampleRateHz = 48000
                        )
                    )
                }
        }

    /**
     * Extrae la URL directa del flujo de audio de mayor fidelidad (priorizando Opus > M4A)
     * sin anuncios pre-roll ni mid-roll para alimentar directamente a ExoPlayer.
     */
    suspend fun resolveAudioStream(videoId: String): ResolvedAudioStream =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            streamCache[videoId]?.takeIf { it.expiresAtMs > now }?.let { return@withContext it }

            val watchUrl = "https://music.youtube.com/watch?v=$videoId"
            val info = StreamInfo.getInfo(ServiceList.YouTube, watchUrl)

            val bestAudio: AudioStream = info.audioStreams
                .filter { !it.content.isNullOrBlank() }
                .sortedWith(
                    compareByDescending<AudioStream> { stream ->
                        // Prioridad: Opus (WebM/MKA) de alta calidad, luego M4A/AAC
                        val codecScore = if (stream.format?.mimeType?.contains("webm") == true) 1 else 0
                        codecScore * 10_000 + stream.averageBitrate
                    }
                )
                .firstOrNull()
                ?: throw IllegalStateException("No se encontró flujo de audio directo para $videoId")

            val mime = bestAudio.format?.mimeType ?: "audio/webm"
            val resolved = ResolvedAudioStream(
                url = bestAudio.content,
                formatInfo = AudioFormatInfo(
                    mimeType = mime,
                    codecLabel = if (mime.contains("webm")) "Opus" else "M4A",
                    bitrateKbps = bestAudio.averageBitrate.coerceAtLeast(128),
                    sampleRateHz = 48000
                ),
                // Las URLs firmadas expiran ~6h; renovamos a las 4h por seguridad
                expiresAtMs = now + 4 * 60 * 60 * 1000L
            )

            streamCache[videoId] = resolved
            resolved
        }

    private fun isPromotionalOrAd(item: StreamInfoItem): Boolean {
        val title = item.name.orEmpty().lowercase()
        return item.duration <= 0L ||
            title.contains("#ad") ||
            title.contains("sponsored") ||
            title.contains("anuncio")
    }

    private fun extractVideoId(url: String): String {
        val vParam = url.substringAfter("v=", "").substringBefore("&")
        return vParam.ifBlank { url.substringAfterLast("/").substringBefore("?") }
    }
}
