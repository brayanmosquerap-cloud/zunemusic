package com.zune.player

import android.Manifest
import android.app.SearchManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.zune.player.ui.ZuneViewModel
import com.zune.player.ui.home.HomeScreen
import com.zune.player.ui.nowplaying.NowPlayingScreen
import com.zune.player.ui.search.SearchScreen
import com.zune.player.ui.theme.ZuneTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.WHITE, Color.WHITE),
            navigationBarStyle = SystemBarStyle.light(Color.WHITE, Color.WHITE)
        )

        val initialVoiceQuery = intent
            ?.takeIf { it.action == "android.media.action.MEDIA_PLAY_FROM_SEARCH" }
            ?.getStringExtra(SearchManager.QUERY)

        setContent {
            ZuneTheme {
                ZuneAppRoot(
                    activity = this,
                    initialSearchQuery = initialVoiceQuery
                )
            }
        }
    }
}

@Composable
private fun ZuneAppRoot(
    activity: ComponentActivity,
    initialSearchQuery: String?,
    viewModel: ZuneViewModel = hiltViewModel()
) {
    val navController = rememberNavController()

    val inRotation by viewModel.inRotation.collectAsStateWithLifecycle()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsStateWithLifecycle()
    val localTracks by viewModel.localTracks.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val spectrum by viewModel.spectrumFlow.collectAsStateWithLifecycle()
    val visualizerEnabled by viewModel.visualizerEnabled.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchScope by viewModel.searchScope.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val isSearching by viewModel.isSearching.collectAsStateWithLifecycle()

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val permissionsToRequest = buildList {
        add(audioPermission)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            add(Manifest.permission.BLUETOOTH_CONNECT)
        }
    }.toTypedArray()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val hasAudio = grants[audioPermission] == true ||
            ContextCompat.checkSelfPermission(activity, audioPermission) == PackageManager.PERMISSION_GRANTED
        viewModel.onPermissionsResult(audioGranted = hasAudio)
    }

    LaunchedEffect(Unit) {
        val alreadyGranted = ContextCompat.checkSelfPermission(
            activity,
            audioPermission
        ) == PackageManager.PERMISSION_GRANTED

        if (alreadyGranted) {
            viewModel.onPermissionsResult(audioGranted = true)
        } else {
            permissionLauncher.launch(permissionsToRequest)
        }

        if (!initialSearchQuery.isNullOrBlank()) {
            viewModel.updateSearchQuery(initialSearchQuery)
            navController.navigate("search")
        }
    }

    NavHost(navController = navController, startDestination = "home") {
        composable("home") {
            HomeScreen(
                inRotation = inRotation,
                recentlyPlayed = recentlyPlayed,
                localTracks = localTracks,
                playlists = playlists,
                playbackState = playbackState,
                visualizerEnabled = visualizerEnabled,
                onOpenSearch = { navController.navigate("search") },
                onOpenNowPlaying = { navController.navigate("now_playing") },
                onPlayTrack = { track, queue -> viewModel.playTrack(track, queue) },
                onPlayAlbum = viewModel::playAlbum,
                onShuffleAll = viewModel::shuffleAll,
                onTogglePlayPause = viewModel::togglePlayPause,
                onToggleFavorite = viewModel::toggleFavorite,
                onAddToQueue = viewModel::addToQueue,
                onDownloadOffline = viewModel::downloadTrackOffline,
                onToggleVisualizer = viewModel::setVisualizerEnabled,
                onRescanLibrary = viewModel::syncLocalLibrary
            )
        }

        composable("now_playing") {
            NowPlayingScreen(
                playbackState = playbackState,
                spectrum = spectrum,
                visualizerEnabled = visualizerEnabled,
                onBack = { navController.popBackStack() },
                onTogglePlayPause = viewModel::togglePlayPause,
                onSeekTo = viewModel::seekTo,
                onSkipNext = viewModel::skipNext,
                onSkipPrevious = viewModel::skipPrevious,
                onToggleShuffle = viewModel::toggleShuffle,
                onCycleRepeat = viewModel::cycleRepeatMode,
                onToggleFavorite = viewModel::toggleFavorite,
                onSelectOutput = viewModel::selectAudioOutput,
                onRefreshOutputs = viewModel::refreshAudioOutputs,
                onPlayQueueIndex = viewModel::playQueueIndex
            )
        }

        composable("search") {
            SearchScreen(
                query = searchQuery,
                scope = searchScope,
                results = searchResults,
                isSearching = isSearching,
                onQueryChange = viewModel::updateSearchQuery,
                onScopeChange = viewModel::updateSearchScope,
                onBack = { navController.popBackStack() },
                onTrackClick = { track, list ->
                    viewModel.playTrack(track, list)
                    navController.navigate("now_playing")
                }
            )
        }
    }
}
