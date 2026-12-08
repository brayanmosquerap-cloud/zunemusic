import zuneApplicationKt from '../../android/app/src/main/java/com/zune/player/ZuneApplication.kt?raw';
import appModuleKt from '../../android/app/src/main/java/com/zune/player/di/AppModule.kt?raw';
import zuneDatabaseKt from '../../android/app/src/main/java/com/zune/player/data/local/db/ZuneDatabase.kt?raw';
import hybridRepositoryKt from '../../android/app/src/main/java/com/zune/player/data/repository/HybridMusicRepository.kt?raw';
import downloadServiceKt from '../../android/app/src/main/java/com/zune/player/playback/ZuneDownloadService.kt?raw';
import { BlueprintSourceFile } from './step2Blueprint';

export const STEP3_SOURCE_FILES: BlueprintSourceFile[] = [
  {
    id: 'zune-app',
    shortLabel: 'ZuneApplication.kt',
    filename: 'ZuneApplication.kt',
    languageLabel: 'Kotlin · @HiltAndroidApp',
    summary: 'Aplicación raíz con Hilt y creación del canal de notificaciones de descargas offline.',
    code: zuneApplicationKt,
  },
  {
    id: 'app-module',
    shortLabel: 'AppModule.kt',
    filename: 'di/AppModule.kt',
    languageLabel: 'Kotlin · Hilt DI',
    summary: 'Provee OkHttpClient, ZuneDatabase, DAOs, LocalMediaScanner, YouTubeMusicClient, HybridMusicRepository, SimpleCache y DownloadManager.',
    code: appModuleKt,
  },
  {
    id: 'zune-db',
    shortLabel: 'ZuneDatabase.kt',
    filename: 'data/local/db/ZuneDatabase.kt',
    languageLabel: 'Kotlin · Room',
    summary: 'Entidades, mappers y DAOs para pistas cacheadas/favoritas, historial con timestamp y playlists híbridas.',
    code: zuneDatabaseKt,
  },
  {
    id: 'hybrid-repo',
    shortLabel: 'HybridMusicRepository.kt',
    filename: 'data/repository/HybridMusicRepository.kt',
    languageLabel: 'Kotlin · Repository',
    summary: 'Unifica LocalMediaScanner, Room y YouTubeMusicClient en Flows para En rotación, Escuchado recientemente, biblioteca y búsqueda.',
    code: hybridRepositoryKt,
  },
  {
    id: 'download-service',
    shortLabel: 'ZuneDownloadService.kt',
    filename: 'playback/ZuneDownloadService.kt',
    languageLabel: 'Kotlin · Media3 Offline',
    summary: 'Media3 DownloadService con PlatformScheduler y notificaciones de progreso para caché offline.',
    code: downloadServiceKt,
  },
];
