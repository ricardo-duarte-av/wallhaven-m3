package pt.aguiarvieira.fram3.ui.common

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.ApiError
import pt.aguiarvieira.fram3.data.UsernameCheck

@get:StringRes
val ApiError.message: Int
    get() = when (this) {
        ApiError.ACCOUNT_NEEDED -> R.string.account_needed_body
        ApiError.KEY_REJECTED -> R.string.error_key_rejected
        ApiError.NOT_FOUND -> R.string.error_not_found
        ApiError.RATE_LIMITED -> R.string.error_rate_limited
        ApiError.BLOCKED -> R.string.error_blocked
        ApiError.OFFLINE -> R.string.error_offline
        ApiError.SERVER -> R.string.error_server
    }

/** Null if there is nothing wrong. */
@get:StringRes
val UsernameCheck.message: Int?
    get() = when (this) {
        UsernameCheck.OK -> null
        UsernameCheck.UNKNOWN -> R.string.username_unknown
        UsernameCheck.NOT_THE_KEYS_OWNER -> R.string.username_not_yours
    }

/** A full-screen message with one optional action. */
@Composable
fun MessagePanel(
    icon: ImageVector,
    body: String,
    modifier: Modifier = Modifier,
    title: String? = null,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Box(
            Modifier
                .size(112.dp)
                .clip(MaterialShapes.Cookie9Sided.toShape())
                .background(MaterialTheme.colorScheme.tertiaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onTertiaryContainer)
        }
        // Announced when it appears, for example after a search without results.
        Column(
            Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (title != null) {
                Text(title, style = MaterialTheme.typography.headlineSmallEmphasized, textAlign = TextAlign.Center)
            }
            Text(
                body,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        if (actionLabel != null) {
            Button(onClick = onAction) { Text(actionLabel) }
        }
    }
}

@Composable
fun ErrorPanel(error: ApiError, onRetry: () -> Unit, onOpenAccount: () -> Unit, modifier: Modifier = Modifier) {
    val needsAccount = error == ApiError.ACCOUNT_NEEDED || error == ApiError.KEY_REJECTED
    MessagePanel(
        icon = if (needsAccount) Icons.Rounded.Key else Icons.Rounded.CloudOff,
        title = if (error == ApiError.ACCOUNT_NEEDED) stringResource(R.string.account_needed_title) else null,
        body = stringResource(error.message),
        actionLabel = when {
            error == ApiError.ACCOUNT_NEEDED -> stringResource(R.string.account_needed_action)
            error == ApiError.KEY_REJECTED -> stringResource(R.string.tab_settings)
            error == ApiError.NOT_FOUND -> null
            else -> stringResource(R.string.retry)
        },
        onAction = if (needsAccount) onOpenAccount else onRetry,
        modifier = modifier,
    )
}

@Composable
fun AccountNeededDialog(onDismiss: () -> Unit, onAddKey: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Key, null) },
        title = { Text(stringResource(R.string.account_needed_title)) },
        text = { Text(stringResource(R.string.account_needed_body)) },
        confirmButton = { Button(onClick = onAddKey) { Text(stringResource(R.string.account_needed_action)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
