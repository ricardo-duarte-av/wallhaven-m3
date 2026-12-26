package pt.aguiarvieira.fram3.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** What every list starts with. The chips above a list change only that list. */
@Serializable
data class FilterDefaults(
    val purities: Set<Purity> = setOf(Purity.SFW),
    val categories: Set<Category> = Category.entries.toSet(),
    /** Tags or words to leave out. */
    val excluded: List<String> = emptyList(),
) {
    /** With the account's content and categories, and its blacklisted tags added to those here. */
    fun with(account: AccountSettings) = FilterDefaults(
        purities = account.purity.ifEmpty { purities },
        categories = account.categories.ifEmpty { categories },
        excluded = account.tagBlacklist.fold(excluded) { tags, tag -> tags.plusTags(tag) },
    )
}

/** Adds what is in [text], one tag or several with commas between them, without repeats. */
fun List<String>.plusTags(text: String): List<String> {
    val new = text.split(',').map { it.replace("\"", "").trim().trimStart('-', '#').trim() }.filter { it.isNotEmpty() }
    return (this + new).distinctBy { it.lowercase() }
}

/** What can really be shown: without a key there is no NSFW, and something must be on. */
fun Set<Purity>.available(hasKey: Boolean): Set<Purity> =
    if (hasKey) this else (this - Purity.NSFW).ifEmpty { setOf(Purity.SFW) }

/** Adds or removes [item], but never empties the set: the API needs at least one. */
fun <T> Set<T>.toggle(item: T): Set<T> = if (item in this) (this - item).ifEmpty { this } else this + item

interface FilterDefaultsStore {
    val defaults: Flow<FilterDefaults>
    suspend fun save(defaults: FilterDefaults)
}

internal val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore("settings")

class DataStoreFilterDefaults(context: Context) : FilterDefaultsStore {
    private val dataStore = context.applicationContext.settingsDataStore

    override val defaults: Flow<FilterDefaults> = dataStore.data
        .map { it[DEFAULTS] }
        .distinctUntilChanged()
        .map { stored ->
            try {
                stored?.let { Json.decodeFromString<FilterDefaults>(it) } ?: FilterDefaults()
            } catch (_: SerializationException) {
                FilterDefaults()
            }
        }

    override suspend fun save(defaults: FilterDefaults) {
        dataStore.edit { it[DEFAULTS] = Json.encodeToString(defaults) }
    }

    private companion object {
        val DEFAULTS = stringPreferencesKey("filter_defaults")
    }
}
