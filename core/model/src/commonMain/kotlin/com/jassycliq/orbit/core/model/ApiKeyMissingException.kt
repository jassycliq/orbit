package com.jassycliq.orbit.core.model

/**
 * A data source can't be reached until the user adds its keys in Settings › API keys. Any source (Reddit,
 * Lemmy, ...) throws a subclass of this, and screens show the shared "needs an API key" state for it, naming
 * [serviceName] (a proper noun, shown as is).
 */
open class ApiKeyMissingException(
    val serviceName: String,
    message: String,
    /** What's missing: a key ([SourceRequirement.ClientId]) or which server to use ([SourceRequirement.InstanceUrl]). */
    val requirement: SourceRequirement = SourceRequirement.ClientId,
) : IllegalStateException(message)

/** The service whose keys are missing when this failure is an [ApiKeyMissingException], else null. */
fun Throwable.missingApiKeyService(): String? = (this as? ApiKeyMissingException)?.serviceName

/** What the source still needs when this failure is an [ApiKeyMissingException], else null. */
fun Throwable.missingSourceRequirement(): SourceRequirement? = (this as? ApiKeyMissingException)?.requirement
