import stringsXml from '../../android/app/src/main/res/values/strings.xml?raw';
import icZuneNotificationXml from '../../android/app/src/main/res/drawable/ic_zune_notification.xml?raw';
import zuneThemeKt from '../../android/app/src/main/java/com/zune/player/ui/theme/ZuneTheme.kt?raw';
import playerControllerKt from '../../android/app/src/main/java/com/zune/player/playback/ZunePlayerController.kt?raw';
import reactiveVisualizerKt from '../../android/app/src/main/java/com/zune/player/ui/nowplaying/ZuneReactiveVisualizer.kt?raw';
import { BlueprintSourceFile } from './step2Blueprint';

export const STEP4A_SOURCE_FILES: BlueprintSourceFile[] = [
  {
    id: 'strings-xml',
    shortLabel: 'strings.xml',
    filename: 'res/values/strings.xml',
    languageLabel: 'XML · Resources',
    summary: 'Nombre oficial de la app y cadenas del canal de descargas offline para ZuneDownloadService.',
    code: stringsXml,
  },
  {
    id: 'ic-notification',
    shortLabel: 'ic_zune_notification.xml',
    filename: 'res/drawable/ic_zune_notification.xml',
    languageLabel: 'XML · VectorDrawable',
    summary: 'Emblema geométrico Zune monocromático para la barra de estado y notificaciones en Android Auto.',
    code: icZuneNotificationXml,
  },
  {
    id: 'zune-theme',
    shortLabel: 'ZuneTheme.kt',
    filename: 'java/com/zune/player/ui/theme/ZuneTheme.kt',
    languageLabel: 'Kotlin · Material 3',
    summary: 'Paleta blanca limpia (#FFFFFF / #F8F8FA / #FFF0F5), gradiente #E91E63→#FF7043, tipografía Thin/Light y Monospace.',
    code: zuneThemeKt,
  },
  {
    id: 'player-controller',
    shortLabel: 'ZunePlayerController.kt',
    filename: 'java/com/zune/player/playback/ZunePlayerController.kt',
    languageLabel: 'Kotlin · MediaController',
    summary: 'Puente StateFlow entre Media3 MediaController, ZunePlaybackService, cola, historial, FFT y salidas AudioManager.',
    code: playerControllerKt,
  },
  {
    id: 'reactive-visualizer',
    shortLabel: 'ZuneReactiveVisualizer.kt',
    filename: 'java/com/zune/player/ui/nowplaying/ZuneReactiveVisualizer.kt',
    languageLabel: 'Kotlin · Compose Canvas',
    summary: 'Visualizador estilo Zune clásico con 3 capas de curvas Bézier, BlurMaskFilter, gradiente Zune y animateFloatAsState.',
    code: reactiveVisualizerKt,
  },
];
