package com.jassycliq.orbit.data.settings

import kotlinx.coroutines.flow.Flow

/** Apollo's saved categories, kept on the device: category names, and which saved item is in which. */
interface SavedCategoryRepository {
    /** Category names, A-Z. */
    val categories: Flow<List<String>>

    /** Saved item fullname (`t3_`/`t1_`) to its category. */
    val assignments: Flow<Map<String, String>>

    /** Puts [fullname] in [category] (created if new), or takes it out of any category when null. */
    suspend fun assign(fullname: String, category: String?)

    /** Deletes [category]; its items stay saved, uncategorized. */
    suspend fun delete(category: String)
}
