import rootBuildGradle from '../../android/build.gradle.kts?raw';
import settingsGradle from '../../android/settings.gradle.kts?raw';
import trackModelKt from '../../android/app/src/main/java/com/zune/player/domain/model/Track.kt?raw';
import localScannerKt from '../../android/app/src/main/java/com/zune/player/data/local/mediastore/LocalMediaScanner.kt?raw';
import ytMusicClientKt from '../../android/app/src/main/java/com/zune/player/data/remote/ytmusic/YouTubeMusicClient.kt?raw';
import fftProcessorKt from '../../android/app/src/main/java/com/zune/player/playback/audio/ZuneFftAudioProcessor.kt?raw';
import playbackServiceKt from '../../android/app/src/main/java/com/zune/player/playback/ZunePlaybackService.kt?raw';

export interface BlueprintSourceFile {
  id: string;
  shortLabel: string;
  filename: string;
  languageLabel: string;
  summary: string;
  code: string;
}

export const ROOT_GRADLE_FILES: BlueprintSourceFile[] = [
  {
    id: 'root-gradle',
    shortLabel: 'build.gradle.kts (raíz)',
    filename: 'android/build.gradle.kts',
    languageLabel: 'Kotlin DSL',
    summary: 'Versiones alineadas de AGP 8.8, Kotlin 2.1, Compose Compiler, KSP y Hilt.',
    code: rootBuildGradle,
  },
  {
    id: 'settings-gradle',
    shortLabel: 'settings.gradle.kts',
    filename: 'android/settings.gradle.kts',
    languageLabel: 'Kotlin DSL',
    summary: 'Configura Google, MavenCentral y JitPack para resolver NewPipeExtractor.',
    code: settingsGradle,
  },
];

export const STEP2_SOURCE_FILES: BlueprintSourceFile[] = [
  {
    id: 'track-model',
    shortLabel: 'Track.kt',
    filename: 'domain/model/Track.kt',
    languageLabel: 'Kotlin · Domain',
    summary: 'Modelo unificado (Local + YouTube Music), AudioFormatInfo y mapeador a MediaItem.',
    code: trackModelKt,
  },
  {
    id: 'local-scanner',
    shortLabel: 'LocalMediaScanner.kt',
    filename: 'data/local/mediastore/LocalMediaScanner.kt',
    languageLabel: 'Kotlin · MediaStore',
    summary: 'Escáner offline API 26–35 para MP3, FLAC, WAV, M4A, OGG, Opus y ALAC con carátula.',
    code: localScannerKt,
  },
  {
    id: 'ytmusic-client',
    shortLabel: 'YouTubeMusicClient.kt',
    filename: 'data/remote/ytmusic/YouTubeMusicClient.kt',
    languageLabel: 'Kotlin · InnerTube',
    summary: 'Cliente sin anuncios con NewPipeExtractor + OkHttp y caché temporal de stream Opus/M4A.',
    code: ytMusicClientKt,
  },
  {
    id: 'fft-processor',
    shortLabel: 'ZuneFftAudioProcessor.kt',
    filename: 'playback/audio/ZuneFftAudioProcessor.kt',
    languageLabel: 'Kotlin · Media3 FFT',
    summary: 'AudioProcessor sin RECORD_AUDIO que extrae 24 bandas (graves/medios) con bypass de batería.',
    code: fftProcessorKt,
  },
  {
    id: 'playback-service',
    shortLabel: 'ZunePlaybackService.kt',
    filename: 'playback/ZunePlaybackService.kt',
    languageLabel: 'Kotlin · MediaLibraryService',
    summary: 'ExoPlayer gapless + AudioSink con FFT + resolución on-demand YT Music + Android Auto.',
    code: playbackServiceKt,
  },
];
