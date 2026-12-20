package com.mustafakocer.movieappfeaturebasedclean.feature.library.di

import android.content.Context
import androidx.core.app.LocaleManagerCompat
import com.mustafakocer.movieappfeaturebasedclean.BuildConfig
import com.mustafakocer.movieappfeaturebasedclean.data.database.AppDatabase
import com.mustafakocer.movieappfeaturebasedclean.feature.home.data.local.HomeFeedCache
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.api.BackendApi
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.fake.FakeBackendApi
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.local.dao.LibraryDao
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.api.MovieApiService
import com.mustafakocer.movieappfeaturebasedclean.util.DeviceRegion
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
object LibraryModule {

    /** The in-app fake until BACKEND_URL is set in app/build.gradle.kts, then the real server. */
    @Provides
    @Singleton
    fun provideBackendApi(
        @ApplicationContext context: Context,
        movieApiService: MovieApiService,
        json: Json,
        tmdbRetrofit: Retrofit,
    ): BackendApi {
        if (BuildConfig.BACKEND_URL.isBlank()) {
            return FakeBackendApi(File(context.filesDir, "fake_backend.json"), movieApiService, json)
        }
        // Same JSON setup as the TMDB client, but its own HTTP client: that one adds the TMDB api key.
        return tmdbRetrofit.newBuilder()
            .baseUrl(BuildConfig.BACKEND_URL)
            .client(OkHttpClient())
            .build()
            .create(BackendApi::class.java)
    }

    @Provides
    @Singleton
    fun provideDeviceRegion(@ApplicationContext context: Context): DeviceRegion = DeviceRegion {
        LocaleManagerCompat.getSystemLocales(context).get(0)?.country.orEmpty()
    }

    @Provides
    @Singleton
    fun provideHomeFeedCache(@ApplicationContext context: Context, json: Json): HomeFeedCache =
        HomeFeedCache(File(context.cacheDir, "home_feed"), json)

    @Provides
    @Singleton
    fun provideLibraryDao(appDatabase: AppDatabase): LibraryDao = appDatabase.libraryDao()
}
