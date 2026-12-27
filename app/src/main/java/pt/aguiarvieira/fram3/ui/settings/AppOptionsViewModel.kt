package pt.aguiarvieira.fram3.ui.settings

import androidx.compose.foundation.layout.size
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil3.memory.MemoryCache
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import pt.aguiarvieira.fram3.data.AppSettings
import pt.aguiarvieira.fram3.data.AppSettingsStore
import pt.aguiarvieira.fram3.data.ImageCaches
import pt.aguiarvieira.fram3.data.SubscriptionSchedule

class AppOptionsViewModel(
    private val store: AppSettingsStore,
    private val caches: ImageCaches,
    private val subscriptionSchedule: SubscriptionSchedule,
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
            val before = store.settings.first()
            store.save(settings)
            val schedule = { it: AppSettings -> Triple(it.notifyNews, it.newsEveryHours, it.newsOnlyWifi) }
            if (schedule(before) != schedule(settings)) subscriptionSchedule.update(settings)
            if (before.cacheMegabytes != settings.cacheMegabytes) {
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
