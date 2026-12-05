package com.kasiel.messenger

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppInfo @Inject constructor() {
    val name: String = "Kasiel Messenger"
    val versionName: String = BuildConfig.VERSION_NAME
}
