package com.poolamko.app

import android.app.Application
import com.poolamko.app.di.AppContainer

class PoolamApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}