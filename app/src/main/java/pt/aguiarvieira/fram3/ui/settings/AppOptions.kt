package pt.aguiarvieira.fram3.ui.settings

import android.text.format.Formatter
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil3.memory.MemoryCache
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.AppSettings
import pt.aguiarvieira.fram3.data.AppSettingsStore
import pt.aguiarvieira.fram3.data.GridSize
import pt.aguiarvieira.fram3.data.ImageCaches
import pt.aguiarvieira.fram3.ui.common.ChoiceChips
import pt.aguiarvieira.fram3.ui.common.LocalAppSettings
import pt.aguiarvieira.fram3.ui.common.SwitchCard
import pt.aguiarvieira.fram3.ui.common.canHideAndAllowScreenshots

class AppOptionsViewModel(
    private val store: AppSettingsStore,
    private val caches: ImageCaches,
    private val memory: () -> MemoryCache?,
) : ViewModel() {
    private val _cacheSize = MutableStateFlow<Long?>(null)

    /** How many bytes the kept images take up, or null while counting. */
    val cacheSize: StateFlow<Long?> = _cacheSize.asStateFlow()

    fun measureCache() {
        viewModelScope.launch { _cacheSize.value = caches.size() }
    }

    fun save(settings: AppSettings) {
        viewModelScope.launch {
            val resized = store.settings.first().cacheMegabytes != settings.cacheMegabytes
            store.save(settings)
            if (resized) {
                caches.resize()
                _cacheSize.value = caches.size()
            }
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            memory()?.clear()
            caches.clear()
            _cacheSize.value = caches.size()
        }
    }
}

/** How the app looks and what it uses. Shows the settings in [LocalAppSettings]. */
@Composable
fun AppOptions(
    cacheSize: Long?,
    onChange: (AppSettings) -> Unit,
    onClearCache: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings = LocalAppSettings.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(24.dp)) {
        OptionCard(R.string.grid_title, stringResource(R.string.grid_body)) {
            ChoiceChips(GridSize.entries, settings.gridSize, { stringResource(it.label) }) {
                onChange(settings.copy(gridSize = it))
            }
        }
        SwitchCard(
            title = stringResource(R.string.data_saver),
            body = stringResource(R.string.data_saver_body),
            on = settings.dataSaver,
            onChange = { onChange(settings.copy(dataSaver = it)) },
        )
        val used = cacheSize?.let { Formatter.formatShortFileSize(LocalContext.current, it) }
        OptionCard(
            title = R.string.cache_title,
            body = if (used == null) stringResource(R.string.cache_body) else stringResource(R.string.cache_body_used, used),
        ) {
            Text(stringResource(R.string.cache_limit), style = MaterialTheme.typography.titleSmallEmphasized)
            ChoiceChips(CACHE_MEGABYTES, settings.cacheMegabytes, { cacheLabel(it) }) {
                onChange(settings.copy(cacheMegabytes = it))
            }
            FilledTonalButton(onClick = onClearCache, enabled = cacheSize != 0L) {
                Text(stringResource(R.string.cache_clear))
            }
        }
        SwitchCard(
            title = stringResource(R.string.hide_nsfw),
            body = stringResource(
                if (canHideAndAllowScreenshots) R.string.hide_nsfw_body else R.string.hide_nsfw_body_no_screenshots,
            ),
            on = settings.hideNsfwInRecents,
            onChange = { onChange(settings.copy(hideNsfwInRecents = it)) },
        )
    }
}

@Composable
private fun OptionCard(@StringRes title: Int, body: String, content: @Composable () -> Unit) {
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleLargeEmphasized)
            Text(body, color = MaterialTheme.colorScheme.onSurfaceVariant)
            content()
        }
    }
}

private val CACHE_MEGABYTES = listOf(250, 500, 1000, 2000)

@Composable
private fun cacheLabel(megabytes: Int): String = if (megabytes < 1000) {
    stringResource(R.string.megabytes, megabytes)
} else {
    stringResource(R.string.gigabytes, megabytes / 1000)
}

private val GridSize.label: Int
    get() = when (this) {
        GridSize.SMALL -> R.string.grid_small
        GridSize.MEDIUM -> R.string.grid_medium
        GridSize.LARGE -> R.string.grid_large
    }
