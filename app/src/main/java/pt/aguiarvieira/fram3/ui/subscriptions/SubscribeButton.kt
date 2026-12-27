package pt.aguiarvieira.fram3.ui.subscriptions

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.LibraryAddCheck
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.Removed
import pt.aguiarvieira.fram3.data.Subscription
import pt.aguiarvieira.fram3.data.SubscriptionsStore

class SubscribeViewModel(private val store: SubscriptionsStore) : ViewModel() {
    /** From [Subscription.key]. */
    val keys: StateFlow<Set<String>> = store.all
        .map { all -> all.map { it.subscription.key }.toSet() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    private val removed = mutableMapOf<String, Removed>()

    /** Subscribing again right after is a change of mind, so what was new is still new. */
    fun toggle(subscription: Subscription) {
        val key = subscription.key
        viewModelScope.launch {
            if (key in keys.value) {
                removed[key] = store.remove(subscription)
            } else {
                removed.remove(key)?.let { store.restore(it) } ?: store.subscribe(subscription)
            }
        }
    }
}

/** Announced as on or off, so the description stays the same. */
@Composable
fun SubscribeIconButton(subscribed: Boolean, onToggle: () -> Unit) {
    IconToggleButton(checked = subscribed, onCheckedChange = { onToggle() }) {
        Icon(icon(subscribed), stringResource(R.string.subscribe))
    }
}

@Composable
fun SubscribeButton(subscribed: Boolean, onToggle: () -> Unit) {
    FilledTonalToggleButton(checked = subscribed, onCheckedChange = { onToggle() }) {
        Icon(icon(subscribed), null, Modifier.size(ButtonDefaults.IconSize))
        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        Text(stringResource(if (subscribed) R.string.subscribed else R.string.subscribe))
    }
}

private fun icon(subscribed: Boolean) = if (subscribed) Icons.Rounded.LibraryAddCheck else Icons.Rounded.LibraryAdd
