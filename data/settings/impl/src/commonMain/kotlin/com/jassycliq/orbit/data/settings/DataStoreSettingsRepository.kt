package com.jassycliq.orbit.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.jassycliq.orbit.core.model.ApiCredentials
import com.jassycliq.orbit.data.platform.SecretCipher
import com.jassycliq.orbit.data.platform.encryptLegacySecrets
import com.jassycliq.orbit.data.platform.open
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@Inject
@ContributesBinding(AppScope::class)
@SingleIn(AppScope::class)
internal class DataStoreSettingsRepository(
    private val dataStore: DataStore<Preferences>,
    private val cipher: SecretCipher,
    appScope: CoroutineScope,
) : SettingsRepository {

    init {
        // Client ids saved before encryption existed are re-written encrypted.
        appScope.launch { runCatching { dataStore.encryptLegacySecrets(cipher, SECRET_KEYS) } }
    }

    override val credentials: Flow<ApiCredentials> = dataStore.data.map { prefs ->
        ApiCredentials(
            redditClientId = cipher.open(prefs[REDDIT_CLIENT_ID]).orEmpty(),
            redditRedirectUri = prefs[REDDIT_REDIRECT_URI] ?: ApiCredentials.DEFAULT_REDIRECT_URI,
            redditUserAgent = prefs[REDDIT_USER_AGENT].orEmpty(),
            imgurClientId = cipher.open(prefs[IMGUR_CLIENT_ID]).orEmpty(),
        )
    }.distinctUntilChanged().flowOn(Dispatchers.Default) // Keystore calls stay off the main thread.

    override val appearance: Flow<AppearanceSettings> = dataStore.data.map { prefs ->
        val defaults = AppearanceSettings()
        AppearanceSettings(
            themeMode = prefs[THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: defaults.themeMode,
            postLayout = prefs[POST_LAYOUT]?.let { runCatching { PostLayout.valueOf(it) }.getOrNull() } ?: defaults.postLayout,
            blurNsfw = prefs[BLUR_NSFW] ?: defaults.blurNsfw,
            blurSpoilers = prefs[BLUR_SPOILERS] ?: defaults.blurSpoilers,
            autoplayMedia = prefs[AUTOPLAY_MEDIA] ?: defaults.autoplayMedia,
            showMediaProgress = prefs[SHOW_MEDIA_PROGRESS] ?: defaults.showMediaProgress,
        )
    }.distinctUntilChanged()

    override suspend fun updateCredentials(credentials: ApiCredentials) {
        dataStore.edit { prefs ->
            prefs.putSecret(REDDIT_CLIENT_ID, credentials.redditClientId.trim())
            prefs[REDDIT_REDIRECT_URI] = credentials.redditRedirectUri.trim().ifBlank { ApiCredentials.DEFAULT_REDIRECT_URI }
            prefs[REDDIT_USER_AGENT] = credentials.redditUserAgent.trim()
            prefs.putSecret(IMGUR_CLIENT_ID, credentials.imgurClientId.trim())
        }
    }

    override suspend fun updateAppearance(transform: (AppearanceSettings) -> AppearanceSettings) {
        dataStore.edit { prefs ->
            val current = AppearanceSettings(
                themeMode = prefs[THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.Dark,
                postLayout = prefs[POST_LAYOUT]?.let { runCatching { PostLayout.valueOf(it) }.getOrNull() } ?: PostLayout.Large,
                blurNsfw = prefs[BLUR_NSFW] ?: true,
                blurSpoilers = prefs[BLUR_SPOILERS] ?: true,
                autoplayMedia = prefs[AUTOPLAY_MEDIA] ?: true,
                showMediaProgress = prefs[SHOW_MEDIA_PROGRESS] ?: true,
            )
            val next = transform(current)
            prefs[THEME_MODE] = next.themeMode.name
            prefs[POST_LAYOUT] = next.postLayout.name
            prefs[BLUR_NSFW] = next.blurNsfw
            prefs[BLUR_SPOILERS] = next.blurSpoilers
            prefs[AUTOPLAY_MEDIA] = next.autoplayMedia
            prefs[SHOW_MEDIA_PROGRESS] = next.showMediaProgress
        }
    }

    private fun MutablePreferences.putSecret(key: Preferences.Key<String>, value: String) {
        if (value.isEmpty()) remove(key) else this[key] = cipher.encrypt(value)
    }

    private companion object {
        val REDDIT_CLIENT_ID = stringPreferencesKey("reddit_client_id")
        val REDDIT_REDIRECT_URI = stringPreferencesKey("reddit_redirect_uri")
        val REDDIT_USER_AGENT = stringPreferencesKey("reddit_user_agent")
        val IMGUR_CLIENT_ID = stringPreferencesKey("imgur_client_id")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val POST_LAYOUT = stringPreferencesKey("post_layout")
        val BLUR_NSFW = booleanPreferencesKey("blur_nsfw")
        val BLUR_SPOILERS = booleanPreferencesKey("blur_spoilers")
        val AUTOPLAY_MEDIA = booleanPreferencesKey("autoplay_media")
        val SHOW_MEDIA_PROGRESS = booleanPreferencesKey("show_media_progress")

        /** Stored encrypted via [SecretCipher]. */
        val SECRET_KEYS = listOf(REDDIT_CLIENT_ID, IMGUR_CLIENT_ID)
    }
}
