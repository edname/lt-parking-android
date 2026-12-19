package io.github.edname.ltparking

import android.app.Application
import io.github.edname.ltparking.parking.Notifications
import org.maplibre.android.MapLibre

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        MapLibre.getInstance(this)
        Notifications.createChannels(this)
    }
}
