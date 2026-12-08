package com.zune.player.ui.home

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.zune.player.domain.model.Album
import com.zune.player.domain.model.Playlist
import com.zune.player.domain.model.Track
import com.zune.player.playback.ZunePlaybackState
import com.zune.player.ui.theme.ZuneBrushes
import com.zune.player.ui.theme.ZuneColors

private enum class HomeFilterTab(val label: String) {
    MUSIC("Music"),
    ALBUM("Album"),
    ARTISTS("Artistas"),
    PLAYLISTS("Playlists")
}

@Composable
fun HomeScreen(
    inRotation: List<Album>,
    recentlyPlayed: List<Track>,
    localTracks: List<Track>,
    playlists: List<Playlist>,
    playbackState: ZunePlaybackState,
    visualizerEnabled: Boolean,
    onOpenSearch: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onPlayAlbum: (Album) -> Unit,
    onShuffleAll: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onDownloadOffline: (Track) -> Unit,
    onToggleVisualizer: (Boolean) -> Unit,
    onRescanLibrary: () -> Unit
) {
    var selectedFilter by remember { mutableStateOf(HomeFilterTab.MUSIC) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var menuTrack by remember { mutableStateOf<Track?>(null) }

    val displayTracks = remember(recentlyPlayed, localTracks) {
        recentlyPlayed.ifEmpty { localTracks }
    }
    val carouselState = rememberLazyListState()
    val activeCarouselIndex by remember {
        derivedStateOf { carouselState.firstVisibleItemIndex }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ZuneColors.Background)
            .statusBarsPadding()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 112.dp)
        ) {
            // 1. Header: Logo geométrico Zune + texto "zune" | Búsqueda y Ajustes
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ZuneGeometricLogo(modifier = Modifier.size(width = 24.dp, height = 28.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "zune",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraLight,
                                fontSize = 28.sp
                            ),
                            color = ZuneColors.TextPrimary
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircleIconAction(
                            onClick = onOpenSearch,
                            contentDescription = "Buscar música"
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = ZuneColors.TextPrimary)
                        }
                        CircleIconAction(
                            onClick = { showSettingsSheet = true },
                            contentDescription = "Ajustes y filtros"
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, tint = ZuneColors.TextPrimary)
                        }
                    }
                }
            }

            // 2. Chips de filtro: Music, Album, Artistas, Playlists
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(HomeFilterTab.entries) { tab ->
                        val active = tab == selectedFilter
                        Surface(
                            onClick = { selectedFilter = tab },
                            shape = CircleShape,
                            color = if (active) ZuneColors.MagentaDeep else ZuneColors.SurfaceSubtle
                        ) {
                            Text(
                                text = tab.label,
                                color = if (active) Color.White else ZuneColors.TextPrimary,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }

            if (selectedFilter == HomeFilterTab.PLAYLISTS) {
                item {
                    SectionHeaderRow(
                        title = "playlists",
                        trailingText = "${playlists.size} listas",
                        isMonospaceTrailing = true
                    )
                }
                items(playlists, key = { it.id }) { playlist ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(ZuneColors.SurfaceSubtle)
                            .clickable { onShuffleAll() }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TrackArtworkBox(uri = playlist.artworkUri, sizeDp = 50)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(playlist.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
                            Text(
                                "${playlist.trackIds.size} pistas · Híbrida",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            } else {
                // 3. Sección "en rotación"
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "en rotación",
                            style = MaterialTheme.typography.displaySmall
                        )
                        Text(
                            text = "Ver todo",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = ZuneColors.MagentaDeep,
                                fontWeight = FontWeight.SemiBold
                            ),
                            modifier = Modifier
                                .clickable { selectedFilter = HomeFilterTab.ALBUM }
                                .padding(vertical = 4.dp)
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                }

                // Carrusel horizontal de álbumes
                item {
                    LazyRow(
                        state = carouselState,
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(inRotation, key = { it.id }) { album ->
                            AlbumRotationCard(
                                album = album,
                                onPlay = { onPlayAlbum(album) }
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                }

                // Indicador de página gradiente + botón píldora "Aleatorio"
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val dotCount = inRotation.size.coerceIn(1, 5)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            repeat(dotCount) { idx ->
                                val isCurrent = idx == (activeCarouselIndex % dotCount)
                                Box(
                                    modifier = Modifier
                                        .height(5.dp)
                                        .width(if (isCurrent) 24.dp else 5.dp)
                                        .clip(CircleShape)
                                        .then(
                                            if (isCurrent) Modifier.background(ZuneBrushes.HorizontalProgress)
                                            else Modifier.background(ZuneColors.Divider)
                                        )
                                )
                            }
                        }

                        Surface(
                            onClick = onShuffleAll,
                            shape = CircleShape,
                            color = ZuneColors.SurfaceSubtle
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.Shuffle,
                                    contentDescription = null,
                                    tint = ZuneColors.MagentaDeep,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Aleatorio",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = ZuneColors.TextPrimary,
                                        fontWeight = FontWeight.Medium
                                    )
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }

                // 4. Sección "Escuchado recientemente"
                item {
                    SectionHeaderRow(
                        title = "Escuchado recientemente",
                        trailingText = "${displayTracks.size} pistas",
                        isMonospaceTrailing = true
                    )
                    Spacer(Modifier.height(8.dp))
                }

                items(displayTracks, key = { it.id }) { track ->
                    val isCurrent = playbackState.currentTrack?.id == track.id
                    RecentTrackItemRow(
                        track = track,
                        isActive = isCurrent,
                        isPlaying = isCurrent && playbackState.isPlaying,
                        onClick = { onPlayTrack(track, displayTracks) },
                        onMoreClick = { menuTrack = track }
                    )
                }
            }
        }

        // 5. Mini-reproductor flotante inferior
        playbackState.currentTrack?.let { current ->
            FloatingMiniPlayer(
                track = current,
                isPlaying = playbackState.isPlaying,
                progress = if (playbackState.durationMs > 0L) {
                    (playbackState.positionMs.toFloat() / playbackState.durationMs).coerceIn(0f, 1f)
                } else 0f,
                onClick = onOpenNowPlaying,
                onToggleFavorite = { onToggleFavorite(current) },
                onTogglePlayPause = onTogglePlayPause,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }

    // Menú de 3 puntos de pista
    menuTrack?.let { track ->
        ModalBottomSheet(
            onDismissRequest = { menuTrack = null },
            containerColor = ZuneColors.Background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text(track.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Text("${track.artist} · ${track.album}", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = ZuneColors.Divider)

                SheetActionRow(
                    icon = Icons.Rounded.QueueMusic,
                    label = "Agregar a la cola",
                    onClick = {
                        onAddToQueue(track)
                        menuTrack = null
                    }
                )
                SheetActionRow(
                    icon = Icons.Rounded.Download,
                    label = if (track.isDownloadedOffline) "Disponible offline" else "Descargar para offline",
                    onClick = {
                        onDownloadOffline(track)
                        menuTrack = null
                    }
                )

                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ZuneColors.SurfaceSubtle,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text("Información de audio", style = MaterialTheme.typography.labelSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${track.source.name} · ${track.formatInfo.formattedSummary}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ZuneColors.TextPrimary
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }

    // Hoja de Ajustes (incluye interruptor de ahorro de batería del visualizador Zune)
    if (showSettingsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSettingsSheet = false },
            containerColor = ZuneColors.Background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text("Ajustes de Zune", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(16.dp))

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ZuneColors.SurfaceSubtle,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Visualizador reactivo Zune", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Desactívalo para ahorrar batería en Now Playing",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Switch(
                            checked = visualizerEnabled,
                            onCheckedChange = onToggleVisualizer,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = ZuneColors.MagentaDeep
                            )
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Surface(
                    onClick = {
                        onRescanLibrary()
                        showSettingsSheet = false
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = ZuneColors.TextPrimary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Reescanear biblioteca local (MediaStore)",
                        color = Color.White,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(vertical = 14.dp, horizontal = 16.dp)
                    )
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun AlbumRotationCard(album: Album, onPlay: () -> Unit) {
    Column(
        modifier = Modifier
            .width(156.dp)
            .clickable(onClick = onPlay)
    ) {
        Box(
            modifier = Modifier
                .size(156.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(ZuneColors.SurfaceSubtle)
        ) {
            AsyncImage(
                model = album.artworkUri,
                contentDescription = album.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Surface(
                onClick = onPlay,
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
                    .size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Reproducir ${album.title}",
                        tint = ZuneColors.MagentaDeep,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = album.title,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = listOfNotNull(album.artist, album.year?.toString()).joinToString(" · "),
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun RecentTrackItemRow(
    track: Track,
    isActive: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 3.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (isActive) ZuneColors.ActiveTint else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TrackArtworkBox(uri = track.artworkUri, sizeDp = 46)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (isActive) ZuneColors.MagentaDeep else ZuneColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${track.artist} · ${track.album}",
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (isActive) {
            AnimatedEqualizerBars(isPlaying = isPlaying)
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = formatDurationMs(track.durationMs),
            style = MaterialTheme.typography.labelMedium
        )
        if (!isActive) {
            IconButton(onClick = onMoreClick, modifier = Modifier.size(32.dp)) {
                Icon(
                    Icons.Default.MoreVert,
                    contentDescription = "Opciones",
                    tint = ZuneColors.TextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun FloatingMiniPlayer(
    track: Track,
    isPlaying: Boolean,
    progress: Float,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onTogglePlayPause: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = 10.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TrackArtworkBox(uri = track.artworkUri, sizeDp = 42)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (track.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favorito",
                        tint = ZuneColors.MagentaDeep
                    )
                }
                Surface(
                    onClick = onTogglePlayPause,
                    shape = CircleShape,
                    color = ZuneColors.MagentaDeep,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pausar" else "Reproducir",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            // Barra de progreso ultrafina con gradiente Zune
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(ZuneColors.Divider)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .fillMaxHeight()
                        .background(ZuneBrushes.HorizontalProgress)
                )
            }
        }
    }
}

@Composable
private fun AnimatedEqualizerBars(isPlaying: Boolean) {
    val transition = rememberInfiniteTransition(label = "eq")
    val bar1 by transition.animateFloat(
        0.25f, 1f,
        infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "b1"
    )
    val bar2 by transition.animateFloat(
        0.95f, 0.3f,
        infiniteRepeatable(tween(340), RepeatMode.Reverse),
        label = "b2"
    )
    val bar3 by transition.animateFloat(
        0.35f, 0.9f,
        infiniteRepeatable(tween(500), RepeatMode.Reverse),
        label = "b3"
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(14.dp)
    ) {
        listOf(bar1, bar2, bar3).forEachIndexed { i, fraction ->
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .fillMaxHeight(if (isPlaying) fraction else 0.35f)
                    .clip(CircleShape)
                    .background(if (i == 2) ZuneColors.Orange else ZuneColors.Magenta)
            )
        }
    }
}

@Composable
fun ZuneGeometricLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val sx = size.width / 64f
        val sy = size.height / 76f
        val brush = ZuneBrushes.PrimaryDiagonal
        val outer = Path().apply {
            moveTo(32f * sx, 4f * sy)
            lineTo(57f * sx, 18.5f * sy)
            lineTo(32f * sx, 38f * sy)
            lineTo(57f * sx, 57.5f * sy)
            lineTo(32f * sx, 72f * sy)
            lineTo(7f * sx, 57.5f * sy)
            lineTo(32f * sx, 38f * sy)
            lineTo(7f * sx, 18.5f * sy)
            close()
        }
        drawPath(
            outer,
            brush = brush,
            style = Stroke(width = 5f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawLine(brush, Offset(32f * sx, 4f * sy), Offset(32f * sx, 72f * sy), strokeWidth = 4.2f * sx)
        drawCircle(brush = brush, radius = 4.2f * sx, center = Offset(32f * sx, 38f * sy))
    }
}

@Composable
private fun CircleIconAction(
    onClick: () -> Unit,
    contentDescription: String,
    content: @Composable () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = ZuneColors.SurfaceSubtle,
        modifier = Modifier.size(40.dp)
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    trailingText: String,
    isMonospaceTrailing: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        Text(
            text = trailingText,
            style = if (isMonospaceTrailing) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun TrackArtworkBox(uri: String?, sizeDp: Int) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(ZuneColors.SurfaceSubtle)
    ) {
        AsyncImage(
            model = uri,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun SheetActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = ZuneColors.MagentaDeep, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
    }
}

fun formatDurationMs(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
    val mins = totalSeconds / 60
    val secs = totalSeconds % 60
    return "%02d:%02d".format(mins, secs)
}
