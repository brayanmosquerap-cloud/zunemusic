import themesXml from '../../android/app/src/main/res/values/themes.xml?raw';
import zuneViewModelKt from '../../android/app/src/main/java/com/zune/player/ui/ZuneViewModel.kt?raw';
import homeScreenKt from '../../android/app/src/main/java/com/zune/player/ui/home/HomeScreen.kt?raw';
import nowPlayingScreenKt from '../../android/app/src/main/java/com/zune/player/ui/nowplaying/NowPlayingScreen.kt?raw';
import searchScreenKt from '../../android/app/src/main/java/com/zune/player/ui/search/SearchScreen.kt?raw';
import mainActivityKt from '../../android/app/src/main/java/com/zune/player/MainActivity.kt?raw';
import { BlueprintSourceFile } from './step2Blueprint';

export const STEP4B_SOURCE_FILES: BlueprintSourceFile[] = [
  {
    id: 'themes-xml',
    shortLabel: 'themes.xml',
    filename: 'res/values/themes.xml',
    languageLabel: 'XML · Theme',
    summary: 'Tema Theme.ZunePlayer con fondo blanco #FFFFFF y barra de estado clara.',
    code: themesXml,
  },
  {
    id: 'zune-vm',
    shortLabel: 'ZuneViewModel.kt',
    filename: 'java/com/zune/player/ui/ZuneViewModel.kt',
    languageLabel: 'Kotlin · @HiltViewModel',
    summary: 'Conecta HybridMusicRepository, ZunePlayerController, DataStore (visualizador) y descargas offline.',
    code: zuneViewModelKt,
  },
  {
    id: 'home-screen',
    shortLabel: 'HomeScreen.kt',
    filename: 'java/com/zune/player/ui/home/HomeScreen.kt',
    languageLabel: 'Kotlin · Compose UI',
    summary: 'Header Zune, chips de filtro, carrusel "en rotación", lista "Escuchado recientemente", menú 3 puntos y mini-reproductor.',
    code: homeScreenKt,
  },
  {
    id: 'now-playing-screen',
    shortLabel: 'NowPlayingScreen.kt',
    filename: 'java/com/zune/player/ui/nowplaying/NowPlayingScreen.kt',
    languageLabel: 'Kotlin · Compose UI',
    summary: 'Carátula con fade a blanco, slider gradiente Zune, controles, selector de salida, cola y ZuneReactiveVisualizer.',
    code: nowPlayingScreenKt,
  },
  {
    id: 'search-screen',
    shortLabel: 'SearchScreen.kt',
    filename: 'java/com/zune/player/ui/search/SearchScreen.kt',
    languageLabel: 'Kotlin · Compose UI',
    summary: 'Buscador instantáneo con selector Híbrido / Local / YouTube Music.',
    code: searchScreenKt,
  },
  {
    id: 'main-activity',
    shortLabel: 'MainActivity.kt',
    filename: 'java/com/zune/player/MainActivity.kt',
    languageLabel: 'Kotlin · EntryPoint',
    summary: 'Edge-to-edge, permisos API 26–35 (audio, notificaciones, Bluetooth), búsqueda por voz y NavHost Compose.',
    code: mainActivityKt,
  },
];
