package com.zune.player.ui.nowplaying

import android.graphics.BlurMaskFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zune.player.ui.theme.ZuneColors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Visualizador de Audio Reactivo estilo Zune clásico para el borde inferior de Now Playing.
 *
 * - Conectado a `ZuneFftAudioProcessor.spectrumFlow` (24 bandas normalizadas [0f..1f]).
 * - Dibuja 3 capas de curvas de Bézier suavizadas con gradiente Zune (#E91E63 -> #FF7043)
 *   y glow difuminado (BlurMaskFilter compatible con API 26+) fundiéndose hacia blanco puro.
 * - Al pausar o desactivar el interruptor en Ajustes, desciende suavemente con `animateFloatAsState`.
 */
@Composable
fun ZuneReactiveVisualizer(
    spectrum: FloatArray,
    isPlaying: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 88.dp
) {
    // Descenso y aparición fluidos al pausar, reanudar o alternar ahorro de batería
    val visibilityEnvelope by animateFloatAsState(
        targetValue = if (isPlaying && enabled) 1f else 0f,
        animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
        label = "zuneVisualizerEnvelope"
    )

    // Fase continua sutil para que las crestas fluyan orgánicamente incluso en pasajes suaves
    val infiniteTransition = rememberInfiniteTransition(label = "zuneVisualizerDrift")
    val driftPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "zuneDriftPhase"
    )

    val outerGlowPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            maskFilter = BlurMaskFilter(34f, BlurMaskFilter.Blur.NORMAL)
        }
    }
    val midWavePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            maskFilter = BlurMaskFilter(16f, BlurMaskFilter.Blur.NORMAL)
        }
    }
    val bassCorePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            maskFilter = BlurMaskFilter(7f, BlurMaskFilter.Blur.NORMAL)
        }
    }

    val wavePath = remember { Path() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        if (visibilityEnvelope > 0.004f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@Canvas

                // Energía media de graves (bandas 0..7) y medios (bandas 8..19)
                val bassEnergy = averageBands(spectrum, 0, 8)
                val midEnergy = averageBands(spectrum, 8, 20)

                drawIntoCanvas { canvas ->
                    val native = canvas.nativeCanvas

                    // Capa 1: Resplandor ambiental amplio (glow superior)
                    buildBezierWavePath(
                        path = wavePath,
                        width = w,
                        height = h,
                        spectrum = spectrum,
                        envelope = visibilityEnvelope,
                        maxHeightRatio = 0.84f,
                        energyBoost = 0.35f + bassEnergy * 0.65f,
                        phase = driftPhase,
                        centerBias = 0.52f
                    )
                    outerGlowPaint.alpha = (135 * visibilityEnvelope).toInt().coerceIn(0, 255)
                    outerGlowPaint.shader = LinearGradient(
                        0f, h, w, h * 0.25f,
                        intArrayOf(
                            ZuneColors.Magenta.toArgb(),
                            ZuneColors.Orange.toArgb(),
                            ZuneColors.OrangeWarm.toArgb()
                        ),
                        floatArrayOf(0f, 0.55f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    native.drawPath(wavePath.asAndroidPath(), outerGlowPaint)

                    // Capa 2: Onda intermedia reactiva a frecuencias medias
                    buildBezierWavePath(
                        path = wavePath,
                        width = w,
                        height = h,
                        spectrum = spectrum,
                        envelope = visibilityEnvelope,
                        maxHeightRatio = 0.66f,
                        energyBoost = 0.28f + midEnergy * 0.72f,
                        phase = driftPhase + 1.4f,
                        centerBias = 0.56f
                    )
                    midWavePaint.alpha = (165 * visibilityEnvelope).toInt().coerceIn(0, 255)
                    midWavePaint.shader = LinearGradient(
                        0f, h, w, h * 0.35f,
                        intArrayOf(
                            ZuneColors.MagentaMid.toArgb(),
                            ZuneColors.Coral.toArgb(),
                            ZuneColors.Orange.toArgb()
                        ),
                        floatArrayOf(0f, 0.5f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    native.drawPath(wavePath.asAndroidPath(), midWavePaint)

                    // Capa 3: Núcleo de graves pegado al borde inferior
                    buildBezierWavePath(
                        path = wavePath,
                        width = w,
                        height = h,
                        spectrum = spectrum,
                        envelope = visibilityEnvelope,
                        maxHeightRatio = 0.44f,
                        energyBoost = 0.32f + bassEnergy * 0.68f,
                        phase = driftPhase * 1.3f + 2.6f,
                        centerBias = 0.48f
                    )
                    bassCorePaint.alpha = (205 * visibilityEnvelope).toInt().coerceIn(0, 255)
                    bassCorePaint.shader = LinearGradient(
                        0f, h, w, h * 0.5f,
                        intArrayOf(
                            ZuneColors.Magenta.toArgb(),
                            ZuneColors.Coral.toArgb(),
                            ZuneColors.OrangeWarm.toArgb()
                        ),
                        floatArrayOf(0f, 0.52f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    native.drawPath(wavePath.asAndroidPath(), bassCorePaint)
                }

                // Fundido superior delicado hacia el blanco puro (#FFFFFF) de Now Playing
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(ZuneColors.Background, Color.Transparent),
                        startY = 0f,
                        endY = h * 0.34f
                    )
                )
            }
        }
    }
}

private fun averageBands(spectrum: FloatArray, start: Int, endExclusive: Int): Float {
    if (spectrum.isEmpty()) return 0f
    val from = start.coerceIn(0, spectrum.lastIndex)
    val to = endExclusive.coerceIn(from + 1, spectrum.size)
    var sum = 0f
    for (i in from until to) {
        sum += spectrum[i]
    }
    return (sum / (to - from)).coerceIn(0f, 1f)
}

private fun buildBezierWavePath(
    path: Path,
    width: Float,
    height: Float,
    spectrum: FloatArray,
    envelope: Float,
    maxHeightRatio: Float,
    energyBoost: Float,
    phase: Float,
    centerBias: Float
) {
    path.reset()
    val segments = 14
    val stepX = width / segments
    val xs = FloatArray(segments + 1)
    val ys = FloatArray(segments + 1)

    for (i in 0..segments) {
        val t = i.toFloat() / segments
        // Ventana de campana suave para atenuar delicadamente los extremos laterales
        val dist = (t - centerBias) / 0.45f
        val bell = exp((-dist * dist * 1.35f).toDouble()).toFloat()

        val bandIdx = if (spectrum.isNotEmpty()) {
            (t * (spectrum.size - 1)).toInt().coerceIn(0, spectrum.lastIndex)
        } else 0
        val bandMag = if (spectrum.isNotEmpty()) spectrum[bandIdx] else 0f

        val organicRipple = 0.22f + 0.16f * sin(t * PI * 3.4 + phase).toFloat()
        val normalizedAmp = (organicRipple + bandMag * 0.78f) * energyBoost
        val pixelAmp = (normalizedAmp * height * maxHeightRatio * (0.2f + 0.85f * bell) * envelope)
            .coerceIn(0f, height * 0.92f)

        xs[i] = i * stepX
        ys[i] = height - pixelAmp
    }

    path.moveTo(0f, height + 8f)
    path.lineTo(xs[0], ys[0])

    for (i in 0 until segments) {
        val cpX = (xs[i] + xs[i + 1]) * 0.5f
        path.cubicTo(
            cpX, ys[i],
            cpX, ys[i + 1],
            xs[i + 1], ys[i + 1]
        )
    }

    path.lineTo(width, height + 8f)
    path.close()
}
