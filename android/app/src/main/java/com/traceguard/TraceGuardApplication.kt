package com.traceguard

import android.app.Application
import com.traceguard.data.auth.CognitoAuthInitializer
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class TraceGuardApplication : Application() {
    @Inject
    lateinit var authInitializer: CognitoAuthInitializer

    override fun onCreate() {
        super.onCreate()
        authInitializer.initialize()
    }
}
