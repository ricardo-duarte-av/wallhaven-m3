package pt.aguiarvieira.fram3.ui.settings

import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import java.util.Locale
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.appLanguages
import pt.aguiarvieira.fram3.data.chooseLanguage
import pt.aguiarvieira.fram3.data.chosenLanguage
import pt.aguiarvieira.fram3.data.ownName

@Composable
internal fun LanguageScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val languages = remember(context) { context.appLanguages() }
    // The activity starts again with every change, so this never goes out of date.
    LanguagePage(
        languages = languages,
        chosen = remember(context) { context.chosenLanguage() },
        onChoose = {
            context.chooseLanguage(it)
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) activity?.recreate()
        },
        onBack = onBack,
    )
}

/** Each language is called what its speakers call it, to be found from any other. */
@Composable
fun LanguagePage(languages: List<Locale>, chosen: Locale?, onChoose: (Locale?) -> Unit, onBack: () -> Unit) =
    SettingsScaffold(R.string.settings_language, onBack) {
        val options = listOf(null) + languages
        Column(
            Modifier.selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            options.forEachIndexed { index, language ->
                val selected = language == chosen
                SegmentedListItem(
                    selected = selected,
                    onClick = { onChoose(language) },
                    shapes = ListItemDefaults.segmentedShapes(index, options.size),
                    colors = ListItemDefaults.segmentedColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ),
                    leadingContent = { RadioButton(selected = selected, onClick = null) },
                ) { Text(language?.ownName() ?: stringResource(R.string.theme_phone)) }
            }
        }
    }
