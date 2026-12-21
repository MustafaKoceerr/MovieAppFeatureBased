package com.mustafakoceerr.moviecompass.feature.library.di

import android.content.Context
import androidx.core.app.LocaleManagerCompat
import com.mustafakoceerr.moviecompass.BuildConfig
import com.mustafakoceerr.moviecompass.data.database.AppDatabase
import com.mustafakoceerr.moviecompass.feature.home.data.local.HomeFeedCache
import com.mustafakoceerr.moviecompass.feature.library.data.api.BackendApi
import com.mustafakoceerr.moviecompass.feature.library.data.fake.FakeBackendApi
import com.mustafakoceerr.moviecompass.feature.library.data.repository.BackendAuthInterceptor
import com.mustafakoceerr.moviecompass.feature.library.data.repository.BackendSession
import com.mustafakoceerr.moviecompass.feature.library.data.local.dao.LibraryDao
import com.mustafakoceerr.moviecompass.feature.movies.shared.data.api.MovieApiService
import com.mustafakoceerr.moviecompass.util.DeviceRegion
import dagger.Module
import dagger.Lazy
import dagger.Provides
import dagger.multibindings.ElementsIntoSet
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
object LibraryModule {

    /** The in-app fake until BACKEND_URL is set in local.properties, then the real server. */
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
        // Same JSON setup as the TMDB client, but its own HTTP client: that one signs every request
        // with the session this API creates.
        return tmdbRetrofit.newBuilder()
            .baseUrl(BuildConfig.BACKEND_URL)
            .client(OkHttpClient())
            .build()
            .create(BackendApi::class.java)
    }

    /** With a real backend, TMDB is reached through its proxy, which wants the session token. */
    @Provides
    @ElementsIntoSet
    fun provideTmdbInterceptors(session: Lazy<BackendSession>): Set<Interceptor> =
        if (BuildConfig.BACKEND_URL.isBlank()) emptySet()
        else setOf(BackendAuthInterceptor { session.get() })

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
