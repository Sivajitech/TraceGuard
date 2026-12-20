package com.traceguard.di

import com.traceguard.data.auth.CognitoAuthRepository
import com.traceguard.data.repository.PersistentDeviceIdentity
import com.traceguard.data.repository.TraceGuardRepositoryImpl
import com.traceguard.core.security.AndroidKeystorePreferencesStore
import com.traceguard.domain.repository.AuthRepository
import com.traceguard.domain.repository.DeviceIdentity
import com.traceguard.domain.repository.SecureKeyValueStore
import com.traceguard.domain.repository.TraceGuardRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryBindings {
    @Binds
    @Singleton
    abstract fun bindAuthRepository(repository: CognitoAuthRepository): AuthRepository

    @Binds
    @Singleton
    abstract fun bindTraceGuardRepository(repository: TraceGuardRepositoryImpl): TraceGuardRepository

    @Binds
    @Singleton
    abstract fun bindDeviceIdentity(repository: PersistentDeviceIdentity): DeviceIdentity

    @Binds
    @Singleton
    abstract fun bindSecureKeyValueStore(store: AndroidKeystorePreferencesStore): SecureKeyValueStore
}
