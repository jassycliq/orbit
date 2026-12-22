package com.jassycliq.orbit.data.settings

import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.jassycliq.orbit.core.coroutines.OrbitDispatchers
import com.jassycliq.orbit.data.platform.PlatformContext
import com.jassycliq.orbit.data.platform.createDataStore
import com.jassycliq.orbit.data.source.AccountSession
import com.jassycliq.orbit.data.source.ActiveUserCoroutineScope
import com.jassycliq.orbit.data.source.ActiveUserScope
import com.jassycliq.orbit.data.source.ActiveUserScoped
import com.jassycliq.orbit.data.source.SessionScoped
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.plus

/**
 * The DataStore an account keeps its own data in (read history, saved categories, favorites and so on): a file per
 * account, open while its session is. Browsing signed out uses the source session's store.
 */
@ContributesTo(ActiveUserScope::class)
@BindingContainer
object AccountStorageBindings {
    @Provides
    @SingleIn(ActiveUserScope::class)
    @ActiveUserScoped
    fun accountDataStore(
        account: AccountSession,
        @SessionScoped sourceStore: DataStore<Preferences>,
        context: PlatformContext,
        @ActiveUserCoroutineScope accountScope: CoroutineScope,
        dispatchers: OrbitDispatchers,
    ): DataStore<Preferences> {
        val username = account.username ?: return sourceStore
        return createDataStore(
            context,
            accountFileName(account),
            // Runs in the account's scope, so switching away releases the file for the next time it opens.
            accountScope + dispatchers.io,
            listOf(TakeOverSourceData(sourceStore, username)),
        )
    }

    /** `account-reddit@name.preferences_pb`, `account-lemmy@lemmy.world@name.preferences_pb`. */
    internal fun accountFileName(account: AccountSession): String = "account-" + safeFileName(account.key) + ".preferences_pb"
}

/**
 * Before accounts had stores of their own, all of a server's accounts (and browsing signed out) shared its store. The
 * first account to open afterwards, which is the one in use, takes a copy of that data; the others start empty.
 */
internal class TakeOverSourceData(
    private val sourceStore: DataStore<Preferences>,
    private val username: String,
) : DataMigration<Preferences> {
    override suspend fun shouldMigrate(currentData: Preferences): Boolean = TAKEN_BY !in sourceStore.data.first()

    override suspend fun migrate(currentData: Preferences): Preferences = mutablePreferencesOf().apply {
        plusAssign(currentData)
        val shared = sourceStore.data.first().asMap()
        ACCOUNT_KEYS.forEach { key -> shared[key]?.let { value -> put(key, value) } }
    }

    override suspend fun cleanUp() {
        sourceStore.edit { it[TAKEN_BY] = username }
    }

    @Suppress("UNCHECKED_CAST")
    private fun MutablePreferences.put(key: Preferences.Key<*>, value: Any) {
        this[key as Preferences.Key<Any>] = value
    }

    internal companion object {
        val TAKEN_BY = stringPreferencesKey("account_data_taken_by")

        val ACCOUNT_KEYS: List<Preferences.Key<*>> =
            DataStoreReadHistoryRepository.KEYS + DataStoreSavedCategoryRepository.KEYS + DataStorePostVisitRepository.KEYS +
                DataStoreCommunityPrefsRepository.KEYS + DataStoreCommentSortMemoryRepository.KEYS + DataStoreSearchHistoryRepository.KEYS
    }
}
