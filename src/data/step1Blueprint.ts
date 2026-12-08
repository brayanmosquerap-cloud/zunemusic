export interface FolderNode {
  name: string;
  type: 'folder' | 'file';
  badge?: string;
  description: string;
  children?: FolderNode[];
}

export const PROJECT_TREE: FolderNode[] = [
  {
    name: 'app/src/main',
    type: 'folder',
    description: 'Módulo principal de la aplicación Android (minSdk 26 · targetSdk 35).',
    children: [
      {
        name: 'AndroidManifest.xml',
        type: 'file',
        badge: 'Paso 1',
        description: 'Permisos API 26–35, MediaLibraryService en primer plano, MediaButtonReceiver y Android Auto.',
      },
      {
        name: 'res/xml',
        type: 'folder',
        description: 'Descriptores XML de plataforma y seguridad de red.',
        children: [
          {
            name: 'automotive_app_desc.xml',
            type: 'file',
            badge: 'Paso 1',
            description: 'Declara <uses name="media" /> para habilitar Zune en el launcher de Android Auto.',
          },
          {
            name: 'backup_rules.xml',
            type: 'file',
            description: 'Reglas de respaldo selectivo para Room y DataStore.',
          },
        ],
      },
      {
        name: 'java/com/zune/player',
        type: 'folder',
        description: 'Código fuente Kotlin bajo MVVM + Clean Architecture.',
        children: [
          {
            name: 'ZuneApplication.kt',
            type: 'file',
            description: 'Punto de entrada @HiltAndroidApp e inicialización de Coil y NewPipeExtractor.',
          },
          {
            name: 'MainActivity.kt',
            type: 'file',
            description: 'Actividad Compose edge-to-edge con soporte para MEDIA_PLAY_FROM_SEARCH.',
          },
          {
            name: 'data',
            type: 'folder',
            description: 'Capa de datos con separación estricta entre almacenamiento local y cliente online.',
            children: [
              {
                name: 'local',
                type: 'folder',
                badge: 'Offline',
                description: 'Escáner MediaStore, base de datos Room, caché offline y DataStore.',
                children: [
                  {
                    name: 'db/ZuneDatabase.kt',
                    type: 'file',
                    description: 'Base de datos Room unificada (pistas locales/remotas, historial, favoritos y playlists).',
                  },
                  {
                    name: 'db/dao/',
                    type: 'folder',
                    description: 'TrackDao, HistoryDao, PlaylistDao y FavoriteDao con flujos reactivos Flow.',
                  },
                  {
                    name: 'db/entity/',
                    type: 'folder',
                    description: 'TrackEntity, PlayHistoryEntity, PlaylistEntity y PlaylistTrackCrossRef.',
                  },
                  {
                    name: 'mediastore/LocalMediaScanner.kt',
                    type: 'file',
                    description: 'Escáner nativo de MediaStore (MP3, FLAC, WAV, M4A, OGG, Opus, ALAC) con metadatos de bitrate y carátula.',
                  },
                  {
                    name: 'preferences/ZunePreferencesDataStore.kt',
                    type: 'file',
                    description: 'Preferencias de usuario: calidad de audio, gapless, shuffle/repeat y toggle del visualizador reactivo (ahorro de batería).',
                  },
                  {
                    name: 'cache/OfflineAudioCacheManager.kt',
                    type: 'file',
                    description: 'SimpleCache de Media3 + gestión de descargas offline cifradas para pistas remotas.',
                  },
                ],
              },
              {
                name: 'remote',
                type: 'folder',
                badge: 'Online',
                description: 'Cliente YouTube Music (InnerTube + NewPipeExtractor) con filtrado de segmentos publicitarios.',
                children: [
                  {
                    name: 'ytmusic/InnerTubeClient.kt',
                    type: 'file',
                    description: 'Cliente Ktor/OkHttp para búsqueda de canciones, álbumes, artistas y recomendaciones.',
                  },
                  {
                    name: 'ytmusic/StreamUrlResolver.kt',
                    type: 'file',
                    description: 'Extractor de flujo de audio directo (Opus/M4A alta calidad) con resolución on-demand para ExoPlayer.',
                  },
                  {
                    name: 'ytmusic/AdSegmentFilter.kt',
                    type: 'file',
                    description: 'Filtro de anuncios y segmentos promocionales para reproducción continua sin interrupciones.',
                  },
                  {
                    name: 'dto/',
                    type: 'folder',
                    description: 'Modelos serializables Kotlinx Serialization para respuestas InnerTube.',
                  },
                  {
                    name: 'mapper/RemoteTrackMapper.kt',
                    type: 'file',
                    description: 'Mapeo limpio desde DTOs remotos al modelo de dominio unificado Track.',
                  },
                ],
              },
              {
                name: 'repository/HybridMusicRepositoryImpl.kt',
                type: 'file',
                description: 'Repositorio único que fusiona data/local y data/remote en flujos StateFlow/Flow.',
              },
            ],
          },
          {
            name: 'domain',
            type: 'folder',
            description: 'Reglas de negocio puras independientes del framework Android.',
            children: [
              {
                name: 'model/',
                type: 'folder',
                description: 'Track, Album, Artist, Playlist, AudioSource (LOCAL | YT_MUSIC), AudioFormatInfo.',
              },
              {
                name: 'repository/MusicRepository.kt',
                type: 'file',
                description: 'Contrato de repositorio para Home, Now Playing, Búsqueda y Android Auto.',
              },
              {
                name: 'usecase/',
                type: 'folder',
                description: 'GetInRotationUseCase, GetRecentlyPlayedUseCase, SearchHybridMusicUseCase, SyncLocalLibraryUseCase.',
              },
            ],
          },
          {
            name: 'playback',
            type: 'folder',
            badge: 'Media3',
            description: 'Motor de audio ExoPlayer gapless, MediaLibraryService y enrutamiento de salida.',
            children: [
              {
                name: 'ZunePlaybackService.kt',
                type: 'file',
                description: 'MediaLibraryService en primer plano que sirve tanto a la UI Compose como a Android Auto.',
              },
              {
                name: 'ZuneLibrarySessionCallback.kt',
                type: 'file',
                description: 'Maneja onGetLibraryRoot, onGetChildren, onSearch y resolución diferida de streams YT Music.',
              },
              {
                name: 'ZuneDownloadService.kt',
                type: 'file',
                description: 'Media3 DownloadService para guardar pistas online en almacenamiento offline.',
              },
              {
                name: 'ZunePlayerController.kt',
                type: 'file',
                description: 'Puente reactivo MediaController -> StateFlow (progreso, cola, shuffle, repeat, pista activa).',
              },
              {
                name: 'AudioOutputRouter.kt',
                type: 'file',
                description: 'Integración con MediaRouter y AudioManager para detectar Bluetooth (Pixel Buds Pro) y altavoces.',
              },
              {
                name: 'audio/ZuneFftAudioProcessor.kt',
                type: 'file',
                badge: 'Sin RECORD_AUDIO',
                description: 'AudioProcessor personalizado de Media3/ExoPlayer que extrae FFT/amplitudes (graves y medios) directo del flujo PCM con bypass para ahorro de batería.',
              },
            ],
          },
          {
            name: 'auto',
            type: 'folder',
            badge: 'Android Auto',
            description: 'Árbol de navegación y búsqueda por voz nativa para el vehículo.',
            children: [
              {
                name: 'AndroidAutoBrowseTree.kt',
                type: 'file',
                description: 'Nodos raíz: En rotación, Escuchado recientemente, Biblioteca Local y Playlists.',
              },
              {
                name: 'AutoVoiceSearchHandler.kt',
                type: 'file',
                description: 'Prioriza coincidencias en Biblioteca Local y hace fallback automático a YouTube Music.',
              },
            ],
          },
          {
            name: 'di',
            type: 'folder',
            description: 'Módulos Hilt: DatabaseModule, NetworkModule, Media3Module y RepositoryModule.',
          },
          {
            name: 'ui',
            type: 'folder',
            badge: 'Compose',
            description: 'Sistema de diseño editorial Zune y pantallas Jetpack Compose.',
            children: [
              {
                name: 'theme/',
                type: 'folder',
                description: 'ZuneColor.kt (#FFFFFF, #F8F8FA, #FFF0F5, gradiente magenta-naranja), ZuneType.kt y ZuneTheme.kt.',
              },
              {
                name: 'components/',
                type: 'folder',
                description: 'ZuneLogo, AnimatedEqualizer, FloatingMiniPlayer, TrackRowItem, AudioOutputSheet.',
              },
              {
                name: 'home/',
                type: 'folder',
                description: 'HomeScreen, HomeViewModel, InRotationCarousel, FilterChipsRow.',
              },
              {
                name: 'nowplaying/',
                type: 'folder',
                description: 'NowPlayingScreen (fade a blanco), NowPlayingViewModel, ZuneGradientSlider y ZuneReactiveVisualizer (Canvas Bézier + glow).',
              },
              {
                name: 'search/',
                type: 'folder',
                description: 'SearchScreen y SearchViewModel con selector Local / YouTube Music.',
              },
              {
                name: 'queue/',
                type: 'folder',
                description: 'QueueBottomSheet con reordenamiento y gestión de cola.',
              },
            ],
          },
        ],
      },
    ],
  },
];

