package com.jassycliq.orbit.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.jassycliq.orbit.core.model.ContentRef
import com.jassycliq.orbit.core.model.SavedCategories
import com.jassycliq.orbit.data.source.ActiveUserScope
import com.jassycliq.orbit.data.source.ActiveUserScoped
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

// One per account session (see ActiveUserScope), on that account's own DataStore.
@ContributesBinding(ActiveUserScope::class, binding = binding<@ActiveUserScoped SavedCategoryRepository>())
@SingleIn(ActiveUserScope::class)
internal class DataStoreSavedCategoryRepository(
    @ActiveUserScoped private val dataStore: DataStore<Preferences>,
) : SavedCategoryRepository {

    override val categories: Flow<List<String>> =
        dataStore.data.map { SavedCategories.sorted(it[CATEGORIES].orEmpty()) }.distinctUntilChanged()

    override val assignments: Flow<Map<String, String>> =
        dataStore.data.map { decode(it[ASSIGNMENTS]) }.distinctUntilChanged()

    override suspend fun assign(key: String, category: String?) {
        val name = category?.let(SavedCategories::normalize)
        dataStore.edit { prefs ->
            val existing = prefs[CATEGORIES].orEmpty()
            // Reuse the existing spelling when the name differs only by case.
            val canonical = name?.let { n -> existing.firstOrNull { it.equals(n, ignoreCase = true) } ?: n }
            if (canonical != null) prefs[CATEGORIES] = existing + canonical
            val map = decode(prefs[ASSIGNMENTS]).toMutableMap()
            if (canonical == null) map.remove(key) else map[key] = canonical
            prefs[ASSIGNMENTS] = encode(map)
        }
    }

    override suspend fun delete(category: String) {
        dataStore.edit { prefs ->
            prefs[CATEGORIES] = prefs[CATEGORIES].orEmpty().filterNot { it.equals(category, ignoreCase = true) }.toSet()
            prefs[ASSIGNMENTS] = encode(decode(prefs[ASSIGNMENTS]).filterValues { !it.equals(category, ignoreCase = true) })
        }
    }

    // Each entry is "key<TAB>category"; keys never contain tabs and names are whitespace-collapsed.
    private fun decode(entries: Set<String>?): Map<String, String> = entries.orEmpty().mapNotNull { entry ->
        val tab = entry.indexOf('\t')
        if (tab <= 0) null else upgradeKey(entry.substring(0, tab)) to entry.substring(tab + 1)
    }.toMap()

    // Before data sources were abstracted, items were stored by Reddit fullname (`t3_id`, `t1_id`).
    private fun upgradeKey(stored: String): String = when {
        stored.startsWith("t3_") -> ContentRef.Post(stored.removePrefix("t3_")).key
        stored.startsWith("t1_") -> ContentRef.Comment(stored.removePrefix("t1_")).key
        else -> stored
    }

    private fun encode(map: Map<String, String>): Set<String> = map.mapTo(HashSet()) { (k, v) -> "$k\t$v" }

    internal companion object {
        private val CATEGORIES = stringSetPreferencesKey("saved_categories")
        private val ASSIGNMENTS = stringSetPreferencesKey("saved_category_assignments")

        /** What an account takes over from its server's store (see AccountStorageBindings). */
        val KEYS: List<Preferences.Key<*>> = listOf(CATEGORIES, ASSIGNMENTS)
    }
}
