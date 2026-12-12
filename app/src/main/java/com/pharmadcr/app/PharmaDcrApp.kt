package com.pharmadcr.app

import android.app.Application
import com.pharmadcr.app.data.local.SessionManager
import com.pharmadcr.app.data.remote.PharmaDcrApi
import com.pharmadcr.app.data.remote.RetrofitClient

// Application entry point that keeps shared instances alive across screens
class PharmaDcrApp : Application() {

    lateinit var sessionManager: SessionManager
        private set

    lateinit var api: PharmaDcrApi
        private set

    override fun onCreate() {
        super.onCreate()
        sessionManager = SessionManager(applicationContext)
        api = RetrofitClient.create(sessionManager)
    }
}
