package com.zune.player.ui.nowplaying

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import coil3.compose.AsyncImage
import com.zune.player.domain.model.Track
import com.zune.player.playback.ZunePlaybackState
import com.zune.player.ui.home.formatDurationMs
import com.zune.player.ui.theme.ZuneBrushes
import com.zune.player.ui.theme.ZuneColors

@Composable
fun NowPlayingScreen(
    playbackState: ZunePlaybackState,
    spectrum: FloatArray,
    visualizerEnabled: Boolean,
    onBack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onSelectOutput: (Int) -> Unit,
    onRefreshOutputs: () -> Unit,
    onPlayQueueIndex: (Int) -> Unit
) {
    var showOutputSheet by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }

    val track = playbackState.currentTrack
    val progress = if (playbackState.durationMs > 0L) {
        (playbackState.positionMs.toFloat() / playbackState.durationMs).coerceIn(0f, 1f)
    } else 0f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ZuneColors.Background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Mitad superior: carátula a pantalla completa con fade suave hacia blanco puro
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.54f)
                    .background(Color(0xFF18181B))
            ) {
                AsyncImage(
                    model = track?.artworkUri,
                    contentDescription = track?.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Degradado inferior hacia #FFFFFF
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.72f),
                                    ZuneColors.Background
                                )
                            )
                        )
                )

                // Botón circular blanco de retroceso en la esquina superior derecha
                Surface(
                    onClick = onBack,
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.95f),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(16.dp)
                        .size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Volver",
                            tint = ZuneColors.TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // 2. Zona de metadatos, barra de progreso y controles
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Título Thin/ExtraLight + Artista · Álbum + Corazón circular
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track?.title ?: "Sin reproducción",
                            style = MaterialTheme.typography.displaySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = track?.let { "${it.artist} · ${it.album}" } ?: "Selecciona una pista",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Surface(
                        onClick = { track?.let(onToggleFavorite) },
                        shape = CircleShape,
                        color = Color.White,
                        shadowElevation = 5.dp,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (track?.isFavorite == true) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Favorito",
                                tint = ZuneColors.Magenta,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Barra de progreso interactiva con gradiente Zune + tiempos Monospace
                Column(modifier = Modifier.fillMaxWidth()) {
                    ZuneGradientSeekBar(
                        progress = progress,
                        onSeekFraction = { fraction ->
                            if (playbackState.durationMs > 0L) {
                                onSeekTo((fraction * playbackState.durationMs).toLong())
                            }
                        }
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatDurationMs(playbackState.positionMs),
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            text = formatDurationMs(playbackState.durationMs),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                // Controles principales: Aleatorio, Anterior, Play/Pausa gradiente, Siguiente, Repetir
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val shuffleBg = if (playbackState.shuffleEnabled) ZuneColors.ActiveTint else Color.Transparent
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(shuffleBg)
                            .clickable(onClick = onToggleShuffle),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Aleatorio",
                            tint = if (playbackState.shuffleEnabled) ZuneColors.MagentaDeep else ZuneColors.TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(onClick = onSkipPrevious, modifier = Modifier.size(46.dp)) {
                        Icon(
                            imageVector = Icons.Default.SkipPrevious,
                            contentDescription = "Anterior",
                            tint = ZuneColors.TextPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    // Botón central Play/Pausa con gradiente Zune y sombra difusa
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .shadow(
                                elevation = 14.dp,
                                shape = CircleShape,
                                ambientColor = ZuneColors.Magenta,
                                spotColor = ZuneColors.Orange
                            )
                            .clip(CircleShape)
                            .background(ZuneBrushes.PrimaryDiagonal)
                            .clickable(onClick = onTogglePlayPause),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (playbackState.isPlaying) "Pausar" else "Reproducir",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    IconButton(onClick = onSkipNext, modifier = Modifier.size(46.dp)) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = "Siguiente",
                            tint = ZuneColors.TextPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    val repeatActive = playbackState.repeatMode != Player.REPEAT_MODE_OFF
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(if (repeatActive) ZuneColors.ActiveTint else Color.Transparent)
                            .clickable(onClick = onCycleRepeat),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (playbackState.repeatMode == Player.REPEAT_MODE_ONE) {
                                Icons.Rounded.RepeatOne
                            } else {
                                Icons.Rounded.Repeat
                            },
                            contentDescription = "Repetir",
                            tint = if (repeatActive) ZuneColors.MagentaDeep else ZuneColors.TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Barra inferior: Píldora de salida de audio + Botón circular de Cola
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 52.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        onClick = {
                            onRefreshOutputs()
                            showOutputSheet = true
                        },
                        shape = CircleShape,
                        color = ZuneColors.SurfaceSubtle
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(ZuneBrushes.PrimaryDiagonal),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Headphones,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = playbackState.activeOutputName,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = ZuneColors.TextPrimary
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        onClick = { showQueueSheet = true },
                        shape = CircleShape,
                        color = ZuneColors.SurfaceSubtle,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.QueueMusic,
                                contentDescription = "Cola de reproducción",
                                tint = ZuneColors.TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Visualizador de Audio Reactivo estilo Zune clásico en el borde inferior
        ZuneReactiveVisualizer(
            spectrum = spectrum,
            isPlaying = playbackState.isPlaying,
            enabled = visualizerEnabled,
            height = 84.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
        )
    }

    // Hoja de selector de salida de audio (AudioManager / Bluetooth)
    if (showOutputSheet) {
        ModalBottomSheet(
            onDismissRequest = { showOutputSheet = false },
            containerColor = ZuneColors.Background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text("Salida de audio", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                playbackState.audioOutputs.forEach { route ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (route.isActive) ZuneColors.ActiveTint else Color.Transparent)
                            .clickable {
                                onSelectOutput(route.id)
                                showOutputSheet = false
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (route.isBluetooth) Icons.Rounded.Headphones else Icons.Rounded.Speaker,
                            contentDescription = null,
                            tint = if (route.isActive) ZuneColors.MagentaDeep else ZuneColors.TextSecondary
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = route.name,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (route.isActive) ZuneColors.MagentaDeep else ZuneColors.TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        if (route.isActive) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = ZuneColors.MagentaDeep)
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }

    // Hoja de Cola de reproducción
    if (showQueueSheet) {
        ModalBottomSheet(
            onDismissRequest = { showQueueSheet = false },
            containerColor = ZuneColors.Background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Cola de reproducción", style = MaterialTheme.typography.titleMedium)
                    Text("${playbackState.queue.size} pistas", style = MaterialTheme.typography.labelMedium)
                }
                Spacer(Modifier.height(12.dp))
                LazyColumn(modifier = Modifier.height(320.dp)) {
                    itemsIndexed(playbackState.queue) { index, item ->
                        val active = index == playbackState.currentQueueIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) ZuneColors.ActiveTint else Color.Transparent)
                                .clickable {
                                    onPlayQueueIndex(index)
                                    showQueueSheet = false
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (active) ZuneColors.MagentaDeep else ZuneColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${item.artist} · ${item.formatInfo.codecLabel}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1
                                )
                            }
                            Text(formatDurationMs(item.durationMs), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun ZuneGradientSeekBar(
    progress: Float,
    onSeekFraction: (Float) -> Unit
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(26.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onSeekFraction((offset.x / size.width).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    onSeekFraction((change.position.x / size.width).coerceIn(0f, 1f))
                }
            }
    ) {
        val trackHeight = 4.5.dp.toPx()
        val cy = size.height / 2f
        val topY = cy - trackHeight / 2f
        val radius = CornerRadius(trackHeight / 2f, trackHeight / 2f)

        // Fondo gris suave
        drawRoundRect(
            color = ZuneColors.Divider,
            topLeft = Offset(0f, topY),
            size = Size(size.width, trackHeight),
            cornerRadius = radius
        )

        // Progreso con gradiente Zune
        val fillWidth = (size.width * progress).coerceIn(0f, size.width)
        if (fillWidth > 0f) {
            drawRoundRect(
                brush = ZuneBrushes.HorizontalProgress,
                topLeft = Offset(0f, topY),
                size = Size(fillWidth, trackHeight),
                cornerRadius = radius
            )
        }

        // Thumb circular blanco con anillo magenta
        val thumbX = fillWidth.coerceIn(7.dp.toPx(), size.width - 7.dp.toPx())
        drawCircle(color = ZuneColors.Magenta, radius = 7.dp.toPx(), center = Offset(thumbX, cy))
        drawCircle(color = Color.White, radius = 4.5.dp.toPx(), center = Offset(thumbX, cy))
    }
}
