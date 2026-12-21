package com.mustafakoceerr.moviecompass.core_network.di

import android.content.Context
import android.util.Log
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.mustafakoceerr.moviecompass.core_domain.config.NetworkConfigProvider
import com.mustafakoceerr.moviecompass.core_network.config.NetworkConfig
import com.mustafakoceerr.moviecompass.core_network.interceptor.ApiKeyInterceptor
import com.mustafakoceerr.moviecompass.core_network.interceptor.LanguageInterceptor
import com.mustafakoceerr.moviecompass.core_network.util.redactSecrets
import dagger.Module
import dagger.Provides
import dagger.multibindings.Multibinds
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.Cache
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

private const val LOG_TAG = "OkHttp"

/** Interceptors the app adds to the TMDB client, e.g. the session token of the backend's proxy. */
@Module
@InstallIn(SingletonComponent::class)
abstract class NetworkExtensionsModule {
    @Multibinds
    abstract fun extraInterceptors(): Set<@JvmSuppressWildcards Interceptor>
}

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    /**
     * Provides a configured Kotlinx Serialization Json instance for parsing API responses.
     */
    @Provides
    @Singleton
    fun provideJson(): Json {
        return Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
        }
    }

    /**
     * Provides an HttpLoggingInterceptor that logs network traffic only in debug builds.
     * The API key and the session token are masked before anything is logged.
     */
    @Provides
    @Singleton
    fun provideHttpLoggingInterceptor(
        configProvider: NetworkConfigProvider,
    ): HttpLoggingInterceptor {
        return HttpLoggingInterceptor { message -> Log.d(LOG_TAG, message.redactSecrets()) }.apply {
            redactHeader("Authorization")
            level = if (configProvider.enableLogging) {
                HttpLoggingInterceptor.Level.BODY
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }
    }

    /**
     * Provides a shared OkHttp Cache to reduce redundant network calls.
     */
    @Provides
    @Singleton
    fun provideOkHttpCache(@ApplicationContext context: Context): Cache {
        return Cache(context.cacheDir, NetworkConfig.CACHE_SIZE_BYTES)
    }

    /**
     * Provides the main OkHttpClient instance, configured with timeouts, caching, and interceptors.
     */
    @Provides
    @Singleton
    fun provideOkHttpClient(
        loggingInterceptor: HttpLoggingInterceptor,
        apiKeyInterceptor: ApiKeyInterceptor,
        languageInterceptor: LanguageInterceptor,
        extraInterceptors: Set<@JvmSuppressWildcards Interceptor>,
        cache: Cache,
    ): OkHttpClient {
        return OkHttpClient.Builder()
            .cache(cache)
            .connectTimeout(NetworkConfig.CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(NetworkConfig.READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(NetworkConfig.WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .addInterceptor(apiKeyInterceptor)
            .addInterceptor(languageInterceptor)
            .apply { extraInterceptors.forEach(::addInterceptor) }
            .addInterceptor(loggingInterceptor)
            .build()
    }

    /**
     * Provides the main Retrofit instance, configured for the application's API.
     */
    @Provides
    @Singleton
    fun provideRetrofit(
        okHttpClient: OkHttpClient,
        json: Json,
        configProvider: NetworkConfigProvider,
    ): Retrofit {
        val contentType = "application/json".toMediaType()
        return Retrofit.Builder()
            .baseUrl(configProvider.baseUrl)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
    }
}