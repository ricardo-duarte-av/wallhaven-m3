package pt.aguiarvieira.fram3.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

enum class AgeState { NOT_ASKED, OLD_ENOUGH, TOO_YOUNG }

/** Whether the user is old enough for an API key, which NSFW wallpapers need. The rest of the app is for everyone. */
interface AgeStore {
    val state: Flow<AgeState>
    suspend fun answer(birthDate: LocalDate)
}

/** Forgets the date of birth of adults. Of others it keeps the day they become one, so asking again is no use. */
class DataStoreAge(context: Context, private val today: () -> LocalDate = LocalDate::now) : AgeStore {
    private val dataStore = context.applicationContext.settingsDataStore

    override val state: Flow<AgeState> = dataStore.data
        .map {
            val allowedFrom = it[ALLOWED_FROM]
            when {
                allowedFrom == null -> AgeState.NOT_ASKED
                allowedFrom <= today().toEpochDay() -> AgeState.OLD_ENOUGH
                else -> AgeState.TOO_YOUNG
            }
        }
        .distinctUntilChanged()

    override suspend fun answer(birthDate: LocalDate) {
        val adultFrom = birthDate.plusYears(ADULT_YEARS)
        dataStore.edit { it[ALLOWED_FROM] = if (adultFrom <= today()) 0 else adultFrom.toEpochDay() }
    }

    private companion object {
        const val ADULT_YEARS = 18L
        val ALLOWED_FROM = longPreferencesKey("age_allowed_from")
    }
}
