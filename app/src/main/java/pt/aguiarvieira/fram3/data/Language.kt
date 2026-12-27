package pt.aguiarvieira.fram3.data

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import java.util.Locale
import org.xmlpull.v1.XmlPullParser
import pt.aguiarvieira.fram3.R

private const val PREFERENCES = "language"
private const val TAG = "tag"
private const val ANDROID = "http://schemas.android.com/apk/res/android"

/** The languages the app has, from the same list that Android's settings show. */
fun Context.appLanguages(): List<Locale> = buildList {
    resources.getXml(R.xml.locales_config).use { xml ->
        while (xml.next() != XmlPullParser.END_DOCUMENT) {
            if (xml.eventType == XmlPullParser.START_TAG && xml.name == "locale") {
                add(Locale.forLanguageTag(xml.getAttributeValue(ANDROID, "name")))
            }
        }
    }
}

/** The language chosen for this app alone, or null if it follows the phone. */
fun Context.chosenLanguage(): Locale? {
    val chosen = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        getSystemService(LocaleManager::class.java).applicationLocales.takeIf { !it.isEmpty }?.get(0)
    } else {
        getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).getString(TAG, null)?.let(Locale::forLanguageTag)
    } ?: return null
    // Android's settings may name it in another way, such as without the country.
    val languages = appLanguages()
    return languages.find { it == chosen } ?: languages.find { it.language == chosen.language } ?: chosen
}

/** Android 13 and later apply it by themselves. Before that, the activity has to be created again. */
fun Context.chooseLanguage(language: Locale?) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        getSystemService(LocaleManager::class.java).applicationLocales =
            if (language == null) LocaleList.getEmptyLocaleList() else LocaleList(language)
    } else {
        getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit().putString(TAG, language?.toLanguageTag()).apply()
    }
}

/** This context with texts in the chosen language, where Android doesn't take care of that. */
fun Context.inChosenLanguage(): Context {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return this
    val chosen = chosenLanguage()
    // For dates and numbers. Without a choice, back to the phone's.
    LocaleList.setDefault(chosen?.let { LocaleList(it) } ?: Resources.getSystem().configuration.locales)
    if (chosen == null) return this
    val change = Configuration().apply {
        // Zero leaves the size of the text as it is.
        fontScale = 0f
        setLocale(chosen)
    }
    return createConfigurationContext(change)
}

/** Its name in the language itself, as in "Português (Portugal)". */
fun Locale.ownName(): String = getDisplayName(this).replaceFirstChar { it.titlecase(this) }
