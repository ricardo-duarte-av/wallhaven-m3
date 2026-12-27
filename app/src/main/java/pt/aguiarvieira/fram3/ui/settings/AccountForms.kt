package pt.aguiarvieira.fram3.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import pt.aguiarvieira.fram3.R

private const val KEY_PAGE = "https://wallhaven.cc/settings/account"

@Composable
internal fun CopyFromAccount(state: SettingsState, onCopy: () -> Unit) {
    Row(
        Modifier.padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledTonalButton(onClick = onCopy, enabled = !state.copying) { Text(stringResource(R.string.defaults_copy)) }
        if (state.copying) LoadingIndicator(Modifier.size(32.dp))
    }
    Text(
        stringResource(state.copyResult ?: R.string.defaults_copy_help),
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
internal fun StatusCard(state: SettingsState, modifier: Modifier = Modifier) {
    val hasKey = state.hasKey
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = if (hasKey) colors.primaryContainer else colors.secondaryContainer,
    ) {
        Row(
            Modifier.padding(24.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(64.dp)
                    .clip(MaterialShapes.Cookie12Sided.toShape())
                    .background(if (hasKey) colors.primary else colors.secondary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (hasKey) Icons.Rounded.Key else Icons.Rounded.Person,
                    null,
                    tint = if (hasKey) colors.onPrimary else colors.onSecondary,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    when {
                        !hasKey -> stringResource(R.string.account_guest_title)
                        state.username == null -> stringResource(R.string.account_connected_title)
                        else -> stringResource(R.string.account_connected_as, state.username)
                    },
                    style = MaterialTheme.typography.titleLargeEmphasized,
                )
                Text(stringResource(if (hasKey) R.string.account_connected_body else R.string.account_guest_body))
            }
        }
    }
}

@Composable
internal fun KeyForm(state: SettingsState, onConnect: (String, String) -> Unit, modifier: Modifier = Modifier) {
    // Deliberately not rememberSaveable: the key must not end up in saved instance state.
    var key by remember { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    val ready = key.isNotBlank() && name.isNotBlank() && !state.checking
    val uriHandler = LocalUriHandler.current
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        UsernameField(name, { name = it }, state.nameError, ImeAction.Next)
        OutlinedTextField(
            value = key,
            onValueChange = { key = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.api_key)) },
            supportingText = { Text(stringResource(state.keyError ?: R.string.api_key_help)) },
            isError = state.keyError != null,
            singleLine = true,
            shape = MaterialTheme.shapes.large,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { if (ready) onConnect(name, key) }),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = { onConnect(name, key) }, enabled = ready) {
                Text(stringResource(R.string.connect))
            }
            TextButton(onClick = { uriHandler.openUri(KEY_PAGE) }) { Text(stringResource(R.string.get_api_key)) }
            if (state.checking) LoadingIndicator(Modifier.size(32.dp))
        }
    }
}

/** Asks for the one thing missing next to a key saved by an older version. */
@Composable
internal fun NameForm(state: SettingsState, onSave: (String) -> Unit, modifier: Modifier = Modifier) {
    var name by rememberSaveable { mutableStateOf("") }
    val ready = name.isNotBlank() && !state.checking
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Being offline or over the limit is reported as a key error, and there is no key field here.
        val error = state.nameError ?: state.keyError
        UsernameField(name, { name = it }, error, ImeAction.Done, onDone = { if (ready) onSave(name) })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = { onSave(name) }, enabled = ready) { Text(stringResource(R.string.save)) }
            if (state.checking) LoadingIndicator(Modifier.size(32.dp))
        }
    }
}

@Composable
private fun UsernameField(
    name: String,
    onChange: (String) -> Unit,
    @StringRes error: Int?,
    imeAction: ImeAction,
    onDone: () -> Unit = {},
) {
    OutlinedTextField(
        value = name,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.username)) },
        supportingText = { Text(stringResource(error ?: R.string.username_help)) },
        isError = error != null,
        singleLine = true,
        shape = MaterialTheme.shapes.large,
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
    )
}
