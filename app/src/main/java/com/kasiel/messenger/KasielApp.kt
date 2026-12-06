package com.kasiel.messenger

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.kasiel.messenger.notifications.NotificationCoordinator
import com.kasiel.messenger.notifications.NotificationHelper
import androidx.work.WorkManager
import com.kasiel.messenger.core.data.sync.SessionSync
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class KasielApp : Application(), Configuration.Provider {

    @Inject
    lateinit var sessionSync: SessionSync

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var notificationHelper: NotificationHelper

    @Inject
    lateinit var notificationCoordinator: NotificationCoordinator

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    private fun initFirebase() {
        if (BuildConfig.FCM_APP_ID.isBlank()) return
        if (FirebaseApp.getApps(this).isNotEmpty()) return
        val options = FirebaseOptions.Builder()
            .setApplicationId(BuildConfig.FCM_APP_ID)
            .setApiKey(BuildConfig.FCM_API_KEY)
            .setProjectId(BuildConfig.FCM_PROJECT_ID)
            .setGcmSenderId(BuildConfig.FCM_SENDER_ID)
            .build()
        FirebaseApp.initializeApp(this, options)
    }

    override fun onCreate() {
        super.onCreate()
        WorkManager.initialize(this, workManagerConfiguration)
        initFirebase()
        notificationHelper.createChannel()
        sessionSync.start()
        notificationCoordinator.start()
    }
}
