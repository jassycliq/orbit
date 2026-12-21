package com.jassycliq.orbit.data.platform

import io.ktor.client.engine.HttpClientEngine

/** Per-platform Ktor engine (OkHttp on Android, CIO on desktop). */
expect fun httpEngine(): HttpClientEngine
