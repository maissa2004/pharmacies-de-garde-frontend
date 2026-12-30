package tn.pharmaciesdegarde

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import tn.pharmaciesdegarde.notifications.GardeNotificationHelper

@HiltAndroidApp
class PharmaciesApp : Application() {
    override fun onCreate() {
        super.onCreate()
        GardeNotificationHelper.ensureChannel(this)
    }
}