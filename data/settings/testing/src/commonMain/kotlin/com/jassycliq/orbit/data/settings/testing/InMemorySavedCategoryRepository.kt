package com.jassycliq.orbit.data.settings.testing

import com.jassycliq.orbit.core.model.SavedCategories
import com.jassycliq.orbit.data.settings.SavedCategoryRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

@Inject
@SingleIn(AppScope::class)
class InMemorySavedCategoryRepository : SavedCategoryRepository {
    override val categories = MutableStateFlow(emptyList<String>())
    override val assignments = MutableStateFlow(emptyMap<String, String>())

    override suspend fun assign(key: String, category: String?) {
        if (category == null) {
            assignments.update { it - key }
            return
        }
        val name = SavedCategories.normalize(category) ?: return
        // Like the stored one, reuses the existing spelling when the name differs only by case.
        val canonical = categories.value.firstOrNull { it.equals(name, ignoreCase = true) } ?: name
        categories.update { SavedCategories.sorted(it.toSet() + canonical) }
        assignments.update { it + (key to canonical) }
    }

    override suspend fun delete(category: String) {
        categories.update { names -> names.filterNot { it.equals(category, ignoreCase = true) } }
        assignments.update { items -> items.filterValues { !it.equals(category, ignoreCase = true) } }
    }
}
