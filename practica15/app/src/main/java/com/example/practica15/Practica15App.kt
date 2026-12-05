package com.example.practica15

import android.app.Application
import com.example.practica15.notifications.NotificationHelper

/**
 * Application: los canales se registran una sola vez al iniciar el proceso.
 * Registrar un canal que ya existe no hace nada, por eso es seguro llamarlo siempre.
 */
class Practica15App : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
    }
}
