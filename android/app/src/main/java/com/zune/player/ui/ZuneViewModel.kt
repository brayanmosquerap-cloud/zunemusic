package com.zune.player.ui

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zune.player.data.remote.ytmusic.YouTubeMusicClient
import com.zune.player.data.repository.HybridMusicRepository
import com.zune.player.data.repository.SearchScope
import com.zune.player.domain.model.Album
import com.zune.player.domain.model.AudioSource
import com.zune.player.domain.model.Playlist
import com.zune.player.domain.model.Track
import com.zune.player.playback.ZuneDownloadService
import com.zune.player.playback.ZunePlaybackState
import com.zune.player.playback.ZunePlayerController
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

private val Context.zuneSettingsDataStore by preferencesDataStore(name = "zune_settings")

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class ZuneViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val repository: HybridMusicRepository,
    private val playerController: ZunePlayerController,
    private val ytMusicClient: YouTubeMusicClient
) : ViewModel() {

    private val visualizerKey = booleanPreferencesKey("visualizer_enabled")

    val playbackState: StateFlow<ZunePlaybackState> = playerController.playbackState
    val spectrumFlow: StateFlow<FloatArray> = playerController.spectrumFlow

    val inRotation: StateFlow<List<Album>> = repository.observeInRotation()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recentlyPlayed: StateFlow<List<Track>> = repository.observeRecentlyPlayed()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val localTracks: StateFlow<List<Track>> = repository.observeLocalLibrary()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val playlists: StateFlow<List<Playlist>> = repository.observePlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val visualizerEnabled: StateFlow<Boolean> = appContext.zuneSettingsDataStore.data
        .map { prefs -> prefs[visualizerKey] ?: true }
        .onEach { enabled -> playerController.setVisualizerEnabled(enabled) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    private val _audioPermissionGranted = MutableStateFlow(false)
    val audioPermissionGranted: StateFlow<Boolean> = _audioPermissionGranted.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchScope = MutableStateFlow(SearchScope.HYBRID)
    val searchScope: StateFlow<SearchScope> = _searchScope.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    val searchResults: StateFlow<List<Track>> = combine(
        _searchQuery.debounce(320L),
        _searchScope
    ) { query, scope -> query.trim() to scope }
        .flatMapLatest { (query, scope) ->
            if (query.isEmpty()) {
                _isSearching.value = false
                flowOf(emptyList())
            } else {
                _isSearching.value = true
                repository.search(query, scope).onEach { _isSearching.value = false }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun onPermissionsResult(audioGranted: Boolean) {
        _audioPermissionGranted.value = audioGranted
        if (audioGranted) {
            syncLocalLibrary()
        }
        playerController.refreshAudioOutputs()
    }

    fun syncLocalLibrary() {
        viewModelScope.launch {
            runCatching { repository.syncLocalLibrary() }
        }
    }

    fun playTrack(track: Track, queueContext: List<Track> = emptyList()) {
        val list = queueContext.ifEmpty {
            (recentlyPlayed.value + localTracks.value).distinctBy { it.id }.ifEmpty { listOf(track) }
        }
        val idx = list.indexOfFirst { it.id == track.id }.takeIf { it >= 0 } ?: 0
        val finalQueue = if (list.any { it.id == track.id }) list else listOf(track) + list
        playerController.playTracks(finalQueue, idx)
    }

    fun playAlbum(album: Album) {
        val pool = (recentlyPlayed.value + localTracks.value).distinctBy { it.id }
        val albumTracks = pool.filter {
            it.albumId == album.id || (it.album == album.title && it.artist == album.artist)
        }
        if (albumTracks.isNotEmpty()) {
            playerController.playTracks(albumTracks, 0)
        }
    }

    fun shuffleAll() {
        val pool = (recentlyPlayed.value + localTracks.value).distinctBy { it.id }
        if (pool.isEmpty()) return
        val shuffled = pool.shuffled()
        playerController.playTracks(shuffled, 0)
    }

    fun togglePlayPause() = playerController.togglePlayPause()
    fun seekTo(positionMs: Long) = playerController.seekTo(positionMs)
    fun skipNext() = playerController.skipNext()
    fun skipPrevious() = playerController.skipPrevious()
    fun toggleShuffle() = playerController.toggleShuffle()
    fun cycleRepeatMode() = playerController.cycleRepeatMode()
    fun addToQueue(track: Track) = playerController.addToQueue(track)
    fun playQueueIndex(index: Int) = playerController.playQueueIndex(index)
    fun refreshAudioOutputs() = playerController.refreshAudioOutputs()
    fun selectAudioOutput(deviceId: Int) = playerController.selectAudioOutput(deviceId)

    fun toggleFavorite(track: Track) {
        viewModelScope.launch {
            repository.toggleFavorite(track)
        }
    }

    fun downloadTrackOffline(track: Track) {
        if (track.source == AudioSource.LOCAL) return
        viewModelScope.launch {
            runCatching {
                val videoId = track.contentUri.removePrefix("ytm://")
                val resolved = ytMusicClient.resolveAudioStream(videoId)
                ZuneDownloadService.enqueueDownload(
                    context = appContext,
                    trackId = track.id,
                    streamUrl = resolved.url,
                    title = track.title
                )
                repository.markDownloadedOffline(track, downloaded = true)
            }
        }
    }

    fun setVisualizerEnabled(enabled: Boolean) {
        playerController.setVisualizerEnabled(enabled)
        viewModelScope.launch {
            appContext.zuneSettingsDataStore.edit { prefs ->
                prefs[visualizerKey] = enabled
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateSearchScope(scope: SearchScope) {
        _searchScope.value = scope
    }
}
