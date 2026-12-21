package com.jassycliq.orbit.core.model

/**
 * A data source can't be reached until the user adds its keys in Settings › API keys. Any source (Reddit,
 * Lemmy, ...) throws a subclass of this, and screens show the shared "needs an API key" state for it, naming
 * [serviceName] (a proper noun, shown as is).
 */
open class ApiKeyMissingException(val serviceName: String, message: String) : IllegalStateException(message)

/** The service whose keys are missing when this failure is an [ApiKeyMissingException], else null. */
fun Throwable.missingApiKeyService(): String? = (this as? ApiKeyMissingException)?.serviceName
