package com.zune.player.di

import android.content.Context
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.DatabaseProvider
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.room.Room
import com.zune.player.data.local.db.HistoryDao
import com.zune.player.data.local.db.PlaylistDao
import com.zune.player.data.local.db.TrackDao
import com.zune.player.data.local.db.ZuneDatabase
import com.zune.player.data.local.mediastore.LocalMediaScanner
import com.zune.player.data.remote.ytmusic.YouTubeMusicClient
import com.zune.player.data.repository.HybridMusicRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    @Provides
    @Singleton
    fun provideZuneDatabase(
        @ApplicationContext context: Context
    ): ZuneDatabase = Room.databaseBuilder(
        context,
        ZuneDatabase::class.java,
        "zune_player.db"
    )
        .fallbackToDestructiveMigration()
        .build()

    @Provides
    fun provideTrackDao(db: ZuneDatabase): TrackDao = db.trackDao()

    @Provides
    fun provideHistoryDao(db: ZuneDatabase): HistoryDao = db.historyDao()

    @Provides
    fun providePlaylistDao(db: ZuneDatabase): PlaylistDao = db.playlistDao()

    @Provides
    @Singleton
    fun provideLocalMediaScanner(
        @ApplicationContext context: Context
    ): LocalMediaScanner = LocalMediaScanner(context)

    @Provides
    @Singleton
    fun provideYouTubeMusicClient(
        okHttpClient: OkHttpClient
    ): YouTubeMusicClient = YouTubeMusicClient(okHttpClient)

    @Provides
    @Singleton
    fun provideHybridMusicRepository(
        localMediaScanner: LocalMediaScanner,
        ytMusicClient: YouTubeMusicClient,
        trackDao: TrackDao,
        historyDao: HistoryDao,
        playlistDao: PlaylistDao
    ): HybridMusicRepository = HybridMusicRepository(
        localMediaScanner = localMediaScanner,
        ytMusicClient = ytMusicClient,
        trackDao = trackDao,
        historyDao = historyDao,
        playlistDao = playlistDao
    )

    @UnstableApi
    @Provides
    @Singleton
    fun provideMedia3DatabaseProvider(
        @ApplicationContext context: Context
    ): DatabaseProvider = StandaloneDatabaseProvider(context)

    @UnstableApi
    @Provides
    @Singleton
    fun provideOfflineSimpleCache(
        @ApplicationContext context: Context,
        databaseProvider: DatabaseProvider
    ): SimpleCache {
        val cacheDir = File(context.filesDir, "zune_offline_downloads")
        return SimpleCache(cacheDir, NoOpCacheEvictor(), databaseProvider)
    }

    @UnstableApi
    @Provides
    @Singleton
    fun provideDownloadManager(
        @ApplicationContext context: Context,
        databaseProvider: DatabaseProvider,
        simpleCache: SimpleCache,
        okHttpClient: OkHttpClient
    ): DownloadManager = DownloadManager(
        context,
        databaseProvider,
        simpleCache,
        OkHttpDataSource.Factory(okHttpClient),
        Executors.newFixedThreadPool(3)
    ).apply {
        maxParallelDownloads = 2
    }
}
