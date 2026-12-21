package com.jassycliq.orbit.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.jassycliq.orbit.core.model.ContentRef
import com.jassycliq.orbit.core.model.SavedCategories
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@Inject
@ContributesBinding(AppScope::class)
@SingleIn(AppScope::class)
internal class DataStoreSavedCategoryRepository(
    private val dataStore: DataStore<Preferences>,
) : SavedCategoryRepository {

    // Categories and assignments are per source (and Lemmy instance): see SourceScope.
    override val categories: Flow<List<String>> =
        dataStore.data.map { SavedCategories.sorted(it[SourceScope.stringSet(CATEGORIES, it)].orEmpty()) }.distinctUntilChanged()

    override val assignments: Flow<Map<String, String>> =
        dataStore.data.map { decode(it[SourceScope.stringSet(ASSIGNMENTS, it)]) }.distinctUntilChanged()

    override suspend fun assign(key: String, category: String?) {
        val name = category?.let(SavedCategories::normalize)
        dataStore.edit { prefs ->
            val categoriesKey = SourceScope.stringSet(CATEGORIES, prefs)
            val assignmentsKey = SourceScope.stringSet(ASSIGNMENTS, prefs)
            val existing = prefs[categoriesKey].orEmpty()
            // Reuse the existing spelling when the name differs only by case.
            val canonical = name?.let { n -> existing.firstOrNull { it.equals(n, ignoreCase = true) } ?: n }
            if (canonical != null) prefs[categoriesKey] = existing + canonical
            val map = decode(prefs[assignmentsKey]).toMutableMap()
            if (canonical == null) map.remove(key) else map[key] = canonical
            prefs[assignmentsKey] = encode(map)
        }
    }

    override suspend fun delete(category: String) {
        dataStore.edit { prefs ->
            val categoriesKey = SourceScope.stringSet(CATEGORIES, prefs)
            val assignmentsKey = SourceScope.stringSet(ASSIGNMENTS, prefs)
            prefs[categoriesKey] = prefs[categoriesKey].orEmpty().filterNot { it.equals(category, ignoreCase = true) }.toSet()
            prefs[assignmentsKey] = encode(decode(prefs[assignmentsKey]).filterValues { !it.equals(category, ignoreCase = true) })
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

    private companion object {
        const val CATEGORIES = "saved_categories"
        const val ASSIGNMENTS = "saved_category_assignments"
    }
}
