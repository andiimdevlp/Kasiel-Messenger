package com.kasiel.messenger.core.data.di

import com.kasiel.messenger.core.data.auth.DataStoreTokenStore
import com.kasiel.messenger.core.data.auth.TokenStore
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {

    @Binds
    @Singleton
    abstract fun bindTokenStore(implementation: DataStoreTokenStore): TokenStore
}
