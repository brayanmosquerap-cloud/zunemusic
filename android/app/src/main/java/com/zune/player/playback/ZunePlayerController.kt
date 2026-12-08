package com.zune.player.playback

import android.content.ComponentName
import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.zune.player.data.repository.HybridMusicRepository
import com.zune.player.domain.model.Track
import com.zune.player.playback.audio.ZuneFftAudioProcessor
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

data class AudioOutputRoute(
    val id: Int,
    val name: String,
    val isBluetooth: Boolean,
    val isActive: Boolean
)

data class ZunePlaybackState(
    val currentTrack: Track? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val queue: List<Track> = emptyList(),
    val currentQueueIndex: Int = -1,
    val audioOutputs: List<AudioOutputRoute> = emptyList(),
    val activeOutputName: String = "Altavoz del dispositivo"
)

/**
 * Puente reactivo entre MediaController (Media3), ZunePlaybackService y Jetpack Compose.
 */
@Singleton
class ZunePlayerController @Inject constructor(
    @ApplicationContext private val context: Context,
    private val fftAudioProcessor: ZuneFftAudioProcessor,
    private val repository: HybridMusicRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val audioManager = context.getSystemService(AudioManager::class.java)

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var progressJob: Job? = null

    private val trackRegistry = LinkedHashMap<String, Track>()

    private val _playbackState = MutableStateFlow(ZunePlaybackState())
    val playbackState: StateFlow<ZunePlaybackState> = _playbackState.asStateFlow()

    val spectrumFlow: StateFlow<FloatArray> = fftAudioProcessor.spectrumFlow

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _playbackState.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) startProgressTicker() else stopProgressTicker()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            syncFromController()
            val track = mediaItem?.mediaId?.let { trackRegistry[it] } ?: return
            scope.launch(Dispatchers.IO) {
                repository.recordTrackPlayed(track)
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            syncFromController()
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _playbackState.update { it.copy(shuffleEnabled = shuffleModeEnabled) }
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            _playbackState.update { it.copy(repeatMode = repeatMode) }
        }
    }

    init {
        connect()
        refreshAudioOutputs()
    }

    fun connect() {
        if (controllerFuture != null) return
        val token = SessionToken(context, ComponentName(context, ZunePlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future

        future.addListener(
            {
                runCatching {
                    val controller = future.get()
                    mediaController = controller
                    controller.addListener(playerListener)
                    syncFromController()
                    if (controller.isPlaying) startProgressTicker()
                }
            },
            MoreExecutors.directExecutor()
        )
    }

    fun playTracks(tracks: List<Track>, startIndex: Int = 0) {
        if (tracks.isEmpty()) return
        val controller = mediaController ?: run {
            connect()
            return
        }

        tracks.forEach { trackRegistry[it.id] = it }
        val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)
        val mediaItems = tracks.map(Track::toMediaItem)

        controller.setMediaItems(mediaItems, safeIndex, 0L)
        controller.prepare()
        controller.play()

        _playbackState.update {
            it.copy(
                queue = tracks,
                currentQueueIndex = safeIndex,
                currentTrack = tracks[safeIndex],
                durationMs = tracks[safeIndex].durationMs
            )
        }
    }

    fun addToQueue(track: Track) {
        val controller = mediaController ?: return
        trackRegistry[track.id] = track
        controller.addMediaItem(track.toMediaItem())
        _playbackState.update { state ->
            state.copy(queue = state.queue + track)
        }
    }

    fun playQueueIndex(index: Int) {
        val controller = mediaController ?: return
        if (index in 0 until controller.mediaItemCount) {
            controller.seekToDefaultPosition(index)
            controller.play()
        }
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) controller.pause() else controller.play()
    }

    fun seekTo(positionMs: Long) {
        val controller = mediaController ?: return
        val clamped = positionMs.coerceAtLeast(0L)
        controller.seekTo(clamped)
        _playbackState.update { it.copy(positionMs = clamped) }
    }

    fun skipNext() {
        mediaController?.seekToNextMediaItem()
    }

    fun skipPrevious() {
        val controller = mediaController ?: return
        if (controller.currentPosition > 4_000L) {
            controller.seekTo(0L)
        } else {
            controller.seekToPreviousMediaItem()
        }
    }

    fun toggleShuffle() {
        val controller = mediaController ?: return
        controller.shuffleModeEnabled = !controller.shuffleModeEnabled
    }

    fun cycleRepeatMode() {
        val controller = mediaController ?: return
        controller.repeatMode = when (controller.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun setVisualizerEnabled(enabled: Boolean) {
        fftAudioProcessor.isVisualizerEnabled = enabled
    }

    /**
     * Inspecciona salidas activas vía AudioManager (Bluetooth como Pixel Buds Pro, cable y altavoz).
     */
    fun refreshAudioOutputs() {
        val devices = audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS).orEmpty()
        val relevant = devices.filter { info ->
            info.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                info.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                info.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                info.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                info.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                info.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
        }

        val preferred = relevant.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                it.type == AudioDeviceInfo.TYPE_USB_HEADSET
        } ?: relevant.firstOrNull()

        val routes = relevant.map { dev ->
            val isBt = dev.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                dev.type == AudioDeviceInfo.TYPE_BLE_HEADSET
            val label = when {
                dev.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Altavoz del dispositivo"
                !dev.productName.isNullOrBlank() -> dev.productName.toString()
                isBt -> "Auriculares Bluetooth"
                else -> "Salida de audio"
            }
            AudioOutputRoute(
                id = dev.id,
                name = label,
                isBluetooth = isBt,
                isActive = dev.id == preferred?.id
            )
        }.distinctBy { it.name }

        val activeLabel = routes.firstOrNull { it.isActive }?.name ?: "Altavoz del dispositivo"
        _playbackState.update {
            it.copy(audioOutputs = routes, activeOutputName = activeLabel)
        }
    }

    fun selectAudioOutput(deviceId: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val target = audioManager?.availableCommunicationDevices?.firstOrNull { it.id == deviceId }
            if (target != null) {
                audioManager?.setCommunicationDevice(target)
            }
        }
        _playbackState.update { state ->
            val updated = state.audioOutputs.map { it.copy(isActive = it.id == deviceId) }
            val activeName = updated.firstOrNull { it.isActive }?.name ?: state.activeOutputName
            state.copy(audioOutputs = updated, activeOutputName = activeName)
        }
    }

    fun release() {
        stopProgressTicker()
        mediaController?.removeListener(playerListener)
        controllerFuture?.let(MediaController::releaseFuture)
        controllerFuture = null
        mediaController = null
    }

    private fun syncFromController() {
        val controller = mediaController ?: return
        val currentId = controller.currentMediaItem?.mediaId
        val activeTrack = currentId?.let { trackRegistry[it] }
        val duration = controller.duration.takeIf { it > 0L } ?: activeTrack?.durationMs ?: 0L

        _playbackState.update { state ->
            state.copy(
                currentTrack = activeTrack ?: state.currentTrack,
                isPlaying = controller.isPlaying,
                positionMs = controller.currentPosition.coerceAtLeast(0L),
                durationMs = duration,
                shuffleEnabled = controller.shuffleModeEnabled,
                repeatMode = controller.repeatMode,
                currentQueueIndex = controller.currentMediaItemIndex
            )
        }
    }

    private fun startProgressTicker() {
        if (progressJob?.isActive == true) return
        progressJob = scope.launch {
            while (isActive) {
                val controller = mediaController
                if (controller != null && controller.isPlaying) {
                    _playbackState.update { state ->
                        val dur = controller.duration.takeIf { it > 0L } ?: state.durationMs
                        state.copy(
                            positionMs = controller.currentPosition.coerceAtLeast(0L),
                            durationMs = dur
                        )
                    }
                }
                delay(250L)
            }
        }
    }

    private fun stopProgressTicker() {
        progressJob?.cancel()
        progressJob = null
    }
}
