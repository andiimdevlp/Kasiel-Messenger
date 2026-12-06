package com.kasiel.messenger

import android.app.Application
import com.kasiel.messenger.core.data.sync.SessionSync
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class KasielApp : Application() {

    @Inject
    lateinit var sessionSync: SessionSync

    override fun onCreate() {
        super.onCreate()
        sessionSync.start()
    }
}