export const BUILD_GRADLE_KTS = `plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
    id("com.google.dagger.hilt.android")
}

android {
    namespace = "com.zune.player"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.zune.player"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            applicationIdSuffix = ".debug"
            isDebuggable = true
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        // Requerido por NewPipeExtractor / java.time en API 26+
        isCoreLibraryDesugaringEnabled = true
    }

    kotlinOptions {
        jvmTarget = "17"
        freeCompilerArgs += listOf(
            "-opt-in=androidx.compose.material3.ExperimentalMaterial3Api",
            "-opt-in=androidx.media3.common.util.UnstableApi"
        )
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
    arg("room.incremental", "true")
    arg("room.generateKotlin", "true")
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.02.00")
    val media3Version = "1.5.1"
    val roomVersion = "2.6.1"
    val hiltVersion = "2.54"
    val ktorVersion = "3.0.3"
    val coilVersion = "3.1.0"
    val lifecycleVersion = "2.8.7"
    val coroutinesVersion = "1.9.0"

    // Desugaring (requerido para NewPipeExtractor en minSdk 26)
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs_nio:2.1.4")

    // Core AndroidX & Lifecycle
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:$lifecycleVersion")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:$lifecycleVersion")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:$lifecycleVersion")
    implementation("androidx.core:core-splashscreen:1.0.1")

    // Jetpack Compose & Material 3 (personalizado al sistema Zune)
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.8.7")

    // Jetpack Media3 (ExoPlayer gapless + Hi-Res/FLAC/Opus + MediaLibraryService + Android Auto)
    implementation("androidx.media3:media3-exoplayer:$media3Version")
    implementation("androidx.media3:media3-exoplayer-dash:$media3Version")
    implementation("androidx.media3:media3-exoplayer-hls:$media3Version")
    implementation("androidx.media3:media3-session:$media3Version")
    implementation("androidx.media3:media3-datasource-okhttp:$media3Version")
    implementation("androidx.media3:media3-database:$media3Version")
    implementation("androidx.media3:media3-common:$media3Version")
    implementation("androidx.media3:media3-ui:$media3Version")

    // Selector de salida de audio (Bluetooth / Altavoces) y compatibilidad Android Auto
    implementation("androidx.mediarouter:mediarouter:1.7.0")
    implementation("androidx.media:media:1.7.0")

    // Red Online: Ktor + OkHttp + Kotlinx Serialization + NewPipeExtractor
    // Nota: agrega maven("https://jitpack.io") en settings.gradle.kts para NewPipeExtractor
    implementation("io.ktor:ktor-client-core:$ktorVersion")
    implementation("io.ktor:ktor-client-okhttp:$ktorVersion")
    implementation("io.ktor:ktor-client-content-negotiation:$ktorVersion")
    implementation("io.ktor:ktor-serialization-kotlinx-json:$ktorVersion")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("com.github.TeamNewPipe:NewPipeExtractor:v0.24.4")

    // Persistencia: Room (biblioteca híbrida, historial, favoritos, playlists) + DataStore
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")
    implementation("androidx.datastore:datastore-preferences:1.1.2")

    // Imágenes y carátulas (locales embebidas + miniaturas remotas)
    implementation("io.coil-kt.coil3:coil-compose:$coilVersion")
    implementation("io.coil-kt.coil3:coil-network-okhttp:$coilVersion")

    // Inyección de dependencias (Hilt)
    implementation("com.google.dagger:hilt-android:$hiltVersion")
    ksp("com.google.dagger:hilt-android-compiler:$hiltVersion")
    implementation("androidx.hilt:hilt-navigation-compose:1.2.0")

    // Coroutines + puente Guava para ListenableFuture de Media3
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:$coroutinesVersion")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-guava:$coroutinesVersion")

    // Testing & Debug
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:$coroutinesVersion")
    androidTestImplementation(composeBom)
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
}`;

