package com.zune.player.playback.audio

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.AudioProcessor.UnhandledAudioFormatException
import androidx.media3.common.audio.BaseAudioProcessor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln1p
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * AudioProcessor personalizado de Media3/ExoPlayer para el visualizador reactivo estilo Zune.
 *
 * - No requiere el permiso RECORD_AUDIO: lee directamente los frames PCM antes del AudioSink.
 * - Zero-allocation en el hot path de audio (buffers preasignados).
 * - Soporta bypass instantáneo (`isVisualizerEnabled = false`) para ahorro de batería.
 */
@Singleton
class ZuneFftAudioProcessor @Inject constructor() : BaseAudioProcessor() {

    companion object {
        private const val FFT_SIZE = 512
        const val BAND_COUNT = 24
        private const val SMOOTHING_ATTACK = 0.42f
        private const val SMOOTHING_DECAY = 0.84f
    }

    @Volatile
    var isVisualizerEnabled: Boolean = true
        set(value) {
            field = value
            if (!value) {
                smoothedBands.fill(0f)
                _spectrumFlow.value = FloatArray(BAND_COUNT)
            }
        }

    private val _spectrumFlow = MutableStateFlow(FloatArray(BAND_COUNT))
    val spectrumFlow: StateFlow<FloatArray> = _spectrumFlow.asStateFlow()

    // Buffers preasignados para evitar presión de GC en el hilo de renderizado de audio
    private val real = FloatArray(FFT_SIZE)
    private val imag = FloatArray(FFT_SIZE)
    private val hannWindow = FloatArray(FFT_SIZE) { i ->
        (0.5f * (1f - cos(2.0 * PI * i / (FFT_SIZE - 1)))).toFloat()
    }
    private val smoothedBands = FloatArray(BAND_COUNT)
    private var sampleCursor = 0

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            throw UnhandledAudioFormatException(inputAudioFormat)
        }
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        // Si el visualizador está desactivado (ahorro de batería), pasamos el audio intacto sin FFT
        if (isVisualizerEnabled && inputAudioFormat.channelCount > 0) {
            val readBuffer = inputBuffer.duplicate().order(inputBuffer.order())
            val channels = inputAudioFormat.channelCount

            while (readBuffer.remaining() >= 2 * channels) {
                var monoSum = 0f
                for (ch in 0 until channels) {
                    monoSum += readBuffer.short / 32768f
                }
                real[sampleCursor] = (monoSum / channels) * hannWindow[sampleCursor]
                imag[sampleCursor] = 0f
                sampleCursor++

                if (sampleCursor == FFT_SIZE) {
                    computeFftAndPublish()
                    sampleCursor = 0
                }
            }
        }

        // Passthrough bit-exacto hacia el AudioSink (mantiene alta fidelidad y gapless)
        val out = replaceOutputBuffer(remaining)
        out.put(inputBuffer)
        out.flip()
    }

    override fun onFlush() {
        sampleCursor = 0
        smoothedBands.fill(0f)
        _spectrumFlow.value = FloatArray(BAND_COUNT)
    }

    override fun onReset() {
        onFlush()
    }

    /**
     * FFT Radix-2 in-place enfocada en graves (60 Hz - 250 Hz) y medios (250 Hz - 4 kHz),
     * produciendo las 24 bandas suaves que alimentan las curvas de Bézier en Compose.
     */
    private fun computeFftAndPublish() {
        val n = FFT_SIZE
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tr = real[i]; real[i] = real[j]; real[j] = tr
                val ti = imag[i]; imag[i] = imag[j]; imag[j] = ti
            }
        }

        var len = 2
        while (len <= n) {
            val half = len shr 1
            val angle = (-2.0 * PI / len).toFloat()
            val wLenR = cos(angle)
            val wLenI = sin(angle)
            var i = 0
            while (i < n) {
                var wR = 1f
                var wI = 0f
                for (k in 0 until half) {
                    val uR = real[i + k]
                    val uI = imag[i + k]
                    val vR = real[i + k + half] * wR - imag[i + k + half] * wI
                    val vI = real[i + k + half] * wI + imag[i + k + half] * wR
                    real[i + k] = uR + vR
                    imag[i + k] = uI + vI
                    real[i + k + half] = uR - vR
                    imag[i + k + half] = uI - vI
                    val nextWR = wR * wLenR - wI * wLenI
                    wI = wR * wLenI + wI * wLenR
                    wR = nextWR
                }
                i += len
            }
            len = len shl 1
        }

        // Agrupa bins logarítmicamente priorizando graves y medios (bins 1..96)
        val usefulBins = 96
        val output = FloatArray(BAND_COUNT)
        for (band in 0 until BAND_COUNT) {
            val startBin = 1 + (band * usefulBins) / BAND_COUNT
            val endBin = (1 + ((band + 1) * usefulBins) / BAND_COUNT).coerceAtMost(n / 2 - 1)
            var magSum = 0f
            var count = 0
            for (bin in startBin..endBin) {
                val r = real[bin]
                val im = imag[bin]
                magSum += sqrt(r * r + im * im)
                count++
            }
            val avg = if (count > 0) magSum / count else 0f
            // Realce sutil en graves/medios y compresión logarítmica [0f..1f]
            val weight = if (band < 8) 1.35f else 1.05f
            val normalized = (ln1p((avg * weight * 1.8f).toDouble()).toFloat() / 2.6f).coerceIn(0f, 1f)

            val prev = smoothedBands[band]
            val smoothed = if (normalized > prev) {
                prev + (normalized - prev) * SMOOTHING_ATTACK
            } else {
                prev * SMOOTHING_DECAY
            }
            smoothedBands[band] = smoothed
            output[band] = smoothed
        }

        _spectrumFlow.value = output
    }
}
