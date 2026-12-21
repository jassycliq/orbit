package com.jassycliq.orbit

import android.app.Application
import com.jassycliq.orbit.auth.AndroidOAuthLauncher
import com.jassycliq.orbit.di.AppGraph
import com.jassycliq.orbit.di.createAppGraph

class OrbitApplication : Application() {
    lateinit var graph: AppGraph
        private set

    override fun onCreate() {
        super.onCreate()
        graph = createAppGraph(context = this, oauthLauncher = AndroidOAuthLauncher(this))
    }
}
