package com.example.pawpatrol

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class PawPatrolApplication : Application(), Configuration.Provider {
    
    @Inject
    lateinit var workerFactory: HiltWorkerFactory
    
    override fun getWorkManagerConfiguration(): Configuration {
        return Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()
    }
    
    // Add try-catch block around database initialization
    override fun onCreate() {
        super.onCreate()
        try {
            // Initialize any components that might be causing issues
            // If you have database initialization code here, wrap it in try-catch
        } catch (e: Exception) {
            e.printStackTrace()
            // Log the error but allow the app to continue
        }
    }
}