package com.jassycliq.orbit

import android.app.Application
import com.jassycliq.orbit.auth.AndroidOAuthLauncher
import com.jassycliq.orbit.di.AppGraph
import com.jassycliq.orbit.di.createAppGraph

class OrbitApplication : Application() {
    lateinit var graph: AppGraph
        private set

    /** The graph's OAuth launcher; [com.jassycliq.orbit.auth.OAuthActivity] hands its result back here. */
    lateinit var oauthLauncher: AndroidOAuthLauncher
        private set

    override fun onCreate() {
        super.onCreate()
        oauthLauncher = AndroidOAuthLauncher(this)
        graph = createAppGraph(context = this, oauthLauncher = oauthLauncher)
    }
}
