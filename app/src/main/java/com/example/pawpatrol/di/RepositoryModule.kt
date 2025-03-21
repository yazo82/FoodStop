package com.example.pawpatrol.di

import com.example.pawpatrol.data.repository.IPawPatrolRepository
import com.example.pawpatrol.data.repository.PawPatrolRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    
    @Binds
    @Singleton
    abstract fun bindPawPatrolRepository(
        repository: PawPatrolRepository
    ): IPawPatrolRepository
}