package com.kasiel.messenger.di

import com.kasiel.messenger.BuildConfig
import com.kasiel.messenger.core.data.auth.TokenStore
import com.kasiel.messenger.core.network.KasielApi
import com.kasiel.messenger.core.network.KasielSocket
import com.kasiel.messenger.core.network.RealtimeSource
import com.kasiel.messenger.core.network.NetworkFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideJson(): Json = NetworkFactory.json()

    @Provides
    @Singleton
    fun provideOkHttpClient(tokenStore: TokenStore): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
            redactHeader("Authorization")
        }

        return OkHttpClient.Builder()
            .addInterceptor { chain ->
                val token = tokenStore.currentAccessToken()
                val request = if (token.isNullOrBlank()) {
                    chain.request()
                } else {
                    chain.request()
                        .newBuilder()
                        .header("Authorization", "Bearer $token")
                        .build()
                }
                chain.proceed(request)
            }
            .addInterceptor(logging)
            .pingInterval(30, TimeUnit.SECONDS)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideRealtime(
        client: OkHttpClient,
        json: Json,
        tokenStore: TokenStore,
    ): RealtimeSource = KasielSocket(
        client = client,
        json = json,
        baseUrl = BuildConfig.API_BASE_URL,
        tokenProvider = tokenStore::currentAccessToken,
    )

    @Provides
    @Singleton
    fun provideApi(client: OkHttpClient, json: Json): KasielApi =
        NetworkFactory.create(
            baseUrl = BuildConfig.API_BASE_URL,
            client = client,
            json = json,
        )
}
