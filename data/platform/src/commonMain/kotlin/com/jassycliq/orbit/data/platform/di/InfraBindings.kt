package com.jassycliq.orbit.data.platform.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.jassycliq.orbit.data.platform.PlatformContext
import com.jassycliq.orbit.data.platform.SecretCipher
import com.jassycliq.orbit.data.platform.createDataStore
import com.jassycliq.orbit.data.platform.createSecretCipher
import com.jassycliq.orbit.data.platform.httpEngine
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.Json

/**
 * App-wide infrastructure singletons. Contributed to [AppScope], so the app graph picks them up without
 * listing them; the graph's factory supplies [PlatformContext].
 */
@ContributesTo(AppScope::class)
@BindingContainer
object InfraBindings {
    @Provides
    @SingleIn(AppScope::class)
    fun appScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Provides
    @SingleIn(AppScope::class)
    fun json(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Provides
    @SingleIn(AppScope::class)
    fun dataStore(context: PlatformContext): DataStore<Preferences> = createDataStore(context)

    /** Encrypts tokens and API keys before they reach [dataStore]. */
    @Provides
    @SingleIn(AppScope::class)
    fun secretCipher(context: PlatformContext): SecretCipher = createSecretCipher(context)

    @Provides
    @SingleIn(AppScope::class)
    fun httpClient(): HttpClient = HttpClient(httpEngine()) {
        expectSuccess = false
        install(HttpTimeout) {
            requestTimeoutMillis = 30_000
            connectTimeoutMillis = 15_000
        }
    }
}