export const ANDROID_MANIFEST_XML = `<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools">

    <!-- Conectividad Online (YouTube Music InnerTube / NewPipeExtractor + streaming) -->
    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />

    <!-- Biblioteca Local Offline (MediaStore) -->
    <!-- Android 13+ (API 33-35): permiso granular de audio -->
    <uses-permission android:name="android.permission.READ_MEDIA_AUDIO" />
    <!-- Android 8.0 a Android 12L (API 26-32): acceso de lectura al almacenamiento -->
    <uses-permission
        android:name="android.permission.READ_EXTERNAL_STORAGE"
        android:maxSdkVersion="32" />

    <!-- Reproducción en segundo plano y notificaciones (Android 13-15) -->
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_DATA_SYNC" />
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
    <uses-permission android:name="android.permission.WAKE_LOCK" />

    <!-- Selector de salida de audio (Bluetooth: Pixel Buds Pro, auriculares, altavoces) -->
    <uses-permission android:name="android.permission.BLUETOOTH_CONNECT" />
    <uses-permission android:name="android.permission.MODIFY_AUDIO_SETTINGS" />

    <application
        android:name=".ZuneApplication"
        android:allowBackup="true"
        android:dataExtractionRules="@xml/data_extraction_rules"
        android:enableOnBackInvokedCallback="true"
        android:fullBackupContent="@xml/backup_rules"
        android:icon="@mipmap/ic_launcher"
        android:label="@string/app_name"
        android:roundIcon="@mipmap/ic_launcher_round"
        android:supportsRtl="true"
        android:theme="@style/Theme.ZunePlayer"
        android:usesCleartextTraffic="false"
        tools:targetApi="35">

        <!-- Declaración nativa de compatibilidad con Android Auto (Media) -->
        <meta-data
            android:name="com.google.android.gms.car.application"
            android:resource="@xml/automotive_app_desc" />

        <!-- Ícono monocromático de notificaciones en Android Auto -->
        <meta-data
            android:name="com.google.android.gms.car.notification.SmallIcon"
            android:resource="@drawable/ic_zune_notification" />

        <!-- Actividad principal Compose -->
        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:launchMode="singleTop"
            android:theme="@style/Theme.ZunePlayer"
            android:windowSoftInputMode="adjustResize">

            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>

            <!-- Soporte para comandos de voz ("Reproduce Pulso Solar en Zune") -->
            <intent-filter>
                <action android:name="android.media.action.MEDIA_PLAY_FROM_SEARCH" />
                <category android:name="android.intent.category.DEFAULT" />
            </intent-filter>
        </activity>

        <!-- Servicio principal de reproducción Media3 + Árbol de Android Auto -->
        <service
            android:name=".playback.ZunePlaybackService"
            android:exported="true"
            android:foregroundServiceType="mediaPlayback">
            <intent-filter>
                <!-- Interfaz moderna Jetpack Media3 -->
                <action android:name="androidx.media3.session.MediaLibraryService" />
                <!-- Compatibilidad retroactiva con Android Auto / Google Assistant -->
                <action android:name="android.media.browse.MediaBrowserService" />
            </intent-filter>
        </service>

        <!-- Servicio en primer plano para caché y descargas offline (Media3 DownloadService) -->
        <service
            android:name=".playback.ZuneDownloadService"
            android:exported="false"
            android:foregroundServiceType="dataSync">
            <intent-filter>
                <action android:name="androidx.media3.exoplayer.downloadService.action.RESTART" />
                <category android:name="android.intent.category.DEFAULT" />
            </intent-filter>
        </service>

        <!-- Receptor de botones físicos (controles del volante, auriculares Bluetooth) -->
        <receiver
            android:name="androidx.media3.session.MediaButtonReceiver"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MEDIA_BUTTON" />
            </intent-filter>
        </receiver>

    </application>

</manifest>`;

export const AUTOMOTIVE_APP_DESC_XML = `<?xml version="1.0" encoding="utf-8"?>
<automotiveApp>
    <uses name="media" />
</automotiveApp>`;

export const ANDROID_AUTO_TREE = [
  {
    id: 'root_in_rotation',
    title: 'En rotación',
    subtitle: 'Álbumes recientes y destacados (Local + YT Music)',
    items: '4 álbumes · Reproducción inmediata',
  },
  {
    id: 'root_recently_played',
    title: 'Escuchado recientemente',
    subtitle: 'Historial híbrido ordenado por última escucha',
    items: '12 pistas · Gapless',
  },
  {
    id: 'root_local_library',
    title: 'Biblioteca Local',
    subtitle: 'Pistas FLAC, MP3, WAV y Opus indexadas con MediaStore',
    items: '100% disponible sin conexión',
  },
  {
    id: 'root_playlists',
    title: 'Playlists',
    subtitle: 'Listas híbridas y pistas descargadas para offline',
    items: 'Sincronizadas con Room',
  },
];
